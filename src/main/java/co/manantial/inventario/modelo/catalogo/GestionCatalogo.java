package co.manantial.inventario.modelo.catalogo;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import co.manantial.inventario.config.NegocioException;
import co.manantial.inventario.persistencia.BitacoraDAO;
import co.manantial.inventario.persistencia.CategoriaDAO;
import co.manantial.inventario.persistencia.LoteDAO;
import co.manantial.inventario.persistencia.ParametroDAO;
import co.manantial.inventario.persistencia.ProductoDAO;
import co.manantial.inventario.persistencia.ProveedorDAO;

/** Gestion de productos, categorias y estructura Padre-Hijo (RF-03, RF-04). */
@Service
public class GestionCatalogo {

    private final ProductoDAO productoDAO;
    private final CategoriaDAO categoriaDAO;
    private final ProveedorDAO proveedorDAO;
    private final LoteDAO loteDAO;
    private final ParametroDAO parametroDAO;
    private final BitacoraDAO bitacora;
    private final EvaluadorAlertas alertas;

    public GestionCatalogo(ProductoDAO productoDAO, CategoriaDAO categoriaDAO, ProveedorDAO proveedorDAO, LoteDAO loteDAO,
                           ParametroDAO parametroDAO, BitacoraDAO bitacora, EvaluadorAlertas alertas) {
        this.productoDAO = productoDAO;
        this.categoriaDAO = categoriaDAO;
        this.proveedorDAO = proveedorDAO;
        this.loteDAO = loteDAO;
        this.parametroDAO = parametroDAO;
        this.bitacora = bitacora;
        this.alertas = alertas;
    }

    // ------------------------------------------------------------------ productos

    public List<ProductoConEstado> buscarConEstado(String texto, boolean soloActivos) {
        LocalDate hoy = LocalDate.now();
        int dias = parametroDAO.decimal(ParametroDAO.DIAS_VENCIMIENTO, "10").intValue();
        Map<Long, LocalDate> vencimientos = loteDAO.proximoVencimientoPorProducto();
        return productoDAO.buscar(texto, soloActivos).stream()
                .map(p -> estadoDe(p, vencimientos.get(p.id()), hoy, dias))
                .toList();
    }

    public Producto obtener(long id) {
        return productoDAO.buscarPorId(id).orElseThrow(() -> new NegocioException("NO_ENCONTRADO", "El producto no existe."));
    }

    public List<Lote> lotesDe(long productoId) {
        return loteDAO.deProducto(productoId);
    }

    @Transactional
    public Producto crear(Producto p, long usuarioId) {
        validar(p, null);
        long id = productoDAO.insertar(p);
        bitacora.registrar(usuarioId, "CREAR", "PRODUCTO", id, "Producto " + p.codigo() + " - " + p.nombre()
                + " precio venta " + p.precioVenta());
        Producto creado = obtener(id);
        alertas.evaluarProducto(creado);
        return creado;
    }

    @Transactional
    public Producto actualizar(long id, Producto p, long usuarioId) {
        Producto actual = obtener(id);
        validar(p, id);
        productoDAO.actualizar(id, p);
        if (actual.precioVenta().compareTo(p.precioVenta()) != 0 || actual.precioCompra().compareTo(p.precioCompra()) != 0) {
            bitacora.registrar(usuarioId, "CAMBIO_PRECIO", "PRODUCTO", id, actual.nombre() + ": compra " + actual.precioCompra()
                    + " -> " + p.precioCompra() + ", venta " + actual.precioVenta() + " -> " + p.precioVenta());
        }
        bitacora.registrar(usuarioId, "MODIFICAR", "PRODUCTO", id, "Se modifico el producto " + p.codigo() + " - " + p.nombre());
        Producto nuevo = obtener(id);
        alertas.evaluarProducto(nuevo);
        return nuevo;
    }

    /** No se borran productos: se inactivan para conservar el historial (CU Gestionar productos). */
    @Transactional
    public void cambiarActivo(long id, boolean activo, long usuarioId) {
        Producto p = obtener(id);
        productoDAO.cambiarActivo(id, activo);
        bitacora.registrar(usuarioId, activo ? "ACTIVAR" : "INACTIVAR", "PRODUCTO", id, p.codigo() + " - " + p.nombre());
    }

