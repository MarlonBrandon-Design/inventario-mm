package co.manantial.inventario.modelo.compras;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.fasterxml.jackson.annotation.JsonProperty;

/** Clase NotaRechazoParcial del diagrama de clases: idNota, motivo, diferencia. Se emite cuando lo recibido no coincide con lo facturado (RF-12). */
public record NotaRechazoParcial(@JsonProperty("id") Long idNota, Long recepcionId, Long productoId, String productoNombre,
                                 BigDecimal cantidadFacturada, BigDecimal cantidadRecibida, BigDecimal diferencia,
                                 BigDecimal valorDiferencia, String motivo, LocalDateTime fecha) { }
