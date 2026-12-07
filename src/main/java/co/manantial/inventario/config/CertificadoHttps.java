package co.manantial.inventario.config;

import java.io.File;
import java.nio.file.Path;

/**
 * Genera, la primera vez, un certificado autofirmado para servir la aplicacion por HTTPS (IC-01).
 * Usa la herramienta keytool que viene con el JDK. En produccion se reemplaza por un certificado real.
 */
public final class CertificadoHttps {

    private CertificadoHttps() { }

    public static void asegurarKeystore() {
        if ("false".equalsIgnoreCase(System.getenv().getOrDefault("MM_SSL", "true"))) {
            return;
        }
        String ruta = System.getenv().getOrDefault("MM_KEYSTORE", "certificados/mm-keystore.p12");
        String clave = System.getenv().getOrDefault("MM_KEYSTORE_CLAVE", "cambiar-esta-clave");
        File archivo = new File(ruta);
        if (archivo.exists()) {
            return;
        }
        if (archivo.getParentFile() != null) {
            archivo.getParentFile().mkdirs();
        }
        String keytool = Path.of(System.getProperty("java.home"), "bin", "keytool").toString();
        try {
            Process p = new ProcessBuilder(keytool, "-genkeypair", "-alias", "inventario-mm",
                    "-keyalg", "RSA", "-keysize", "2048", "-validity", "825",
                    "-storetype", "PKCS12", "-keystore", ruta, "-storepass", clave,
                    "-dname", "CN=localhost, OU=Inventario MM, O=Tienda El Manantial, C=CO",
                    "-ext", "SAN=dns:localhost,ip:127.0.0.1")
                    .inheritIO().start();
            if (p.waitFor() != 0) {
                throw new IllegalStateException("keytool termino con error");
            }
            System.out.println("[M&M] Certificado HTTPS autofirmado creado en " + archivo.getAbsolutePath());
        } catch (Exception e) {
            throw new IllegalStateException("No se pudo crear el certificado HTTPS. Use MM_SSL=false para pruebas sin HTTPS.", e);
        }
    }
}
