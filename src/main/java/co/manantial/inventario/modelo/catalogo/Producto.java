package co.manantial.inventario.modelo.catalogo;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;

/**
 * Producto del catalogo. Si tiene productoPadreId es un Producto Hijo (fraccion minorista)
 * y factorConversion indica cuantas unidades del Hijo salen de 1 unidad del Padre (RF-04).
 */
public record Producto(Long id, String codigo, String nombre, Long categoriaId, String categoriaNombre,
                       Long proveedorId, String proveedorNombre, UnidadMedida unidadMedida,
                       boolean esFraccionado, boolean esPerecedero,
                       BigDecimal precioCompra, BigDecimal precioVenta,
                       @JsonProperty("stockActual") BigDecimal stock, BigDecimal stockMinimo, BigDecimal stockMaximo,
                       Long productoPadreId, String productoPadreNombre, BigDecimal factorConversion,
                       boolean activo) {

    public boolean esHijo() {
        return productoPadreId != null;
    }

    /**
     * Costo real de una unidad (diagrama de clases). Para un Producto Hijo que nace al abrir un empaque,
     * es el costo del lote Padre dividido por el factor de conversion; para los demas, su precio de compra.
     */
    /**
     * RF-08: abrir un empaque del Producto Padre. Se invoca sobre el Producto Hijo y devuelve
     * cuantas unidades del hijo se obtienen (el factor de conversion).
     */
    public BigDecimal abrirEmpaque() {
        if (!esHijo()) {
            throw new co.manantial.inventario.config.NegocioException("REGLA_PADRE_HIJO", nombre + " no se fracciona desde un empaque padre.");
        }
        if (factorConversion == null || factorConversion.signum() <= 0) {
            throw new co.manantial.inventario.config.NegocioException("REGLA_PADRE_HIJO", "El factor de conversion debe ser mayor que cero (RF-04).");
        }
        return factorConversion;
    }

    public BigDecimal calcularCostoReal(BigDecimal costoUnidadPadre) {
        if (esHijo() && factorConversion != null && factorConversion.signum() > 0 && costoUnidadPadre != null) {
            return costoUnidadPadre.divide(factorConversion, 2, java.math.RoundingMode.HALF_UP);
        }
        return precioCompra;
    }
}
