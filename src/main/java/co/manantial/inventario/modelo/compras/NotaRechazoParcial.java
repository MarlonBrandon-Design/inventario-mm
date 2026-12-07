package co.manantial.inventario.modelo.compras;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Se emite cuando lo recibido no coincide con lo facturado (RF-12). */
public record NotaRechazoParcial(Long id, Long recepcionId, Long productoId, String productoNombre,
                                 BigDecimal cantidadFacturada, BigDecimal cantidadRecibida, BigDecimal diferencia,
                                 BigDecimal valorDiferencia, String motivo, LocalDateTime fecha) { }
