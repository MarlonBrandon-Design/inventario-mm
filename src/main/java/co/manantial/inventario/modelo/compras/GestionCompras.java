package co.manantial.inventario.modelo.compras;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import co.manantial.inventario.config.NegocioException;
import co.manantial.inventario.modelo.catalogo.GestionInventario;
import co.manantial.inventario.modelo.catalogo.Producto;
import co.manantial.inventario.modelo.catalogo.TipoMovimiento;
import co.manantial.inventario.persistencia.BitacoraDAO;
import co.manantial.inventario.persistencia.OrdenCompraDAO;
import co.manantial.inventario.persistencia.ProductoDAO;
import co.manantial.inventario.persistencia.ProveedorDAO;
import co.manantial.inventario.persistencia.RecepcionDAO;

/**
 * Interfaz IGestionCompras: proveedores, sugerencias y ordenes de compra (RF-11)
 * y recepcion de mercancia con Nota de Rechazo Parcial (RF-12, CU Registrar entrada).
 */
@Service
public class GestionCompras {

    public record ItemOrden(Long productoId, BigDecimal cantidad, BigDecimal costoUnitario) { }

    public record ItemRecepcion(Long productoId, BigDecimal cantidadFacturada, BigDecimal cantidadRecibida,
                                BigDecimal costoUnitario, LocalDate fechaVencimiento, String codigoLote, String motivoDiferencia) { }

    private final ProveedorDAO proveedorDAO;
    private final ProductoDAO productoDAO;
    private final OrdenCompraDAO ordenDAO;
    private final RecepcionDAO recepcionDAO;
    private final GestionInventario inventario;
    private final BitacoraDAO bitacora;

    public GestionCompras(ProveedorDAO proveedorDAO, ProductoDAO productoDAO, OrdenCompraDAO ordenDAO, RecepcionDAO recepcionDAO,
                          GestionInventario inventario, BitacoraDAO bitacora) {
        this.proveedorDAO = proveedorDAO;
        this.productoDAO = productoDAO;
        this.ordenDAO = ordenDAO;
        this.recepcionDAO = recepcionDAO;
        this.inventario = inventario;
        this.bitacora = bitacora;
    }

    // ------------------------------------------------------------------ proveedores

    public List<Proveedor> proveedores() {
        return proveedorDAO.listar();
    }

    @Transactional
    public Proveedor guardarProveedor(Long id, Proveedor p, long usuarioId) {
        if (p.nit() == null || p.nit().isBlank() || p.nombre() == null || p.nombre().isBlank()) {
            throw new NegocioException("DATOS_INVALIDOS", "NIT y nombre del proveedor son obligatorios.");
        }
        long idFinal;
        if (id == null) {
            idFinal = proveedorDAO.insertar(p);
            bitacora.registrar(usuarioId, "CREAR", "PROVEEDOR", idFinal, p.nit() + " - " + p.nombre());
        } else {
            proveedorDAO.buscar(id).orElseThrow(() -> new NegocioException("NO_ENCONTRADO", "El proveedor no existe."));
            proveedorDAO.actualizar(id, p);
            idFinal = id;
            bitacora.registrar(usuarioId, p.activo() ? "MODIFICAR" : "INACTIVAR", "PROVEEDOR", id, p.nit() + " - " + p.nombre());
        }
        return proveedorDAO.buscar(idFinal).orElseThrow();
    }

    // ------------------------------------------------------------------ RF-11

    /** Productos en o bajo el minimo, agrupados por proveedor, con la cantidad sugerida para llegar al maximo. */
    public List<Map<String, Object>> sugerenciasDeCompra() {
        Map<String, Map<String, Object>> porProveedor = new LinkedHashMap<>();
        for (Producto p : productoDAO.bajoMinimo()) {
            if (p.esHijo()) {
                continue;  // los productos hijo se reponen abriendo empaques del padre
            }
            BigDecimal objetivo = p.stockMaximo().signum() > 0 ? p.stockMaximo() : p.stockMinimo().multiply(BigDecimal.valueOf(2));
            BigDecimal sugerida = objetivo.subtract(p.stockActual());
            if (!p.aGranel()) {
                sugerida = sugerida.setScale(0, RoundingMode.CEILING);
            }
            if (sugerida.signum() <= 0) {
                sugerida = BigDecimal.ONE;
            }
            String clave = p.proveedorId() == null ? "0" : p.proveedorId().toString();
            Map<String, Object> grupo = porProveedor.computeIfAbsent(clave, k -> {
                Map<String, Object> g = new LinkedHashMap<>();
                g.put("proveedorId", p.proveedorId());
                g.put("proveedorNombre", p.proveedorNombre() == null ? "Sin proveedor asignado" : p.proveedorNombre());
                g.put("items", new ArrayList<Map<String, Object>>());
                return g;
            });
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("productoId", p.id());
            item.put("codigo", p.codigo());
            item.put("nombre", p.nombre());
            item.put("unidadMedida", p.unidadMedida());
            item.put("stockActual", p.stockActual());
            item.put("stockMinimo", p.stockMinimo());
            item.put("stockMaximo", p.stockMaximo());
            item.put("cantidadSugerida", sugerida);
            item.put("costoUnitario", p.precioCompra());
            @SuppressWarnings("unchecked")
            List<Map<String, Object>> items = (List<Map<String, Object>>) grupo.get("items");
            items.add(item);
        }
        return new ArrayList<>(porProveedor.values());
    }

