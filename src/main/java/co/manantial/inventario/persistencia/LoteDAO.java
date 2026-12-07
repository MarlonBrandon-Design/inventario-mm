package co.manantial.inventario.persistencia;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import co.manantial.inventario.modelo.catalogo.Lote;

@Repository
public class LoteDAO implements Repositorio {

    private static final String SELECT = "SELECT l.*, p.nombre AS producto_nombre FROM lote l JOIN producto p ON p.id = l.producto_id";

    private static final RowMapper<Lote> MAPA = (rs, i) -> new Lote(rs.getLong("id"), rs.getLong("producto_id"),
            rs.getString("producto_nombre"), rs.getString("codigo_lote"), ConexionBD.fecha(rs, "fecha_vencimiento"),
            rs.getBigDecimal("cantidad_inicial"), rs.getBigDecimal("cantidad_disponible"), rs.getBigDecimal("costo_unitario"),
            ConexionBD.fechaHora(rs, "fecha_ingreso"), ConexionBD.largo(rs, "recepcion_id"));

    private final JdbcTemplate jdbc;

    public LoteDAO(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public long insertar(long productoId, String codigoLote, LocalDate vencimiento, BigDecimal cantidad,
                         BigDecimal costoUnitario, Long recepcionId) {
        return ConexionBD.insertar(jdbc, """
                INSERT INTO lote (producto_id, codigo_lote, fecha_vencimiento, cantidad_inicial, cantidad_disponible,
                                  costo_unitario, recepcion_id) VALUES (?,?,?,?,?,?,?)""",
                productoId, codigoLote, vencimiento, cantidad, cantidad, costoUnitario, recepcionId);
    }

    /** Lotes con existencias, primero los que vencen antes (FEFO). */
    public List<Lote> conExistencias(long productoId) {
        return jdbc.query(SELECT + " WHERE l.producto_id = ? AND l.cantidad_disponible > 0 ORDER BY l.fecha_vencimiento, l.id FOR UPDATE",
                MAPA, productoId);
    }

    public List<Lote> deProducto(long productoId) {
        return jdbc.query(SELECT + " WHERE l.producto_id = ? ORDER BY l.fecha_vencimiento DESC, l.id DESC LIMIT 100", MAPA, productoId);
    }

    /** Lotes con existencias que vencen hasta la fecha indicada (incluye los ya vencidos). */
    public List<Lote> vencenHasta(LocalDate limite) {
        return jdbc.query(SELECT + " WHERE p.activo AND l.cantidad_disponible > 0 AND l.fecha_vencimiento <= ? ORDER BY l.fecha_vencimiento",
                MAPA, java.sql.Date.valueOf(limite));
    }

    /** Existencias vendibles: lotes cuya fecha de vencimiento es posterior a hoy (RF-16). */
    public BigDecimal disponibleVigente(long productoId, LocalDate hoy) {
        return jdbc.queryForObject("SELECT COALESCE(SUM(cantidad_disponible),0) FROM lote WHERE producto_id = ? AND fecha_vencimiento > ?",
                BigDecimal.class, productoId, java.sql.Date.valueOf(hoy));
    }

    public BigDecimal disponibleCaducado(long productoId, LocalDate hoy) {
        return jdbc.queryForObject("SELECT COALESCE(SUM(cantidad_disponible),0) FROM lote WHERE producto_id = ? AND fecha_vencimiento <= ?",
                BigDecimal.class, productoId, java.sql.Date.valueOf(hoy));
    }

    /** Fecha de vencimiento mas proxima, por producto, de los lotes con existencias (para el semaforo IU-03). */
    public java.util.Map<Long, LocalDate> proximoVencimientoPorProducto() {
        java.util.Map<Long, LocalDate> mapa = new java.util.HashMap<>();
        jdbc.query("SELECT producto_id, MIN(fecha_vencimiento) AS f FROM lote WHERE cantidad_disponible > 0 GROUP BY producto_id",
                rs -> { mapa.put(rs.getLong("producto_id"), ConexionBD.fecha(rs, "f")); });
        return mapa;
    }

    public void descontar(long loteId, BigDecimal cantidad) {
        jdbc.update("UPDATE lote SET cantidad_disponible = cantidad_disponible - ? WHERE id = ?", cantidad, loteId);
    }

    public void sumar(long loteId, BigDecimal cantidad) {
        jdbc.update("UPDATE lote SET cantidad_disponible = cantidad_disponible + ? WHERE id = ?", cantidad, loteId);
    }
}
