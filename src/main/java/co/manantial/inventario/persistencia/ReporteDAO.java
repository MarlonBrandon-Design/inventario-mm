package co.manantial.inventario.persistencia;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

/** Consultas agregadas para los informes (RF-17) y el panel del Administrador (IU-02). */
@Repository
public class ReporteDAO implements Repositorio {

    private final JdbcTemplate jdbc;

    public ReporteDAO(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<Map<String, Object>> estadoInventario() {
        return jdbc.queryForList("""
                SELECT p.codigo, p.nombre, c.nombre AS categoria, p.unidad_medida, p.stock_actual, p.stock_minimo, p.stock_maximo,
                       p.precio_compra, p.precio_venta, ROUND(p.stock_actual * p.precio_compra, 2) AS valor_costo,
                       (SELECT MIN(l.fecha_vencimiento) FROM lote l WHERE l.producto_id = p.id AND l.cantidad_disponible > 0) AS proximo_vencimiento
                FROM producto p JOIN categoria c ON c.id = p.categoria_id
                WHERE p.activo ORDER BY c.nombre, p.nombre""");
    }

    public List<Map<String, Object>> movimientosResumen(LocalDate desde, LocalDate hasta) {
        return jdbc.queryForList("""
                SELECT p.codigo, p.nombre, m.tipo, SUM(m.cantidad) AS cantidad, COUNT(*) AS registros
                FROM movimiento_inventario m JOIN producto p ON p.id = m.producto_id
                WHERE m.fecha >= ? AND m.fecha < ?
                GROUP BY p.codigo, p.nombre, m.tipo ORDER BY p.nombre, m.tipo""",
                java.sql.Date.valueOf(desde), java.sql.Date.valueOf(hasta.plusDays(1)));
    }

    public List<Map<String, Object>> perdidasPorMerma(LocalDate desde, LocalDate hasta) {
        return jdbc.queryForList("""
                SELECT p.codigo, p.nombre, me.causa, SUM(m.cantidad) AS cantidad, SUM(me.costo_perdida) AS perdida, COUNT(*) AS registros
                FROM merma me JOIN movimiento_inventario m ON m.id = me.movimiento_id JOIN producto p ON p.id = m.producto_id
                WHERE m.fecha >= ? AND m.fecha < ?
                GROUP BY p.codigo, p.nombre, me.causa ORDER BY perdida DESC""",
                java.sql.Date.valueOf(desde), java.sql.Date.valueOf(hasta.plusDays(1)));
    }

    public List<Map<String, Object>> ventasPorProducto(LocalDate desde, LocalDate hasta) {
        return jdbc.queryForList("""
                SELECT p.codigo, p.nombre, p.unidad_medida, SUM(d.cantidad) AS cantidad, SUM(d.subtotal) AS total_vendido,
                       ROUND(SUM(d.subtotal - d.cantidad * p.precio_compra), 2) AS ganancia_estimada
                FROM detalle_venta d JOIN venta v ON v.id = d.venta_id JOIN producto p ON p.id = d.producto_id
                WHERE v.estado = 'COMPLETADA' AND v.fecha >= ? AND v.fecha < ?
                GROUP BY p.codigo, p.nombre, p.unidad_medida ORDER BY total_vendido DESC""",
                java.sql.Date.valueOf(desde), java.sql.Date.valueOf(hasta.plusDays(1)));
    }

    public Map<String, Object> metricasDelDia(LocalDate hoy) {
        return jdbc.queryForMap("""
                SELECT
                  (SELECT COUNT(*) FROM venta WHERE estado = 'COMPLETADA' AND fecha >= ?) AS ventas_hoy,
                  (SELECT COALESCE(SUM(total),0) FROM venta WHERE estado = 'COMPLETADA' AND fecha >= ?) AS total_hoy,
                  (SELECT COALESCE(SUM(p.monto),0) FROM pago p JOIN venta v ON v.id = p.venta_id
                     WHERE v.estado = 'COMPLETADA' AND v.fecha >= ? AND p.medio = 'EFECTIVO') AS efectivo_hoy,
                  (SELECT COALESCE(SUM(p.monto),0) FROM pago p JOIN venta v ON v.id = p.venta_id
                     WHERE v.estado = 'COMPLETADA' AND v.fecha >= ? AND p.medio = 'TRANSFERENCIA') AS transferencia_hoy,
                  (SELECT COALESCE(SUM(total),0) FROM venta WHERE estado = 'COMPLETADA' AND fecha >= ?) AS total_mes,
                  (SELECT COALESCE(SUM(me.costo_perdida),0) FROM merma me JOIN movimiento_inventario m ON m.id = me.movimiento_id
                     WHERE m.fecha >= ?) AS merma_mes,
                  (SELECT COUNT(*) FROM alerta WHERE NOT leida) AS alertas_pendientes,
                  (SELECT COUNT(*) FROM producto WHERE activo AND stock_actual <= stock_minimo) AS productos_bajo_minimo,
                  (SELECT COALESCE(SUM(stock_actual * precio_compra),0) FROM producto WHERE activo) AS valor_inventario
                """,
                java.sql.Date.valueOf(hoy), java.sql.Date.valueOf(hoy), java.sql.Date.valueOf(hoy), java.sql.Date.valueOf(hoy),
                java.sql.Date.valueOf(hoy.withDayOfMonth(1)), java.sql.Date.valueOf(hoy.withDayOfMonth(1)));
    }

    public List<Map<String, Object>> ventasUltimosDias(LocalDate desde) {
        return jdbc.queryForList("""
                SELECT DATE(fecha) AS dia, COUNT(*) AS ventas, SUM(total) AS total FROM venta
                WHERE estado = 'COMPLETADA' AND fecha >= ? GROUP BY DATE(fecha) ORDER BY dia""", java.sql.Date.valueOf(desde));
    }
}
