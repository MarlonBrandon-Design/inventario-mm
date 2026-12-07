package co.manantial.inventario.modelo.compras;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * Interfaz IStock del diagrama de componentes: la ofrece el componente "Compras y Proveedores"
 * y la usa "Controlador compras" para reponer el stock (RF-06, RF-11, RF-12).
 */
public interface IStock {

    record ItemOrden(Long productoId, BigDecimal cantidad, BigDecimal costoUnitario) { }

    record ItemRecepcion(Long productoId, BigDecimal cantidadFacturada, BigDecimal cantidadRecibida,
                         BigDecimal costoUnitario, LocalDate fechaVencimiento, String codigoLote, String motivoDiferencia) { }

    List<Proveedor> proveedores();

    Proveedor guardarProveedor(Long idProveedor, Proveedor p, long usuarioId);

    /** RF-11: productos en o bajo el minimo, agrupados por proveedor, con OrdenCompra.generarSugerencia(). */
    List<Map<String, Object>> generarSugerencias();

    OrdenCompra crearOrden(Long proveedorId, List<ItemOrden> items, String observaciones, long usuarioId);

    OrdenCompra cambiarEstadoOrden(long idOrden, EstadoOrden nuevo, long usuarioId);

    OrdenCompra obtenerOrden(long idOrden);

    List<OrdenCompra> ordenes();

    /** RF-12 / CUS-05: registra la entrada y emite la Nota de Rechazo Parcial si hay discrepancia. */
    RecepcionMercancia recibir(Long proveedorId, Long ordenId, String numeroDocumento, List<ItemRecepcion> items, long usuarioId);

    RecepcionMercancia obtenerRecepcion(long idRecepcion);

    List<RecepcionMercancia> recepciones();
}
