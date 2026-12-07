package co.manantial.inventario.modelo.ventas;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record Venta(@JsonProperty("id") Long idVenta, Long usuarioId, String usuarioNombre, LocalDateTime fecha, BigDecimal total,
                    EstadoVenta estado, List<DetalleVenta> detalles, Pago pago) {

    /** Total = suma de los subtotales de sus detalles (RF-05). */
    public BigDecimal calcularTotal() {
        return detalles == null ? BigDecimal.ZERO
                : detalles.stream().map(DetalleVenta::subtotal).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public Venta conDetalles(List<DetalleVenta> d, Pago p) {
        return new Venta(idVenta, usuarioId, usuarioNombre, fecha, total, estado, d, p);
    }
}
