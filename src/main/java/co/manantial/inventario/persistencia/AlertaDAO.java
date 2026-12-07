package co.manantial.inventario.persistencia;

import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import co.manantial.inventario.modelo.catalogo.Alerta;
import co.manantial.inventario.modelo.catalogo.NivelAlerta;
import co.manantial.inventario.modelo.catalogo.TipoAlerta;

@Repository
public class AlertaDAO implements Repositorio {

    private static final RowMapper<Alerta> MAPA = (rs, i) -> new Alerta(rs.getLong("id"), rs.getLong("producto_id"),
            rs.getString("producto_nombre"), ConexionBD.largo(rs, "lote_id"), TipoAlerta.valueOf(rs.getString("tipo")),
            NivelAlerta.valueOf(rs.getString("nivel")), rs.getString("mensaje"), ConexionBD.fechaHora(rs, "fecha"), rs.getBoolean("leida"));

    private final JdbcTemplate jdbc;

    public AlertaDAO(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** Crea la alerta solo si no hay una igual pendiente (evita duplicados). Devuelve true si la creo. */
    public boolean crearSiNoExiste(long productoId, Long loteId, TipoAlerta tipo, NivelAlerta nivel, String mensaje) {
        Integer n = jdbc.queryForObject("""
                SELECT COUNT(*) FROM alerta WHERE producto_id = ? AND tipo = ? AND NOT leida
                AND (lote_id <=> ?)""", Integer.class, productoId, tipo.name(), loteId);
        if (n != null && n > 0) {
            jdbc.update("UPDATE alerta SET nivel = ?, mensaje = ? WHERE producto_id = ? AND tipo = ? AND NOT leida AND (lote_id <=> ?)",
                    nivel.name(), mensaje, productoId, tipo.name(), loteId);
            return false;
        }
        ConexionBD.insertar(jdbc, "INSERT INTO alerta (producto_id, lote_id, tipo, nivel, mensaje) VALUES (?,?,?,?,?)",
                productoId, loteId, tipo, nivel, mensaje);
        return true;
    }

    /** Siempre crea la alerta (eventos puntuales como una merma). */
    public void crear(long productoId, Long loteId, TipoAlerta tipo, NivelAlerta nivel, String mensaje) {
        ConexionBD.insertar(jdbc, "INSERT INTO alerta (producto_id, lote_id, tipo, nivel, mensaje) VALUES (?,?,?,?,?)",
                productoId, loteId, tipo, nivel, mensaje);
    }

    /** Cierra automaticamente las alertas cuya condicion ya no se cumple. */
    public void cerrarPendientes(long productoId, TipoAlerta tipo) {
        jdbc.update("UPDATE alerta SET leida = TRUE WHERE producto_id = ? AND tipo = ? AND NOT leida", productoId, tipo.name());
    }

    public void cerrarTipoDeLote(long loteId, TipoAlerta tipo) {
        jdbc.update("UPDATE alerta SET leida = TRUE WHERE lote_id = ? AND tipo = ? AND NOT leida", loteId, tipo.name());
    }

    public void cerrarDeLote(long loteId) {
        jdbc.update("UPDATE alerta SET leida = TRUE WHERE lote_id = ? AND NOT leida AND tipo IN ('PROXIMO_VENCER','LOTE_VENCIDO')", loteId);
    }

    public List<Alerta> listar(boolean soloPendientes) {
        return jdbc.query("SELECT a.*, p.nombre AS producto_nombre FROM alerta a JOIN producto p ON p.id = a.producto_id "
                + (soloPendientes ? "WHERE NOT a.leida " : "") + "ORDER BY a.leida, a.nivel = 'AMARILLO', a.fecha DESC LIMIT 500", MAPA);
    }

    public void marcarLeida(long id) {
        jdbc.update("UPDATE alerta SET leida = TRUE WHERE id = ?", id);
    }

    public int contarPendientes() {
        return jdbc.queryForObject("SELECT COUNT(*) FROM alerta WHERE NOT leida", Integer.class);
    }
}
