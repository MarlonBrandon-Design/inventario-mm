package co.manantial.inventario;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.junit.jupiter.api.Test;

import co.manantial.inventario.config.NegocioException;
import co.manantial.inventario.modelo.catalogo.GestionInventario;
import co.manantial.inventario.modelo.catalogo.Lote;
import co.manantial.inventario.modelo.catalogo.Producto;
import co.manantial.inventario.modelo.catalogo.UnidadMedida;
import co.manantial.inventario.modelo.ventas.GestionVentas;

/** Pruebas unitarias de reglas que no necesitan base de datos. */
class ReglasNegocioTest {

    private static Producto producto(boolean granel, UnidadMedida u) {
        return new Producto(1L, "123", "Prueba", 1L, "Cat", null, null, u, granel, false,
                new BigDecimal("2800"), new BigDecimal("4000"), BigDecimal.TEN, BigDecimal.ONE, BigDecimal.TEN, null, null, null, true);
    }

    @Test
    void subtotalEsPesoPorPrecioRF05() {
        assertEquals(new BigDecimal("1800.00"), GestionVentas.subtotal(new BigDecimal("0.450"), new BigDecimal("4000")));
        assertEquals(new BigDecimal("1235.00"), GestionVentas.subtotal(new BigDecimal("0.137"), new BigDecimal("9015")));
    }

    @Test
    void granelAdmiteTresDecimalesYNoMasIH01() {
        Producto arroz = producto(true, UnidadMedida.KG);
        assertEquals(new BigDecimal("0.450"), GestionInventario.validarCantidad(arroz, new BigDecimal("0.45")));
        assertEquals(new BigDecimal("1.001"), GestionInventario.validarCantidad(arroz, new BigDecimal("1.001")));
        assertThrows(NegocioException.class, () -> GestionInventario.validarCantidad(arroz, new BigDecimal("0.4505")));
        assertThrows(NegocioException.class, () -> GestionInventario.validarCantidad(arroz, BigDecimal.ZERO));
    }

    @Test
    void productoPorUnidadExigeEnteros() {
        Producto gaseosa = producto(false, UnidadMedida.UNIDAD);
        assertEquals(new BigDecimal("2.000"), GestionInventario.validarCantidad(gaseosa, new BigDecimal("2")));
        assertThrows(NegocioException.class, () -> GestionInventario.validarCantidad(gaseosa, new BigDecimal("1.5")));
    }

    @Test
    void loteCaducadoSiVenceHoyOAntesRF16() {
        LocalDate hoy = LocalDate.of(2026, 12, 7);
        Lote vence = new Lote(1L, 1L, "x", "L1", hoy, BigDecimal.ONE, BigDecimal.ONE, BigDecimal.ONE, null, null);
        Lote vencio = new Lote(2L, 1L, "x", "L2", hoy.minusDays(1), BigDecimal.ONE, BigDecimal.ONE, BigDecimal.ONE, null, null);
        Lote vigente = new Lote(3L, 1L, "x", "L3", hoy.plusDays(1), BigDecimal.ONE, BigDecimal.ONE, BigDecimal.ONE, null, null);
        assertTrue(vence.caducado(hoy));
        assertTrue(vencio.caducado(hoy));
        assertFalse(vigente.caducado(hoy));
    }
}
