package co.manantial.inventario.persistencia;

import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import co.manantial.inventario.modelo.catalogo.Categoria;

@Repository
public class CategoriaDAO implements Repositorio {

    private static final RowMapper<Categoria> MAPA = (rs, i) -> new Categoria(rs.getLong("id"), rs.getString("nombre"),
            rs.getString("descripcion"), rs.getBoolean("activa"));

    private final JdbcTemplate jdbc;

    public CategoriaDAO(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<Categoria> listar() {
        return jdbc.query("SELECT * FROM categoria ORDER BY nombre", MAPA);
    }

    public Optional<Categoria> buscar(long id) {
        return jdbc.query("SELECT * FROM categoria WHERE id = ?", MAPA, id).stream().findFirst();
    }

    public long insertar(String nombre, String descripcion) {
        return ConexionBD.insertar(jdbc, "INSERT INTO categoria (nombre, descripcion) VALUES (?,?)", nombre, descripcion);
    }

    public void actualizar(long id, String nombre, String descripcion, boolean activa) {
        jdbc.update("UPDATE categoria SET nombre = ?, descripcion = ?, activa = ? WHERE id = ?", nombre, descripcion, activa, id);
    }
}
