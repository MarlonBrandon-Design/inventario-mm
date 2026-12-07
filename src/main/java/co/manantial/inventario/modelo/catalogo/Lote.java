package co.manantial.inventario.modelo.catalogo;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** Lote de un producto con su fecha de vencimiento obligatoria (RF-06). */
public record Lote(Long id, Long productoId, String productoNombre, String codigoLote, LocalDate fechaVencimiento,
                   BigDecimal cantidadInicial, BigDecimal cantidadDisponible, BigDecimal costoUnitario,
                   LocalDateTime fechaIngreso, Long recepcionId) {

    /** RF-16: un lote esta caducado si su fecha de vencimiento es igual o anterior a hoy. */
    public boolean caducado(LocalDate hoy) {
        return !fechaVencimiento.isAfter(hoy);
    }

    /** Dias que faltan para el vencimiento (negativo si ya vencio). Base de la alerta de RF-15. */
    public long diasParaVencer(LocalDate hoy) {
        return java.time.temporal.ChronoUnit.DAYS.between(hoy, fechaVencimiento);
    }
}
