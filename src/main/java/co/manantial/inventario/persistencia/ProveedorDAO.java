package co.manantial.inventario.persistencia;

import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import co.manantial.inventario.modelo.compras.Proveedor;

@Repository
public class ProveedorDAO implements Repositorio {

    private static final RowMapper<Proveedor> MAPA = (rs, i) -> new Proveedor(rs.getLong("id"), rs.getString("empresa_marca"),
            rs.getString("preventista_nombre"), rs.getString("telefono"), rs.getBoolean("activo"));

    private final JdbcTemplate jdbc;

    public ProveedorDAO(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<Proveedor> listar() {
        return jdbc.query("SELECT * FROM proveedor ORDER BY empresa_marca", MAPA);
    }

    public Optional<Proveedor> buscar(long id) {
        return jdbc.query("SELECT * FROM proveedor WHERE id = ?", MAPA, id).stream().findFirst();
    }

    public long insertar(Proveedor p) {
        return ConexionBD.insertar(jdbc, "INSERT INTO proveedor (empresa_marca, preventista_nombre, telefono) VALUES (?,?,?)",
                p.empresaMarca(), p.preventistaNombre(), p.telefono());
    }

    public void actualizar(long id, Proveedor p) {
        jdbc.update("UPDATE proveedor SET empresa_marca = ?, preventista_nombre = ?, telefono = ?, activo = ? WHERE id = ?",
                p.empresaMarca(), p.preventistaNombre(), p.telefono(), p.activo(), id);
    }
}
