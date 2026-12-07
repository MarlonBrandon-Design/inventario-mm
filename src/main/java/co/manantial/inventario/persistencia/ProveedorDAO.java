package co.manantial.inventario.persistencia;

import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import co.manantial.inventario.modelo.compras.Proveedor;

@Repository
public class ProveedorDAO {

    private static final RowMapper<Proveedor> MAPA = (rs, i) -> new Proveedor(rs.getLong("id"), rs.getString("nit"),
            rs.getString("nombre"), rs.getString("telefono"), rs.getString("email"), rs.getBoolean("activo"));

    private final JdbcTemplate jdbc;

    public ProveedorDAO(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<Proveedor> listar() {
        return jdbc.query("SELECT * FROM proveedor ORDER BY nombre", MAPA);
    }

    public Optional<Proveedor> buscar(long id) {
        return jdbc.query("SELECT * FROM proveedor WHERE id = ?", MAPA, id).stream().findFirst();
    }

    public long insertar(Proveedor p) {
        return ConexionBD.insertar(jdbc, "INSERT INTO proveedor (nit, nombre, telefono, email) VALUES (?,?,?,?)",
                p.nit(), p.nombre(), p.telefono(), p.email());
    }

    public void actualizar(long id, Proveedor p) {
        jdbc.update("UPDATE proveedor SET nit = ?, nombre = ?, telefono = ?, email = ?, activo = ? WHERE id = ?",
                p.nit(), p.nombre(), p.telefono(), p.email(), p.activo(), id);
    }
}
