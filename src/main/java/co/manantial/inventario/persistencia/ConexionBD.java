package co.manantial.inventario.persistencia;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;

/** ConexionBD: utilidades comunes de la capa de persistencia (la conexion la administra el pool Hikari de Spring). */
final class ConexionBD {

    private ConexionBD() { }

    /** Ejecuta un INSERT y devuelve el id autogenerado. */
    static long insertar(JdbcTemplate jdbc, String sql, Object... params) {
        KeyHolder kh = new GeneratedKeyHolder();
        jdbc.update(con -> {
            PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            for (int i = 0; i < params.length; i++) {
                Object p = params[i];
                if (p instanceof Enum<?> e) {
                    p = e.name();
                } else if (p instanceof LocalDate d) {
                    p = java.sql.Date.valueOf(d);
                } else if (p instanceof LocalDateTime t) {
                    p = Timestamp.valueOf(t);
                }
                ps.setObject(i + 1, p);
            }
            return ps;
        }, kh);
        return kh.getKey().longValue();
    }

    static LocalDateTime fechaHora(ResultSet rs, String col) throws SQLException {
        Timestamp t = rs.getTimestamp(col);
        return t == null ? null : t.toLocalDateTime();
    }

    static LocalDate fecha(ResultSet rs, String col) throws SQLException {
        java.sql.Date d = rs.getDate(col);
        return d == null ? null : d.toLocalDate();
    }

    static Long largo(ResultSet rs, String col) throws SQLException {
        long v = rs.getLong(col);
        return rs.wasNull() ? null : v;
    }
}
