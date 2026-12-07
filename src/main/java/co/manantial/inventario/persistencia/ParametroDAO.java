package co.manantial.inventario.persistencia;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class ParametroDAO implements Repositorio {

    public static final String TOLERANCIA_MERMA = "TOLERANCIA_MERMA_PCT";
    public static final String DIAS_VENCIMIENTO = "DIAS_ALERTA_VENCIMIENTO";
    public static final String LIMITE_MERMA_MARGEN = "LIMITE_MERMA_MARGEN_PCT";

    private final JdbcTemplate jdbc;

    public ParametroDAO(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public BigDecimal decimal(String clave, String porDefecto) {
        List<String> v = jdbc.queryForList("SELECT valor FROM parametro WHERE clave = ?", String.class, clave);
        return new BigDecimal(v.isEmpty() ? porDefecto : v.get(0));
    }

    public List<Map<String, Object>> listar() {
        return jdbc.queryForList("SELECT clave, valor, descripcion FROM parametro ORDER BY clave");
    }

    public void guardar(String clave, String valor) {
        jdbc.update("UPDATE parametro SET valor = ? WHERE clave = ?", valor, clave);
    }
}
