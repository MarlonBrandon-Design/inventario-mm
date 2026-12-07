package co.manantial.inventario.modelo.catalogo;

import java.math.BigDecimal;

/**
 * Producto del catalogo. Si tiene productoPadreId es un Producto Hijo (fraccion minorista)
 * y factorConversion indica cuantas unidades del Hijo salen de 1 unidad del Padre (RF-04).
 */
public record Producto(Long id, String codigo, String nombre, Long categoriaId, String categoriaNombre,
                       Long proveedorId, String proveedorNombre, UnidadMedida unidadMedida,
                       boolean aGranel, boolean perecedero,
                       BigDecimal precioCompra, BigDecimal precioVenta,
                       BigDecimal stockActual, BigDecimal stockMinimo, BigDecimal stockMaximo,
                       Long productoPadreId, String productoPadreNombre, BigDecimal factorConversion,
                       boolean activo) {

    public boolean esHijo() {
        return productoPadreId != null;
    }
}