    @Transactional
    public OrdenCompra crearOrden(Long proveedorId, List<ItemOrden> items, String observaciones, long usuarioId) {
        if (proveedorId == null || proveedorDAO.buscar(proveedorId).isEmpty()) {
            throw new NegocioException("DATOS_INVALIDOS", "Seleccione un proveedor valido.");
        }
        if (items == null || items.isEmpty()) {
            throw new NegocioException("DATOS_INVALIDOS", "La orden debe tener al menos un producto.");
        }
        BigDecimal total = BigDecimal.ZERO;
        for (ItemOrden it : items) {
            Producto p = productoDAO.buscarPorId(it.productoId() == null ? -1 : it.productoId())
                    .orElseThrow(() -> new NegocioException("DATOS_INVALIDOS", "Hay un producto que no existe en la orden."));
            GestionInventario.validarCantidad(p, it.cantidad());
            if (it.costoUnitario() == null || it.costoUnitario().signum() <= 0) {
                throw new NegocioException("DATOS_INVALIDOS", "El costo de " + p.nombre() + " debe ser mayor a cero.");
            }
            total = total.add(it.cantidad().multiply(it.costoUnitario()));
        }
        long id = ordenDAO.insertar(proveedorId, usuarioId, total.setScale(2, RoundingMode.HALF_UP), observaciones);
        for (ItemOrden it : items) {
            ordenDAO.insertarDetalle(id, it.productoId(), it.cantidad(), it.costoUnitario());
        }
        bitacora.registrar(usuarioId, "CREAR", "ORDEN_COMPRA", id, "Orden de compra por $" + total.setScale(0, RoundingMode.HALF_UP));
        return obtenerOrden(id);
    }

    @Transactional
    public OrdenCompra cambiarEstadoOrden(long id, EstadoOrden nuevo, long usuarioId) {
        OrdenCompra o = obtenerOrden(id);
        boolean valido = switch (nuevo) {
            case ENVIADA -> o.estado() == EstadoOrden.BORRADOR;
            case CANCELADA -> o.estado() == EstadoOrden.BORRADOR || o.estado() == EstadoOrden.ENVIADA;
            default -> false;
        };
        if (!valido) {
            throw new NegocioException("ESTADO_INVALIDO", "No se puede pasar la orden de " + o.estado() + " a " + nuevo + ".");
        }
        ordenDAO.cambiarEstado(id, nuevo);
        bitacora.registrar(usuarioId, "ESTADO_" + nuevo, "ORDEN_COMPRA", id, "Orden " + id + " " + o.estado() + " -> " + nuevo);
        return obtenerOrden(id);
    }

    public OrdenCompra obtenerOrden(long id) {
        return ordenDAO.buscar(id).orElseThrow(() -> new NegocioException("NO_ENCONTRADO", "La orden no existe."));
    }

    public List<OrdenCompra> ordenes() {
        return ordenDAO.listar();
    }

    // ------------------------------------------------------------------ RF-12

