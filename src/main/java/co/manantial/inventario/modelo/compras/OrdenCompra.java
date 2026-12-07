package co.manantial.inventario.modelo.compras;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record OrdenCompra(Long id, Long proveedorId, String proveedorNombre, Long usuarioId, LocalDateTime fecha,
                          EstadoOrden estado, BigDecimal total, String observaciones, List<DetalleOrdenCompra> detalles) {

    public OrdenCompra conDetalles(List<DetalleOrdenCompra> d) {
        return new OrdenCompra(id, proveedorId, proveedorNombre, usuarioId, fecha, estado, total, observaciones, d);
    }
}
