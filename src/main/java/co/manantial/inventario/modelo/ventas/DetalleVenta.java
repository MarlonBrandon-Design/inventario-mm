package co.manantial.inventario.modelo.ventas;

import java.math.BigDecimal;

/** Linea de venta. subtotal = cantidad (peso con 3 decimales o unidades) x precio unitario (RF-05, RF-07). */
public record DetalleVenta(Long id, Long ventaId, Long productoId, String productoNombre, String unidadMedida,
                           BigDecimal cantidad, BigDecimal precioUnitario, BigDecimal subtotal) { }
