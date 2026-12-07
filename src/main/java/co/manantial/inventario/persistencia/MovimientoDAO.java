package co.manantial.inventario.persistencia;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import co.manantial.inventario.modelo.catalogo.CausaMerma;
import co.manantial.inventario.modelo.catalogo.Merma;
import co.manantial.inventario.modelo.catalogo.MovimientoInventario;
import co.manantial.inventario.modelo.catalogo.TipoMovimiento;

@Repository
public class MovimientoDAO implements Repositorio {

    private final JdbcTemplate jdbc;

    public MovimientoDAO(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public long insertar(MovimientoInventario m) {
        long id = ConexionBD.insertar(jdbc, """
                INSERT INTO movimiento_inventario (producto_id, lote_id, tipo, cantidad, stock_resultante, costo_unitario,
                                                   referencia, motivo, usuario_id) VALUES (?,?,?,?,?,?,?,?,?)""",
                m.getProductoId(), m.getLoteId(), m.getTipo(), m.getCantidad(), m.getStockResultante(), m.getCostoUnitario(),
                m.getReferencia(), m.getMotivo(), m.getUsuarioId());
        m.setIdMovimiento(id);
        if (m instanceof Merma merma) {
            jdbc.update("INSERT INTO merma (movimiento_id, causa, porcentaje, costo_perdida, supera_tolerancia, justificacion) VALUES (?,?,?,?,?,?)",
                    id, merma.getCausa().name(), merma.getPorcentaje(), merma.getCostoPerdida(), merma.isSuperaTolerancia(),
                    merma.getJustificacion());
        }
        return id;
    }

    public List<MovimientoInventario> listar(LocalDate desde, LocalDate hasta, Long productoId, TipoMovimiento tipo) {
        StringBuilder sql = new StringBuilder("""
                SELECT m.*, p.nombre AS producto_nombre, u.nombre_usuario
                FROM movimiento_inventario m JOIN producto p ON p.id = m.producto_id JOIN usuario u ON u.id = m.usuario_id
                WHERE m.fecha >= ? AND m.fecha < ?""");
        List<Object> params = new ArrayList<>(List.of(java.sql.Date.valueOf(desde), java.sql.Date.valueOf(hasta.plusDays(1))));
        if (productoId != null) {
            sql.append(" AND m.producto_id = ?");
            params.add(productoId);
        }
        if (tipo != null) {
            sql.append(" AND m.tipo = ?");
            params.add(tipo.name());
        }
        sql.append(" ORDER BY m.fecha DESC, m.id DESC LIMIT 5000");
        return jdbc.query(sql.toString(), (rs, i) -> {
            MovimientoInventario m = new MovimientoInventario();
            m.setIdMovimiento(rs.getLong("id"));
            m.setProductoId(rs.getLong("producto_id"));
            m.setProductoNombre(rs.getString("producto_nombre"));
            m.setLoteId(ConexionBD.largo(rs, "lote_id"));
            m.setTipo(TipoMovimiento.valueOf(rs.getString("tipo")));
            m.setCantidad(rs.getBigDecimal("cantidad"));
            m.setStockResultante(rs.getBigDecimal("stock_resultante"));
            m.setCostoUnitario(rs.getBigDecimal("costo_unitario"));
            m.setReferencia(rs.getString("referencia"));
            m.setMotivo(rs.getString("motivo"));
            m.setUsuarioId(rs.getLong("usuario_id"));
            m.setUsuarioNombre(rs.getString("nombre_usuario"));
            m.setFecha(ConexionBD.fechaHora(rs, "fecha"));
            return m;
        }, params.toArray());
    }

    public List<Merma> mermas(LocalDate desde, LocalDate hasta) {
        return jdbc.query("""
                SELECT m.*, me.*, p.nombre AS producto_nombre, u.nombre_usuario
                FROM merma me JOIN movimiento_inventario m ON m.id = me.movimiento_id
                JOIN producto p ON p.id = m.producto_id JOIN usuario u ON u.id = m.usuario_id
                WHERE m.fecha >= ? AND m.fecha < ? ORDER BY m.fecha DESC""", (rs, i) -> {
            Merma m = new Merma();
            m.setIdMovimiento(rs.getLong("id"));
            m.setProductoId(rs.getLong("producto_id"));
            m.setProductoNombre(rs.getString("producto_nombre"));
            m.setLoteId(ConexionBD.largo(rs, "lote_id"));
            m.setCantidad(rs.getBigDecimal("cantidad"));
            m.setStockResultante(rs.getBigDecimal("stock_resultante"));
            m.setCostoUnitario(rs.getBigDecimal("costo_unitario"));
            m.setReferencia(rs.getString("referencia"));
            m.setMotivo(rs.getString("motivo"));
            m.setUsuarioId(rs.getLong("usuario_id"));
            m.setUsuarioNombre(rs.getString("nombre_usuario"));
            m.setFecha(ConexionBD.fechaHora(rs, "fecha"));
            m.setCausa(CausaMerma.valueOf(rs.getString("causa")));
            m.setPorcentaje(rs.getBigDecimal("porcentaje"));
            m.setCostoPerdida(rs.getBigDecimal("costo_perdida"));
            m.setSuperaTolerancia(rs.getBoolean("supera_tolerancia"));
            m.setJustificacion(rs.getString("justificacion"));
            return m;
        }, java.sql.Date.valueOf(desde), java.sql.Date.valueOf(hasta.plusDays(1)));
    }

    /** Perdida acumulada por merma de un producto en el mes en curso (RN-01). */
    public java.math.BigDecimal perdidaMermaMes(long productoId, LocalDate hoy) {
        return jdbc.queryForObject("""
                SELECT COALESCE(SUM(me.costo_perdida),0) FROM merma me JOIN movimiento_inventario m ON m.id = me.movimiento_id
                WHERE m.producto_id = ? AND m.fecha >= ?""", java.math.BigDecimal.class, productoId,
                java.sql.Date.valueOf(hoy.withDayOfMonth(1)));
    }

    /** Cantidad que ingreso o se vendio de un producto en el mes (base para el margen proyectado, RN-01). */
    public java.math.BigDecimal cantidadMes(long productoId, TipoMovimiento tipo, LocalDate hoy) {
        return jdbc.queryForObject("SELECT COALESCE(SUM(cantidad),0) FROM movimiento_inventario WHERE producto_id = ? AND tipo = ? AND fecha >= ?",
                java.math.BigDecimal.class, productoId, tipo.name(), java.sql.Date.valueOf(hoy.withDayOfMonth(1)));
    }
}
