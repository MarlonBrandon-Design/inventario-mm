package co.manantial.inventario.modelo.ventas;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import co.manantial.inventario.config.NegocioException;
import co.manantial.inventario.modelo.catalogo.EvaluadorAlertas;
import co.manantial.inventario.modelo.catalogo.GestionInventario;
import co.manantial.inventario.modelo.catalogo.Producto;
import co.manantial.inventario.modelo.catalogo.TipoMovimiento;
import co.manantial.inventario.persistencia.BitacoraDAO;
import co.manantial.inventario.persistencia.ProductoDAO;
import co.manantial.inventario.persistencia.ReporteDAO;
import co.manantial.inventario.persistencia.VentaDAO;

/**
 * Implementa la interfaz ICobrar del componente "Ventas y Recaudo": punto de venta en mostrador (RF-05, RF-07, RF-08), pagos (RF-09)
 * y cancelacion sin afectar el stock (RF-10).
 * Flujo: crear venta PENDIENTE (no toca stock) -> registrar pago (descuenta stock, COMPLETADA) o cancelar (CANCELADA).
 */
@Service
public class GestionVentas implements ICobrar {

    private final VentaDAO ventaDAO;
    private final ProductoDAO productoDAO;
    private final GestionInventario inventario;
    private final EvaluadorAlertas evaluador;
    private final BitacoraDAO bitacora;
    private final ReporteDAO reporteDAO;

    public GestionVentas(VentaDAO ventaDAO, ProductoDAO productoDAO, GestionInventario inventario, EvaluadorAlertas evaluador,
                         BitacoraDAO bitacora, ReporteDAO reporteDAO) {
        this.reporteDAO = reporteDAO;
        this.ventaDAO = ventaDAO;
        this.productoDAO = productoDAO;
        this.inventario = inventario;
        this.evaluador = evaluador;
        this.bitacora = bitacora;
    }

    /**
     * Paso 5 del CU Registro de Venta: verifica caducidad y stock de una linea y calcula su subtotal.
     * Lanza LOTE_CADUCADO, STOCK_INSUFICIENTE o REQUIERE_APERTURA (con los datos del empaque Padre).
     */
    @Override
    public Map<String, Object> validarLinea(long productoId, BigDecimal cantidad) {
        Producto p = productoDAO.buscarPorId(productoId)
                .orElseThrow(() -> new NegocioException("NO_ENCONTRADO", "El producto no existe."));
        if (!p.activo()) {
            throw new NegocioException("PRODUCTO_INACTIVO", p.nombre() + " esta inactivo y no se puede vender.");
        }
        BigDecimal cant = GestionInventario.validarCantidad(p, cantidad);
        BigDecimal vigente = inventario.disponibleParaVenta(p.id());
        if (vigente.signum() == 0 && inventario.disponibleCaducado(p.id()).signum() > 0 && !puedeAbrirPadre(p)) {
            throw new NegocioException("LOTE_CADUCADO", "Producto bloqueado: lote caducado no apto para la venta (" + p.nombre() + ").");
        }
        if (vigente.compareTo(cant) < 0) {
            if (puedeAbrirPadre(p)) {
                Producto padre = productoDAO.buscarPorId(p.productoPadreId()).orElseThrow();
                Map<String, Object> datos = new LinkedHashMap<>();
                datos.put("productoId", p.id());
                datos.put("padreId", padre.id());
                datos.put("padreNombre", padre.nombre());
                datos.put("factor", p.factorConversion());
                datos.put("disponible", vigente);
                throw new NegocioException("REQUIERE_APERTURA", "No hay suficientes unidades sueltas de " + p.nombre()
                        + " (disponible " + fmt(vigente) + "). ¿Abrir 1 " + padre.nombre() + " para obtener " + fmt(p.factorConversion()) + "?",
                        datos);
            }
            throw new NegocioException("STOCK_INSUFICIENTE", "Existencias insuficientes de " + p.nombre() + ": disponible " + fmt(vigente) + ".");
        }
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("productoId", p.id());
        r.put("codigo", p.codigo());
        r.put("nombre", p.nombre());
        r.put("unidadMedida", p.unidadMedida());
        r.put("esFraccionado", p.esFraccionado());
        r.put("cantidad", cant);
        r.put("precioUnitario", p.precioVenta());
        r.put("subtotal", subtotal(cant, p.precioVenta()));
        r.put("disponible", vigente);
        return r;
    }

    private boolean puedeAbrirPadre(Producto hijo) {
        return hijo.productoPadreId() != null && hijo.factorConversion() != null
                && inventario.disponibleParaVenta(hijo.productoPadreId()).compareTo(BigDecimal.ONE) >= 0;
    }

    /** RF-05: Subtotal = cantidad (peso digitado) x precio unitario, redondeado al peso colombiano. */
    public static BigDecimal subtotal(BigDecimal cantidad, BigDecimal precio) {
        return cantidad.multiply(precio).setScale(0, RoundingMode.HALF_UP).setScale(2, RoundingMode.UNNECESSARY);
    }

