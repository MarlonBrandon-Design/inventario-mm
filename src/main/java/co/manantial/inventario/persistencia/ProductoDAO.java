package co.manantial.inventario.persistencia;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import co.manantial.inventario.modelo.catalogo.Producto;
import co.manantial.inventario.modelo.catalogo.UnidadMedida;

@Repository
public class ProductoDAO implements Repositorio {

    private static final String SELECT = """
            SELECT p.*, c.nombre AS categoria_nombre, pr.empresa_marca AS proveedor_nombre, pp.nombre AS padre_nombre
            FROM producto p
            JOIN categoria c ON c.id = p.categoria_id
            LEFT JOIN proveedor pr ON pr.id = p.proveedor_id
            LEFT JOIN producto pp ON pp.id = p.producto_padre_id
            """;

    private static final RowMapper<Producto> MAPA = (rs, i) -> new Producto(rs.getLong("id"), rs.getString("codigo"),
            rs.getString("nombre"), rs.getLong("categoria_id"), rs.getString("categoria_nombre"),
            ConexionBD.largo(rs, "proveedor_id"), rs.getString("proveedor_nombre"), UnidadMedida.valueOf(rs.getString("unidad_medida")),
            rs.getBoolean("es_fraccionado"), rs.getBoolean("es_perecedero"), rs.getBigDecimal("precio_compra"),
            rs.getBigDecimal("precio_venta"), rs.getBigDecimal("stock_actual"), rs.getBigDecimal("stock_minimo"),
            rs.getBigDecimal("stock_maximo"), ConexionBD.largo(rs, "producto_padre_id"), rs.getString("padre_nombre"),
            rs.getBigDecimal("factor_conversion"), rs.getBoolean("activo"));

    private final JdbcTemplate jdbc;

    public ProductoDAO(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** Busqueda por codigo exacto o por nombre parcial (RP-01). */
    public List<Producto> buscar(String texto, boolean soloActivos) {
        StringBuilder sql = new StringBuilder(SELECT).append(" WHERE 1=1");
        List<Object> params = new ArrayList<>();
        if (soloActivos) {
            sql.append(" AND p.activo");
        }
        if (texto != null && !texto.isBlank()) {
            sql.append(" AND (p.codigo = ? OR p.nombre LIKE ?)");
            params.add(texto.trim());
            params.add("%" + texto.trim() + "%");
        }
        sql.append(" ORDER BY p.nombre LIMIT 300");
        return jdbc.query(sql.toString(), MAPA, params.toArray());
    }

    public Optional<Producto> buscarPorId(long id) {
        return jdbc.query(SELECT + " WHERE p.id = ?", MAPA, id).stream().findFirst();
    }

    /** Lee y bloquea la fila del producto dentro de la transaccion para evitar ventas simultaneas del mismo stock. */
    public Optional<Producto> buscarParaActualizar(long id) {
        jdbc.query("SELECT id FROM producto WHERE id = ? FOR UPDATE", rs -> { }, id);
        return buscarPorId(id);
    }

    public Optional<Producto> buscarPorCodigo(String codigo) {
        return jdbc.query(SELECT + " WHERE p.codigo = ?", MAPA, codigo).stream().findFirst();
    }

    public List<Producto> hijosDe(long padreId) {
        return jdbc.query(SELECT + " WHERE p.producto_padre_id = ?", MAPA, padreId);
    }

    public List<Producto> bajoMinimo() {
        return jdbc.query(SELECT + " WHERE p.activo AND p.stock_actual <= p.stock_minimo ORDER BY pr.empresa_marca, p.nombre", MAPA);
    }

    public long insertar(Producto p) {
        return ConexionBD.insertar(jdbc, """
                INSERT INTO producto (codigo, nombre, categoria_id, proveedor_id, unidad_medida, es_fraccionado, es_perecedero,
                  precio_compra, precio_venta, stock_minimo, stock_maximo, producto_padre_id, factor_conversion)
                VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?)""",
                p.codigo(), p.nombre(), p.categoriaId(), p.proveedorId(), p.unidadMedida(), p.esFraccionado(), p.esPerecedero(),
                p.precioCompra(), p.precioVenta(), p.stockMinimo(), p.stockMaximo(), p.productoPadreId(), p.factorConversion());
    }

    public void actualizar(long id, Producto p) {
        jdbc.update("""
                UPDATE producto SET codigo = ?, nombre = ?, categoria_id = ?, proveedor_id = ?, unidad_medida = ?, es_fraccionado = ?,
                  es_perecedero = ?, precio_compra = ?, precio_venta = ?, stock_minimo = ?, stock_maximo = ?,
                  producto_padre_id = ?, factor_conversion = ?, activo = ?
                WHERE id = ?""",
                p.codigo(), p.nombre(), p.categoriaId(), p.proveedorId(), p.unidadMedida().name(), p.esFraccionado(), p.esPerecedero(),
                p.precioCompra(), p.precioVenta(), p.stockMinimo(), p.stockMaximo(), p.productoPadreId(),
                p.factorConversion(), p.activo(), id);
    }

    public void cambiarActivo(long id, boolean activo) {
        jdbc.update("UPDATE producto SET activo = ? WHERE id = ?", activo, id);
    }

    /** Suma (o resta, si delta es negativo) al stock y devuelve el stock resultante (RF-13). */
    public BigDecimal sumarStock(long id, BigDecimal delta) {
        jdbc.update("UPDATE producto SET stock_actual = stock_actual + ? WHERE id = ?", delta, id);
        return jdbc.queryForObject("SELECT stock_actual FROM producto WHERE id = ?", BigDecimal.class, id);
    }

    public boolean tieneMovimientos(long id) {
        Integer n = jdbc.queryForObject("SELECT COUNT(*) FROM movimiento_inventario WHERE producto_id = ?", Integer.class, id);
        return n != null && n > 0;
    }
}