    private void validar(Producto p, Long idActual) {
        if (p.codigo() == null || p.codigo().isBlank() || p.nombre() == null || p.nombre().isBlank()) {
            throw new NegocioException("DATOS_INVALIDOS", "Codigo y nombre son obligatorios.");
        }
        if (p.categoriaId() == null || categoriaDAO.buscar(p.categoriaId()).isEmpty()) {
            throw new NegocioException("DATOS_INVALIDOS", "Seleccione una categoria valida.");
        }
        if (p.proveedorId() != null && proveedorDAO.buscar(p.proveedorId()).isEmpty()) {
            throw new NegocioException("DATOS_INVALIDOS", "El proveedor no existe.");
        }
        if (p.unidadMedida() == null) {
            throw new NegocioException("DATOS_INVALIDOS", "Seleccione la unidad de medida.");
        }
        if (positivo(p.precioCompra()) || positivo(p.precioVenta())) {
            throw new NegocioException("DATOS_INVALIDOS", "Los precios de compra y venta deben ser mayores a cero.");
        }
        if (p.stockMinimo() == null || p.stockMaximo() == null || p.stockMinimo().signum() < 0 || p.stockMaximo().signum() < 0) {
            throw new NegocioException("DATOS_INVALIDOS", "Stock minimo y maximo no pueden ser negativos.");
        }
        if (p.stockMaximo().signum() > 0 && p.stockMaximo().compareTo(p.stockMinimo()) < 0) {
            throw new NegocioException("DATOS_INVALIDOS", "El stock maximo no puede ser menor que el minimo.");
        }
        for (BigDecimal v : new BigDecimal[] {p.stockMinimo(), p.stockMaximo(), p.factorConversion()}) {
            if (v != null && v.stripTrailingZeros().scale() > 3) {
                throw new NegocioException("DATOS_INVALIDOS", "Las cantidades admiten maximo 3 decimales.");
            }
        }
        productoDAO.buscarPorCodigo(p.codigo().trim()).ifPresent(otro -> {
            if (!Objects.equals(otro.id(), idActual)) {
                throw new NegocioException("DUPLICADO", "Ya existe un producto con el codigo " + p.codigo() + ".");
            }
        });
        // RF-04: estructura Padre-Hijo
        if (p.productoPadreId() != null) {
            if (Objects.equals(p.productoPadreId(), idActual)) {
                throw new NegocioException("REGLA_PADRE_HIJO", "Un producto no puede ser su propio padre.");
            }
            if (p.factorConversion() == null || p.factorConversion().signum() <= 0) {
                throw new NegocioException("REGLA_PADRE_HIJO", "El factor de conversion debe ser mayor a cero.");
            }
            Producto padre = productoDAO.buscarPorId(p.productoPadreId())
                    .orElseThrow(() -> new NegocioException("REGLA_PADRE_HIJO", "El producto padre no existe."));
            if (padre.productoPadreId() != null) {
                throw new NegocioException("REGLA_PADRE_HIJO", "El producto padre no puede ser a su vez un producto hijo.");
            }
            if (idActual != null && !productoDAO.hijosDe(idActual).isEmpty()) {
                throw new NegocioException("REGLA_PADRE_HIJO", "Este producto ya es padre de otros; no puede tener padre.");
            }
        } else if (p.factorConversion() != null && p.factorConversion().signum() <= 0) {
            throw new NegocioException("REGLA_PADRE_HIJO", "El factor de conversion debe ser mayor a cero.");
        }
    }

    private static boolean positivo(BigDecimal v) {
        return v == null || v.signum() <= 0;
    }

    private ProductoConEstado estadoDe(Producto p, LocalDate proximoVenc, LocalDate hoy, int diasAlerta) {
        if (p.stockActual().signum() == 0) {
            return new ProductoConEstado(p, EstadoStock.ROJO, proximoVenc, "Sin existencias");
        }
        if (proximoVenc != null && !proximoVenc.isAfter(hoy)) {
            return new ProductoConEstado(p, EstadoStock.ROJO, proximoVenc, "Tiene lote caducado");
        }
        if (p.stockActual().compareTo(p.stockMinimo()) <= 0) {
            return new ProductoConEstado(p, EstadoStock.AMARILLO, proximoVenc, "En o bajo el stock minimo");
        }
        if (proximoVenc != null && proximoVenc.isBefore(hoy.plusDays(diasAlerta))) {
            return new ProductoConEstado(p, EstadoStock.AMARILLO, proximoVenc, "Lote proximo a vencer");
        }
        if (p.esPerecedero() && p.stockMaximo().signum() > 0 && p.stockActual().compareTo(p.stockMaximo()) >= 0) {
            return new ProductoConEstado(p, EstadoStock.AMARILLO, proximoVenc, "Perecedero en o sobre el stock maximo");
        }
        return new ProductoConEstado(p, EstadoStock.VERDE, proximoVenc, "Stock optimo");
    }

    // ------------------------------------------------------------------ categorias

    public List<Categoria> categorias() {
        return categoriaDAO.listar();
    }

    @Transactional
    public Categoria guardarCategoria(Long id, String nombre, String descripcion, boolean activa, long usuarioId) {
        if (nombre == null || nombre.isBlank()) {
            throw new NegocioException("DATOS_INVALIDOS", "El nombre de la categoria es obligatorio.");
        }
        long idFinal;
        if (id == null) {
            idFinal = categoriaDAO.insertar(nombre.trim(), descripcion);
            bitacora.registrar(usuarioId, "CREAR", "CATEGORIA", idFinal, nombre);
        } else {
            categoriaDAO.buscar(id).orElseThrow(() -> new NegocioException("NO_ENCONTRADO", "La categoria no existe."));
            categoriaDAO.actualizar(id, nombre.trim(), descripcion, activa);
            idFinal = id;
            bitacora.registrar(usuarioId, activa ? "MODIFICAR" : "INACTIVAR", "CATEGORIA", id, nombre);
        }
        return categoriaDAO.buscar(idFinal).orElseThrow();
    }
}
