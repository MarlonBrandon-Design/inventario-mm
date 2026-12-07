package co.manantial.inventario.persistencia;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.Comparator;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.GZIPOutputStream;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * AS-04: copia de seguridad automatica diaria de la base de datos (por defecto a las 11:00 p. m.).
 * Usa la herramienta mysqldump que se instala con MySQL y conserva los ultimos 30 archivos.
 */
@Component
public class RespaldoBD implements Repositorio {

    private static final Logger LOG = LoggerFactory.getLogger(RespaldoBD.class);
    private static final int CONSERVAR = 30;

    @Value("${spring.datasource.url}") private String url;
    @Value("${spring.datasource.username}") private String usuario;
    @Value("${spring.datasource.password}") private String clave;
    @Value("${mm.respaldo.activo:true}") private boolean activo;
    @Value("${mm.respaldo.carpeta:respaldos}") private String carpeta;
    @Value("${mm.respaldo.mysqldump:mysqldump}") private String mysqldump;

    @Scheduled(cron = "${mm.respaldo.cron:0 0 23 * * *}")
    public void respaldoDiario() {
        if (activo) {
            ejecutar();
        }
    }

    /** Genera el respaldo y devuelve el archivo, o null si no se pudo. */
    public File ejecutar() {
        Matcher m = Pattern.compile("jdbc:mysql://([^:/]+)(?::(\\d+))?/([^?]+)").matcher(url);
        if (!m.find()) {
            LOG.warn("[M&M] Respaldo omitido: URL de base de datos no reconocida");
            return null;
        }
        File dir = new File(carpeta);
        dir.mkdirs();
        File destino = new File(dir, "inventario_mm_" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmm")) + ".sql.gz");
        ProcessBuilder pb = new ProcessBuilder(mysqldump, "-h", m.group(1), "-P", m.group(2) == null ? "3306" : m.group(2),
                "-u", usuario, "--single-transaction", "--routines", "--triggers", "--no-tablespaces", m.group(3));
        pb.environment().put("MYSQL_PWD", clave);   // la clave no queda visible en la lista de procesos
        pb.redirectError(ProcessBuilder.Redirect.DISCARD);
        try {
            Process p = pb.start();
            try (InputStream in = p.getInputStream(); OutputStream out = new GZIPOutputStream(new FileOutputStream(destino))) {
                in.transferTo(out);
            }
            if (p.waitFor() != 0) {
                destino.delete();
                LOG.warn("[M&M] mysqldump termino con error; revise usuario y permisos");
                return null;
            }
            limpiarAntiguos(dir);
            LOG.info("[M&M] Respaldo diario creado: {}", destino.getAbsolutePath());
            return destino;
        } catch (Exception e) {
            destino.delete();
            LOG.warn("[M&M] No se pudo crear el respaldo ({}). Verifique que mysqldump este instalado.", e.getMessage());
            return null;
        }
    }

    private void limpiarAntiguos(File dir) {
        File[] archivos = dir.listFiles((d, n) -> n.startsWith("inventario_mm_") && n.endsWith(".sql.gz"));
        if (archivos != null && archivos.length > CONSERVAR) {
            Arrays.sort(archivos, Comparator.comparingLong(File::lastModified).reversed());
            for (int i = CONSERVAR; i < archivos.length; i++) {
                archivos[i].delete();
            }
        }
    }
}
