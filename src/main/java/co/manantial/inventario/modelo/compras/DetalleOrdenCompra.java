package co.manantial.inventario.modelo.compras;

import java.math.BigDecimal;

public record DetalleOrdenCompra(Long id, Long ordenCompraId, Long productoId, String productoNombre,
                                 BigDecimal cantidad, BigDecimal costoUnitario) { }
