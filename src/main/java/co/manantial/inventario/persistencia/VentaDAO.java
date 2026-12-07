package co.manantial.inventario.persistencia;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import co.manantial.inventario.modelo.ventas.DetalleVenta;
import co.manantial.inventario.modelo.ventas.EstadoVenta;
import co.manantial.inventario.modelo.ventas.MedioPago;
import co.manantial.inventario.modelo.ventas.Pago;
import co.manantial.inventario.modelo.ventas.Venta;

@Repository
public class VentaDAO implements Repositorio {

    private static final String SELECT = "SELECT v.*, u.nombre_usuario FROM venta v JOIN usuario u ON u.id = v.usuario_id";

    private static final RowMapper<Venta> MAPA = (rs, i) -> new Venta(rs.getLong("id"), rs.getLong("usuario_id"),
            rs.getString("nombre_usuario"), ConexionBD.fechaHora(rs, "fecha"), rs.getBigDecimal("total"),
            EstadoVenta.valueOf(rs.getString("estado")), null, null);

    private final JdbcTemplate jdbc;

    public VentaDAO(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public long insertar(long usuarioId, BigDecimal total) {
        return ConexionBD.insertar(jdbc, "INSERT INTO venta (usuario_id, total, estado) VALUES (?,?,'PENDIENTE')", usuarioId, total);
    }

    public void insertarDetalle(long ventaId, long productoId, BigDecimal cantidad, BigDecimal precio, BigDecimal subtotal) {
        ConexionBD.insertar(jdbc, "INSERT INTO detalle_venta (venta_id, producto_id, cantidad, precio_unitario, subtotal) VALUES (?,?,?,?,?)",
                ventaId, productoId, cantidad, precio, subtotal);
    }

    public void insertarPago(long ventaId, MedioPago medio, BigDecimal monto, BigDecimal recibido, BigDecimal cambio, String referencia) {
        ConexionBD.insertar(jdbc, "INSERT INTO pago (venta_id, medio, monto, valor_recibido, cambio, referencia) VALUES (?,?,?,?,?,?)",
                ventaId, medio, monto, recibido, cambio, referencia);
    }

    public void cambiarEstado(long ventaId, EstadoVenta estado) {
        jdbc.update("UPDATE venta SET estado = ? WHERE id = ?", estado.name(), ventaId);
    }

    public Optional<Venta> buscar(long id) {
        return jdbc.query(SELECT + " WHERE v.id = ?", MAPA, id).stream().findFirst()
                .map(v -> v.conDetalles(detalles(id), pago(id).orElse(null)));
    }

    public Optional<Venta> buscarParaActualizar(long id) {
        jdbc.query("SELECT id FROM venta WHERE id = ? FOR UPDATE", rs -> { }, id);
        return buscar(id);
    }

    public List<DetalleVenta> detalles(long ventaId) {
        return jdbc.query("""
                SELECT d.*, p.nombre, p.unidad_medida FROM detalle_venta d JOIN producto p ON p.id = d.producto_id
                WHERE d.venta_id = ? ORDER BY d.id""",
                (rs, i) -> new DetalleVenta(rs.getLong("id"), rs.getLong("venta_id"), rs.getLong("producto_id"),
                        rs.getString("nombre"), rs.getString("unidad_medida"), rs.getBigDecimal("cantidad"),
                        rs.getBigDecimal("precio_unitario"), rs.getBigDecimal("subtotal")), ventaId);
    }

    public Optional<Pago> pago(long ventaId) {
        return jdbc.query("SELECT * FROM pago WHERE venta_id = ?", (rs, i) -> new Pago(rs.getLong("id"), rs.getLong("venta_id"),
                MedioPago.valueOf(rs.getString("medio")), rs.getBigDecimal("monto"), rs.getBigDecimal("valor_recibido"),
                rs.getBigDecimal("cambio"), rs.getString("referencia"), ConexionBD.fechaHora(rs, "fecha")), ventaId).stream().findFirst();
    }

    public List<Venta> listar(LocalDate desde, LocalDate hasta, Long usuarioId) {
        String filtroUsuario = usuarioId == null ? "" : " AND v.usuario_id = " + usuarioId.longValue();
        return jdbc.query(SELECT + " WHERE v.fecha >= ? AND v.fecha < ?" + filtroUsuario + " ORDER BY v.fecha DESC LIMIT 2000", MAPA,
                java.sql.Date.valueOf(desde), java.sql.Date.valueOf(hasta.plusDays(1)));
    }
}