    /**
     * Registra la entrada de mercancia como una sola operacion atomica: crea un lote por producto,
     * suma el stock con lo realmente recibido y emite Nota de Rechazo Parcial si difiere de lo facturado.
     */
    @Transactional
    public RecepcionMercancia recibir(Long proveedorId, Long ordenId, String numeroDocumento, List<ItemRecepcion> items, long usuarioId) {
        if (proveedorId == null || proveedorDAO.buscar(proveedorId).isEmpty()) {
            throw new NegocioException("DATOS_INVALIDOS", "Seleccione el proveedor.");
        }
        if (numeroDocumento == null || numeroDocumento.isBlank()) {
            throw new NegocioException("DATOS_INVALIDOS", "Digite el numero de factura o remision.");
        }
        if (items == null || items.isEmpty()) {
            throw new NegocioException("DATOS_INVALIDOS", "Agregue al menos un producto recibido.");
        }
        String doc = numeroDocumento.trim();
        if (recepcionDAO.existeDocumento(proveedorId, doc)) {
            throw new NegocioException("DOCUMENTO_DUPLICADO", "La factura o remision " + doc + " ya fue registrada para este proveedor.");
        }
        if (ordenId != null) {
            OrdenCompra o = obtenerOrden(ordenId);
            if (!o.proveedorId().equals(proveedorId)) {
                throw new NegocioException("DATOS_INVALIDOS", "La orden de compra es de otro proveedor.");
            }
            if (o.estado() == EstadoOrden.CANCELADA || o.estado() == EstadoOrden.RECIBIDA) {
                throw new NegocioException("ESTADO_INVALIDO", "La orden de compra ya esta " + o.estado() + ".");
            }
        }
        long recepcionId = recepcionDAO.insertar(ordenId, proveedorId, doc, usuarioId);
        BigDecimal total = BigDecimal.ZERO;
        boolean novedad = false;
        for (ItemRecepcion it : items) {
            Producto p = productoDAO.buscarPorId(it.productoId() == null ? -1 : it.productoId())
                    .orElseThrow(() -> new NegocioException("NO_ENCONTRADO", "Producto no registrado: debe crearse en el catalogo antes de recibirlo."));
            BigDecimal facturada = GestionInventario.validarCantidad(p, it.cantidadFacturada());
            BigDecimal recibida = it.cantidadRecibida() == null ? facturada : it.cantidadRecibida().setScale(3, RoundingMode.HALF_UP);
            if (recibida.signum() < 0 || recibida.stripTrailingZeros().scale() > 3) {
                throw new NegocioException("DATOS_INVALIDOS", "Cantidad recibida invalida para " + p.nombre() + ".");
            }
            if (it.costoUnitario() == null || it.costoUnitario().signum() <= 0) {
                throw new NegocioException("DATOS_INVALIDOS", "El costo unitario de " + p.nombre() + " debe ser mayor a cero.");
            }
            if (recibida.signum() > 0) {
                inventario.ingresarLote(p.id(), it.codigoLote(), it.fechaVencimiento(), recibida, it.costoUnitario(), recepcionId,
                        TipoMovimiento.ENTRADA, "REC-" + recepcionId + " / " + doc, "Recepcion de mercancia", usuarioId);
            } else if (it.fechaVencimiento() == null) {
                throw new NegocioException("DATOS_INVALIDOS", "La fecha de vencimiento es obligatoria para " + p.nombre() + ".");
            }
            total = total.add(recibida.multiply(it.costoUnitario()));
            BigDecimal diferencia = facturada.subtract(recibida);
            if (diferencia.signum() != 0) {
                novedad = true;
                String motivo = it.motivoDiferencia() == null || it.motivoDiferencia().isBlank()
                        ? (diferencia.signum() > 0 ? "Faltante: se recibio menos de lo facturado" : "Sobrante: se recibio mas de lo facturado")
                        : it.motivoDiferencia().trim();
                recepcionDAO.insertarNota(recepcionId, p.id(), facturada, recibida, diferencia,
                        diferencia.multiply(it.costoUnitario()).setScale(2, RoundingMode.HALF_UP), motivo);
            }
        }
        recepcionDAO.cerrar(recepcionId, total.setScale(2, RoundingMode.HALF_UP), novedad);
        if (ordenId != null) {
            ordenDAO.cambiarEstado(ordenId, novedad ? EstadoOrden.RECIBIDA_PARCIAL : EstadoOrden.RECIBIDA);
        }
        bitacora.registrar(usuarioId, "RECEPCION", "RECEPCION", recepcionId, "Documento " + doc + " por $"
                + total.setScale(0, RoundingMode.HALF_UP) + (novedad ? " con Nota de Rechazo Parcial" : ""));
        return obtenerRecepcion(recepcionId);
    }

    public RecepcionMercancia obtenerRecepcion(long id) {
        return recepcionDAO.buscar(id).orElseThrow(() -> new NegocioException("NO_ENCONTRADO", "La recepcion no existe."));
    }

    public List<RecepcionMercancia> recepciones() {
        return recepcionDAO.listar();
    }
}
