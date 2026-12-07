package co.manantial.inventario.persistencia;

import java.time.LocalDate;
import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import co.manantial.inventario.modelo.usuarios.BitacoraAuditoria;

/** Solo inserta y consulta: la tabla tiene disparadores que impiden UPDATE y DELETE (AS-07). */
@Repository
public class BitacoraDAO implements Repositorio {

    private final JdbcTemplate jdbc;

    public BitacoraDAO(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public void registrar(long usuarioId, String accion, String entidad, Long entidadId, String detalle) {
        String d = detalle.length() > 500 ? detalle.substring(0, 500) : detalle;
        jdbc.update("INSERT INTO bitacora_auditoria (usuario_id, accion, entidad, entidad_id, detalle) VALUES (?,?,?,?,?)",
                usuarioId, accion, entidad, entidadId, d);
    }

    public List<BitacoraAuditoria> listar(LocalDate desde, LocalDate hasta) {
        return jdbc.query("""
                SELECT b.*, u.nombre_usuario FROM bitacora_auditoria b JOIN usuario u ON u.id = b.usuario_id
                WHERE b.fecha >= ? AND b.fecha < ? ORDER BY b.fecha DESC LIMIT 1000""",
                (rs, i) -> new BitacoraAuditoria(rs.getLong("id"), rs.getLong("usuario_id"), rs.getString("nombre_usuario"),
                        rs.getString("accion"), rs.getString("entidad"), ConexionBD.largo(rs, "entidad_id"), rs.getString("detalle"),
                        ConexionBD.fechaHora(rs, "fecha")),
                java.sql.Date.valueOf(desde), java.sql.Date.valueOf(hasta.plusDays(1)));
    }
}
