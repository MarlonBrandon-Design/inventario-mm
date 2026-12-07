package co.manantial.inventario.persistencia;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import co.manantial.inventario.modelo.compras.NotaRechazoParcial;
import co.manantial.inventario.modelo.compras.RecepcionMercancia;

@Repository
public class RecepcionDAO implements Repositorio {

    private static final String SELECT = """
            SELECT r.*, pr.empresa_marca AS proveedor_nombre, u.nombre_usuario FROM recepcion_mercancia r
            JOIN proveedor pr ON pr.id = r.proveedor_id JOIN usuario u ON u.id = r.usuario_id""";

    private static final RowMapper<RecepcionMercancia> MAPA = (rs, i) -> new RecepcionMercancia(rs.getLong("id"),
            ConexionBD.largo(rs, "orden_compra_id"), rs.getLong("proveedor_id"), rs.getString("proveedor_nombre"),
            rs.getString("numero_documento"), rs.getLong("usuario_id"), rs.getString("nombre_usuario"),
            ConexionBD.fechaHora(rs, "fecha"), rs.getBigDecimal("peso_facturado"), rs.getBigDecimal("peso_recibido"),
            rs.getBigDecimal("total"), null);

    private final JdbcTemplate jdbc;

    public RecepcionDAO(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public boolean existeDocumento(long proveedorId, String numeroDocumento) {
        Integer n = jdbc.queryForObject("SELECT COUNT(*) FROM recepcion_mercancia WHERE proveedor_id = ? AND numero_documento = ?",
                Integer.class, proveedorId, numeroDocumento);
        return n != null && n > 0;
    }

    public long insertar(Long ordenId, long proveedorId, String numeroDocumento, long usuarioId) {
        return ConexionBD.insertar(jdbc, "INSERT INTO recepcion_mercancia (orden_compra_id, proveedor_id, numero_documento, usuario_id) VALUES (?,?,?,?)",
                ordenId, proveedorId, numeroDocumento, usuarioId);
    }

    public void cerrar(long id, BigDecimal pesoFacturado, BigDecimal pesoRecibido, BigDecimal total) {
        jdbc.update("UPDATE recepcion_mercancia SET peso_facturado = ?, peso_recibido = ?, total = ? WHERE id = ?",
                pesoFacturado, pesoRecibido, total, id);
    }

    public void insertarNota(long recepcionId, long productoId, BigDecimal facturada, BigDecimal recibida, BigDecimal diferencia,
                             BigDecimal valor, String motivo) {
        ConexionBD.insertar(jdbc, """
                INSERT INTO nota_rechazo_parcial (recepcion_id, producto_id, cantidad_facturada, cantidad_recibida, diferencia,
                  valor_diferencia, motivo) VALUES (?,?,?,?,?,?,?)""",
                recepcionId, productoId, facturada, recibida, diferencia, valor, motivo);
    }

    public Optional<RecepcionMercancia> buscar(long id) {
        return jdbc.query(SELECT + " WHERE r.id = ?", MAPA, id).stream().findFirst().map(r -> r.conNotas(notas(id)));
    }

    public List<RecepcionMercancia> listar() {
        return jdbc.query(SELECT + " ORDER BY r.fecha DESC LIMIT 300", MAPA);
    }

    public List<NotaRechazoParcial> notas(long recepcionId) {
        return jdbc.query("""
                SELECT n.*, p.nombre FROM nota_rechazo_parcial n JOIN producto p ON p.id = n.producto_id
                WHERE n.recepcion_id = ? ORDER BY n.id""",
                (rs, i) -> new NotaRechazoParcial(rs.getLong("id"), rs.getLong("recepcion_id"), rs.getLong("producto_id"),
                        rs.getString("nombre"), rs.getBigDecimal("cantidad_facturada"), rs.getBigDecimal("cantidad_recibida"),
                        rs.getBigDecimal("diferencia"), rs.getBigDecimal("valor_diferencia"), rs.getString("motivo"),
                        ConexionBD.fechaHora(rs, "fecha")), recepcionId);
    }
}
