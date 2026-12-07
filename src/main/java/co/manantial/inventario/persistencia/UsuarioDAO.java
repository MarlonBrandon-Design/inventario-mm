package co.manantial.inventario.persistencia;

import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import co.manantial.inventario.modelo.usuarios.Rol;
import co.manantial.inventario.modelo.usuarios.Usuario;

@Repository
public class UsuarioDAO implements Repositorio {

    private static final String COLS = "id, nombre_usuario, password_hash, nombre_completo, rol, activo, creado_en";
    private static final RowMapper<Usuario> MAPA = (rs, i) -> new Usuario(rs.getLong("id"), rs.getString("nombre_usuario"),
            rs.getString("password_hash"), Rol.valueOf(rs.getString("rol")), rs.getBoolean("activo"),
            rs.getString("nombre_completo"), ConexionBD.fechaHora(rs, "creado_en"));

    private final JdbcTemplate jdbc;

    public UsuarioDAO(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<Usuario> listar() {
        return jdbc.query("SELECT " + COLS + " FROM usuario ORDER BY nombre_usuario", MAPA);
    }

    public Optional<Usuario> buscarPorId(long id) {
        return jdbc.query("SELECT " + COLS + " FROM usuario WHERE id = ?", MAPA, id).stream().findFirst();
    }

    public Optional<Usuario> buscarPorNombreUsuario(String nombreUsuario) {
        return jdbc.query("SELECT " + COLS + " FROM usuario WHERE nombre_usuario = ?", MAPA, nombreUsuario).stream().findFirst();
    }

    public Optional<String> hashDe(long id) {
        return jdbc.queryForList("SELECT password_hash FROM usuario WHERE id = ?", String.class, id).stream().findFirst();
    }

    public long insertar(String nombreUsuario, String nombreCompleto, String hash, Rol rol) {
        return ConexionBD.insertar(jdbc, "INSERT INTO usuario (nombre_usuario, nombre_completo, password_hash, rol) VALUES (?,?,?,?)",
                nombreUsuario, nombreCompleto, hash, rol);
    }

    public void actualizar(long id, String nombreCompleto, Rol rol, boolean activo) {
        jdbc.update("UPDATE usuario SET nombre_completo = ?, rol = ?, activo = ? WHERE id = ?", nombreCompleto, rol.name(), activo, id);
    }

    public void cambiarHash(long id, String hash) {
        jdbc.update("UPDATE usuario SET password_hash = ? WHERE id = ?", hash, id);
    }

    public int contarAdministradoresActivos() {
        return jdbc.queryForObject("SELECT COUNT(*) FROM usuario WHERE rol = 'ADMINISTRADOR' AND activo", Integer.class);
    }
}
