package co.manantial.inventario.persistencia;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import co.manantial.inventario.modelo.compras.DetalleOrdenCompra;
import co.manantial.inventario.modelo.compras.EstadoOrden;
import co.manantial.inventario.modelo.compras.OrdenCompra;

@Repository
public class OrdenCompraDAO implements Repositorio {

    private static final String SELECT = "SELECT o.*, pr.empresa_marca AS proveedor_nombre FROM orden_compra o JOIN proveedor pr ON pr.id = o.proveedor_id";

    private static final RowMapper<OrdenCompra> MAPA = (rs, i) -> new OrdenCompra(rs.getLong("id"), rs.getLong("proveedor_id"),
            rs.getString("proveedor_nombre"), rs.getLong("usuario_id"), ConexionBD.fechaHora(rs, "fecha"),
            EstadoOrden.valueOf(rs.getString("estado")), rs.getBigDecimal("total"), rs.getString("observaciones"), null);

    private final JdbcTemplate jdbc;

    public OrdenCompraDAO(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public long insertar(long proveedorId, long usuarioId, BigDecimal total, String observaciones) {
        return ConexionBD.insertar(jdbc, "INSERT INTO orden_compra (proveedor_id, usuario_id, total, observaciones) VALUES (?,?,?,?)",
                proveedorId, usuarioId, total, observaciones);
    }

    public void insertarDetalle(long ordenId, long productoId, BigDecimal cantidad, BigDecimal costo) {
        ConexionBD.insertar(jdbc, "INSERT INTO detalle_orden_compra (orden_compra_id, producto_id, cantidad, costo_unitario) VALUES (?,?,?,?)",
                ordenId, productoId, cantidad, costo);
    }

    public void cambiarEstado(long id, EstadoOrden estado) {
        jdbc.update("UPDATE orden_compra SET estado = ? WHERE id = ?", estado.name(), id);
    }

    public Optional<OrdenCompra> buscar(long id) {
        return jdbc.query(SELECT + " WHERE o.id = ?", MAPA, id).stream().findFirst().map(o -> o.conDetalles(detalles(id)));
    }

    public List<OrdenCompra> listar() {
        return jdbc.query(SELECT + " ORDER BY o.fecha DESC LIMIT 300", MAPA);
    }

    public List<DetalleOrdenCompra> detalles(long ordenId) {
        return jdbc.query("""
                SELECT d.*, p.nombre FROM detalle_orden_compra d JOIN producto p ON p.id = d.producto_id
                WHERE d.orden_compra_id = ? ORDER BY d.id""",
                (rs, i) -> new DetalleOrdenCompra(rs.getLong("id"), rs.getLong("orden_compra_id"), rs.getLong("producto_id"),
                        rs.getString("nombre"), rs.getBigDecimal("cantidad"), rs.getBigDecimal("costo_unitario")), ordenId);
    }
}
