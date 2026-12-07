package co.manantial.inventario.modelo.ventas;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Pago de una venta (RF-09). En efectivo guarda lo recibido y el cambio; en transferencia, la referencia. */
public record Pago(Long id, Long ventaId, MedioPago medio, BigDecimal monto, BigDecimal montoRecibido,
                   BigDecimal cambio, String referencia, LocalDateTime fecha) { }