    /** CUS-04 Confirmar venta: registra la orden en estado PENDIENTE sin tocar el stock. */
    @Override
    @Transactional
    public Venta crearVenta(List<ItemVenta> items, long usuarioId) {
        if (items == null || items.isEmpty()) {
            throw new NegocioException("DATOS_INVALIDOS", "El carrito esta vacio.");
        }
        Map<Long, BigDecimal> agrupado = new LinkedHashMap<>();
        for (ItemVenta it : items) {
            if (it.productoId() == null) {
                throw new NegocioException("DATOS_INVALIDOS", "Hay una linea sin producto.");
            }
            agrupado.merge(it.productoId(), it.cantidad() == null ? BigDecimal.ZERO : it.cantidad(), BigDecimal::add);
        }
        BigDecimal total = BigDecimal.ZERO;
        record Linea(long productoId, BigDecimal cantidad, BigDecimal precio, BigDecimal subtotal) { }
        List<Linea> lineas = new java.util.ArrayList<>();
        for (Map.Entry<Long, BigDecimal> e : agrupado.entrySet()) {
            Map<String, Object> v = validarLinea(e.getKey(), e.getValue());
            Linea l = new Linea(e.getKey(), (BigDecimal) v.get("cantidad"), (BigDecimal) v.get("precioUnitario"), (BigDecimal) v.get("subtotal"));
            lineas.add(l);
            total = total.add(l.subtotal());
        }
        long ventaId = ventaDAO.insertar(usuarioId, total);
        for (Linea l : lineas) {
            ventaDAO.insertarDetalle(ventaId, l.productoId(), l.cantidad(), l.precio(), l.subtotal());
        }
        return obtener(ventaId);
    }

    /** Venta.confirmar() del diagrama de clases. RF-09: registra el pago, descuenta el stock de forma atomica (RF-13) y deja la venta COMPLETADA. */
    @Override
    @Transactional
    public Venta confirmar(long ventaId, MedioPago medio, BigDecimal valorRecibido, String referencia, long usuarioId) {
        Venta v = ventaDAO.buscarParaActualizar(ventaId)
                .orElseThrow(() -> new NegocioException("NO_ENCONTRADO", "La venta no existe."));
        if (v.estado() != EstadoVenta.PENDIENTE) {
            throw new NegocioException("ESTADO_INVALIDO", "La venta ya esta " + v.estado() + ".");
        }
        if (medio == null) {
            throw new NegocioException("DATOS_INVALIDOS", "Seleccione el medio de pago.");
        }
        BigDecimal recibido = null;
        BigDecimal cambio = null;
        String ref = null;
        if (medio == MedioPago.EFECTIVO) {
            if (valorRecibido == null || valorRecibido.compareTo(v.total()) < 0) {
                throw new NegocioException("PAGO_INSUFICIENTE", "El dinero recibido no cubre el total de $" + v.total().setScale(0) + ".");
            }
            recibido = valorRecibido.setScale(2, RoundingMode.HALF_UP);
            cambio = recibido.subtract(v.total());
        } else {
            if (referencia == null || referencia.trim().length() < 4) {
                throw new NegocioException("DATOS_INVALIDOS", "Digite el codigo o numero de referencia de la transferencia (minimo 4 caracteres).");
            }
            ref = referencia.trim();
        }
        String refVenta = "VENTA-" + ventaId;
        for (DetalleVenta d : v.detalles()) {
            Producto p = inventario.productoBloqueado(d.productoId());
            if (inventario.disponibleParaVenta(p.id()).compareTo(d.cantidad()) < 0) {
                throw new NegocioException("STOCK_INSUFICIENTE", "Mientras se cobraba se agoto " + p.nombre()
                        + ". Cancele la venta y vuelva a registrarla.");
            }
            inventario.descontar(p, d.cantidad(), true, TipoMovimiento.SALIDA_VENTA, refVenta, null, usuarioId, null);
        }
        ventaDAO.insertarPago(ventaId, medio, v.total(), recibido, cambio, ref);
        ventaDAO.cambiarEstado(ventaId, EstadoVenta.COMPLETADA);
        v.detalles().forEach(d -> evaluador.evaluarProducto(d.productoId()));
        evaluador.evaluarVencimientos();
        Venta confirmada = obtener(ventaId);
        if (confirmada.calcularTotal().compareTo(confirmada.total()) != 0) {
            throw new IllegalStateException("El total de la venta no coincide con sus detalles");
        }
        return confirmada;
    }

    /** RF-10: cancela una venta pendiente sin alterar el stock. */
    @Override
    @Transactional
    public Venta cancelar(long ventaId, long usuarioId) {
        Venta v = ventaDAO.buscarParaActualizar(ventaId)
                .orElseThrow(() -> new NegocioException("NO_ENCONTRADO", "La venta no existe."));
        if (v.estado() != EstadoVenta.PENDIENTE) {
            throw new NegocioException("ESTADO_INVALIDO", "Solo se pueden cancelar ventas pendientes de pago.");
        }
        ventaDAO.cambiarEstado(ventaId, EstadoVenta.CANCELADA);
        bitacora.registrar(usuarioId, "CANCELAR", "VENTA", ventaId, "Venta cancelada por $" + v.total().setScale(0)
                + " (sin afectar el stock)");
        return obtener(ventaId);
    }

    @Override
    public Venta obtener(long id) {
        return ventaDAO.buscar(id).orElseThrow(() -> new NegocioException("NO_ENCONTRADO", "La venta no existe."));
    }

    @Override
    public List<Venta> listar(LocalDate desde, LocalDate hasta, Long usuarioId) {
        return ventaDAO.listar(desde, hasta, usuarioId);
    }

    @Override
    public Map<String, Object> metricasDelDia(LocalDate hoy) {
        return reporteDAO.metricasDelDia(hoy);
    }

    @Override
    public List<Map<String, Object>> ventasUltimosDias(LocalDate desde) {
        return reporteDAO.ventasUltimosDias(desde);
    }

    @Override
    public List<Map<String, Object>> ventasPorProducto(LocalDate desde, LocalDate hasta) {
        return reporteDAO.ventasPorProducto(desde, hasta);
    }

    private static String fmt(BigDecimal v) {
        return v.stripTrailingZeros().toPlainString();
    }
}
