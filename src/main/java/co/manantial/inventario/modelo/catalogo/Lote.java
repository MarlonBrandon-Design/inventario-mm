package co.manantial.inventario.modelo.catalogo;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** Lote de un producto con su fecha de vencimiento obligatoria (RF-06). */
public record Lote(@JsonProperty("id") Long idLote, Long productoId, String productoNombre, String codigoLote, LocalDate fechaVencimiento,
                   BigDecimal cantidadInicial, @JsonProperty("cantidadDisponible") BigDecimal cantidad, BigDecimal costoUnitario,
                   LocalDateTime fechaIngreso, Long recepcionId) {

    /** RF-16: un lote esta caducado si su fecha de vencimiento es igual o anterior a hoy. */
    public boolean caducado(LocalDate hoy) {
        return !fechaVencimiento.isAfter(hoy);
    }

    /** Atributo "caducado" del diagrama de clases, calculado con la fecha de hoy. */
    @JsonProperty("caducado")
    public boolean caducado() {
        return caducado(LocalDate.now());
    }

    /** Dias que faltan para el vencimiento (negativo si ya vencio). Base de la alerta de RF-15. */
    public int diasParaVencer(LocalDate hoy) {
        return (int) java.time.temporal.ChronoUnit.DAYS.between(hoy, fechaVencimiento);
    }

    /** diasParaVencer(): int del diagrama de clases, con la fecha de hoy. */
    public int diasParaVencer() {
        return diasParaVencer(LocalDate.now());
    }
}
