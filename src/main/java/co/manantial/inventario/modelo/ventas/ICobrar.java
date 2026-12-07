package co.manantial.inventario.modelo.ventas;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * Interfaz ICobrar del diagrama de componentes: la ofrece el componente "Ventas y Recaudo" y la usan
 * "Controlador venta" y "Controlador AlertasReportes" (RF-05, RF-07 a RF-10, RF-16, IU-02).
 */
public interface ICobrar {

    record ItemVenta(Long productoId, BigDecimal cantidad) { }

    Map<String, Object> validarLinea(long productoId, BigDecimal cantidad);

    Venta crearVenta(List<ItemVenta> items, long usuarioId);

    Venta confirmar(long idVenta, MedioPago medio, BigDecimal valorRecibido, String referencia, long usuarioId);

    Venta cancelar(long idVenta, long usuarioId);

    Venta obtener(long idVenta);

    List<Venta> listar(LocalDate desde, LocalDate hasta, Long usuarioId);

    /** IU-02: metricas del dia para el panel del Administrador. */
    Map<String, Object> metricasDelDia(LocalDate hoy);

    List<Map<String, Object>> ventasUltimosDias(LocalDate desde);

    /** RF-17: reporte de ventas por producto. */
    List<Map<String, Object>> ventasPorProducto(LocalDate desde, LocalDate hasta);
}
