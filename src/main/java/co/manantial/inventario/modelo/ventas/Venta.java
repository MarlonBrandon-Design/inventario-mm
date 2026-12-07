package co.manantial.inventario.modelo.ventas;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record Venta(Long id, Long usuarioId, String usuarioNombre, LocalDateTime fecha, BigDecimal total,
                    EstadoVenta estado, List<DetalleVenta> detalles, Pago pago) {

    public Venta conDetalles(List<DetalleVenta> d, Pago p) {
        return new Venta(id, usuarioId, usuarioNombre, fecha, total, estado, d, p);
    }
}
