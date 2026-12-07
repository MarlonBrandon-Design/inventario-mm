package co.manantial.inventario.modelo.compras;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonProperty;

import co.manantial.inventario.modelo.catalogo.Producto;

/**
 * Clase OrdenCompra del diagrama de clases: idOrden, fecha, estado y generarSugerencia() (RF-11).
 * Un Proveedor recibe 0..* ordenes; cada orden tiene 1..* DetalleOrdenCompra y se recibe en 0..* recepciones.
 */
public record OrdenCompra(@JsonProperty("id") Long idOrden, Long proveedorId, String proveedorNombre, Long usuarioId,
                          LocalDateTime fecha, EstadoOrden estado, BigDecimal total, String observaciones,
                          List<DetalleOrdenCompra> detalles) {

    public OrdenCompra conDetalles(List<DetalleOrdenCompra> d) {
        return new OrdenCompra(idOrden, proveedorId, proveedorNombre, usuarioId, fecha, estado, total, observaciones, d);
    }

    /**
     * RF-11: cantidad sugerida para reponer un producto que esta en o bajo su stock minimo.
     * Se pide hasta el stock maximo (o el doble del minimo si no hay maximo); por unidad se redondea hacia arriba.
     */
    public static BigDecimal generarSugerencia(Producto p) {
        BigDecimal objetivo = p.stockMaximo().signum() > 0 ? p.stockMaximo() : p.stockMinimo().multiply(BigDecimal.valueOf(2));
        BigDecimal sugerida = objetivo.subtract(p.stock());
        if (!p.esFraccionado()) {
            sugerida = sugerida.setScale(0, RoundingMode.CEILING);
        }
        return sugerida.signum() <= 0 ? BigDecimal.ONE : sugerida;
    }
}
