package co.manantial.inventario.persistencia;

import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.Statement;

import javax.sql.DataSource;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.jdbc.datasource.init.ScriptUtils;
import org.springframework.stereotype.Component;

/**
 * Clase de apoyo de Persistencia para el despliegue en la nube (RD-01, IS-01).
 * Si MM_INICIALIZAR_BD=true y la base no tiene tablas, ejecuta 01_esquema.sql y 02_datos_iniciales.sql
 * (los mismos scripts de la carpeta database/). Si las tablas ya existen no hace nada.
 */
@Component
public class InicializadorBD implements ApplicationRunner, Repositorio {

    private static final Logger LOG = LoggerFactory.getLogger(InicializadorBD.class);

    private final DataSource dataSource;
    @Value("${mm.bd.inicializar:false}") private boolean inicializar;

    public InicializadorBD(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public void run(ApplicationArguments args) throws Exception {
        if (!inicializar) {
            return;
        }
        try (Connection c = dataSource.getConnection()) {
            try (var rs = c.getMetaData().getTables(c.getCatalog(), null, "usuario", null)) {
                if (rs.next()) {
                    LOG.info("[M&M] La base ya tiene tablas; no se inicializa.");
                    return;
                }
            }
            LOG.info("[M&M] Base vacia: creando tablas y datos iniciales...");
            ejecutar(c, "bd/01_esquema.sql");
            ejecutar(c, "bd/02_datos_iniciales.sql");
            LOG.info("[M&M] Base inicializada.");
        }
    }

    /** Ejecuta un script; el bloque DELIMITER $$ ... DELIMITER ; (triggers) se ejecuta aparte. */
    private void ejecutar(Connection c, String recurso) throws Exception {
        String sql = new String(new ClassPathResource(recurso).getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        // En la nube la base ya viene creada en la URL: se omiten CREATE DATABASE y USE
        sql = sql.replaceAll("(?is)CREATE DATABASE.*?;", "").replaceAll("(?im)^USE\\s+\\w+\\s*;", "");
        int ini = sql.indexOf("DELIMITER $$");
        String bloque = null;
        if (ini >= 0) {
            int fin = sql.indexOf("DELIMITER ;", ini);
            bloque = sql.substring(ini + "DELIMITER $$".length(), fin);
            sql = sql.substring(0, ini) + sql.substring(fin + "DELIMITER ;".length());
        }
        ScriptUtils.executeSqlScript(c, new ByteArrayResource(sql.getBytes(StandardCharsets.UTF_8)));
        if (bloque != null) {
            try (Statement st = c.createStatement()) {
                for (String parte : bloque.split("\\$\\$")) {
                    if (!parte.isBlank()) {
                        st.execute(parte.trim());
                    }
                }
            }
        }
    }
}
