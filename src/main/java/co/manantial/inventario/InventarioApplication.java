package co.manantial.inventario;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

import co.manantial.inventario.config.CertificadoHttps;

/**
 * Sistema de Gestion de Inventario M&M - Tienda El Manantial.
 * Arquitectura de 3 capas (RD-01) con MVC / BCE:
 *   Vista (navegador, /static) -> Controlador (controlador.*) -> Modelo (modelo.*) -> Persistencia (persistencia.*) -> MySQL.
 */
@SpringBootApplication
@EnableScheduling
public class InventarioApplication {

    public static void main(String[] args) {
        // Zona horaria de la tienda: las fechas de venta y vencimiento se evaluan en hora de Colombia
        java.util.TimeZone.setDefault(java.util.TimeZone.getTimeZone(System.getenv().getOrDefault("MM_ZONA", "America/Bogota")));
        CertificadoHttps.asegurarKeystore();   // IC-01: genera un certificado autofirmado si no existe
        SpringApplication.run(InventarioApplication.class, args);
    }
}
