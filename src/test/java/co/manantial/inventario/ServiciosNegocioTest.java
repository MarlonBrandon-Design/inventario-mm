package co.manantial.inventario;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import co.manantial.inventario.config.NegocioException;
import co.manantial.inventario.modelo.catalogo.CausaMerma;
import co.manantial.inventario.modelo.catalogo.EvaluadorAlertas;
import co.manantial.inventario.modelo.catalogo.GestionCatalogo;
import co.manantial.inventario.modelo.catalogo.GestionInventario;
import co.manantial.inventario.modelo.catalogo.Lote;
import co.manantial.inventario.modelo.catalogo.Merma;
import co.manantial.inventario.modelo.catalogo.Producto;
import co.manantial.inventario.modelo.catalogo.UnidadMedida;
import co.manantial.inventario.modelo.compras.GestionCompras;
import co.manantial.inventario.modelo.compras.Proveedor;
import co.manantial.inventario.modelo.ventas.DetalleVenta;
import co.manantial.inventario.modelo.ventas.EstadoVenta;
import co.manantial.inventario.modelo.ventas.GestionVentas;
import co.manantial.inventario.modelo.ventas.MedioPago;
import co.manantial.inventario.modelo.ventas.Venta;
import co.manantial.inventario.persistencia.AlertaDAO;
import co.manantial.inventario.persistencia.BitacoraDAO;
import co.manantial.inventario.persistencia.CategoriaDAO;
import co.manantial.inventario.persistencia.LoteDAO;
import co.manantial.inventario.persistencia.MovimientoDAO;
import co.manantial.inventario.persistencia.OrdenCompraDAO;
import co.manantial.inventario.persistencia.ParametroDAO;
import co.manantial.inventario.persistencia.ProductoDAO;
import co.manantial.inventario.persistencia.ProveedorDAO;
import co.manantial.inventario.persistencia.RecepcionDAO;
import co.manantial.inventario.persistencia.VentaDAO;

/** Pruebas de las reglas de negocio de la capa Modelo, con los DAO simulados (Mockito). */
class ServiciosNegocioTest {

    private static Producto producto(long id, Long padreId, BigDecimal factor, BigDecimal stock) {
        return new Producto(id, "C" + id, "Producto " + id, 1L, "Cat", null, null, UnidadMedida.KG, true, false,
                new BigDecimal("2800"), new BigDecimal("4000"), stock, BigDecimal.ONE, BigDecimal.TEN, padreId, null, factor, true);
    }

    // ---------------------------------------------------------------- RF-04
    private GestionCatalogo catalogo(ProductoDAO productoDAO) {
        CategoriaDAO categoriaDAO = mock(CategoriaDAO.class);
        when(categoriaDAO.buscar(anyLong())).thenReturn(Optional.of(new co.manantial.inventario.modelo.catalogo.Categoria(1L, "Granos", null, true)));
        return new GestionCatalogo(productoDAO, categoriaDAO, mock(ProveedorDAO.class), mock(LoteDAO.class), mock(ParametroDAO.class),
                mock(BitacoraDAO.class), mock(EvaluadorAlertas.class));
    }

    @Test
    void productoNoPuedeSerSuPropioPadreRF04() {
        ProductoDAO dao = mock(ProductoDAO.class);
        when(dao.buscarPorId(5L)).thenReturn(Optional.of(producto(5, null, null, BigDecimal.ONE)));
        when(dao.buscarPorCodigo(anyString())).thenReturn(Optional.empty());
        NegocioException e = assertThrows(NegocioException.class,
                () -> catalogo(dao).actualizar(5L, producto(5, 5L, new BigDecimal("25"), BigDecimal.ONE), 1L));
        assertEquals("REGLA_PADRE_HIJO", e.getCodigo());
    }

    @Test
    void factorDeConversionDebeSerMayorACeroRF04() {
        ProductoDAO dao = mock(ProductoDAO.class);
        when(dao.buscarPorCodigo(anyString())).thenReturn(Optional.empty());
        NegocioException e = assertThrows(NegocioException.class,
                () -> catalogo(dao).crear(producto(7, 1L, BigDecimal.ZERO, BigDecimal.ZERO), 1L));
        assertEquals("REGLA_PADRE_HIJO", e.getCodigo());
        verify(dao, never()).insertar(any());
    }

    @Test
    void codigoDeProductoDuplicadoSeRechaza() {
        ProductoDAO dao = mock(ProductoDAO.class);
        when(dao.buscarPorCodigo("C9")).thenReturn(Optional.of(producto(3, null, null, BigDecimal.ONE)));
        NegocioException e = assertThrows(NegocioException.class, () -> catalogo(dao).crear(producto(9, null, null, BigDecimal.ZERO), 1L));
        assertEquals("DUPLICADO", e.getCodigo());
    }

    // ---------------------------------------------------------------- RF-14
    @Test
    void mermaSobreLaToleranciaExigeJustificacionRF14() {
        ProductoDAO productoDAO = mock(ProductoDAO.class);
        when(productoDAO.buscarParaActualizar(2L)).thenReturn(Optional.of(producto(2, null, null, new BigDecimal("10.000"))));
        ParametroDAO parametros = mock(ParametroDAO.class);
        when(parametros.decimal(eq(ParametroDAO.TOLERANCIA_MERMA), anyString())).thenReturn(new BigDecimal("2"));
        MovimientoDAO movimientos = mock(MovimientoDAO.class);
        GestionInventario inv = new GestionInventario(productoDAO, mock(LoteDAO.class), movimientos, mock(AlertaDAO.class), parametros,
                mock(BitacoraDAO.class), mock(EvaluadorAlertas.class));
        // 0.5 de 10 = 5 % > 2 %
        NegocioException e = assertThrows(NegocioException.class,
                () -> inv.registrarMerma(2L, new BigDecimal("0.5"), CausaMerma.DERRAME, null, null, 1L));
        assertEquals("REQUIERE_JUSTIFICACION", e.getCodigo());
        verify(movimientos, never()).insertar(any());
    }

    @Test
    void mermaExcedeToleranciaSoloSiSupera() {
        Merma m = new Merma();
        m.setPorcentaje(new BigDecimal("2.000"));
        assertFalse(m.excedeTolerancia(new BigDecimal("2")));
        m.setPorcentaje(new BigDecimal("2.001"));
        assertTrue(m.excedeTolerancia(new BigDecimal("2")));
    }

    // ---------------------------------------------------------------- RF-09 / RF-10
    private GestionVentas ventasCon(Venta v) {
        VentaDAO dao = mock(VentaDAO.class);
        when(dao.buscarParaActualizar(1L)).thenReturn(Optional.of(v));
        return new GestionVentas(dao, mock(ProductoDAO.class), mock(GestionInventario.class), mock(EvaluadorAlertas.class),
                mock(BitacoraDAO.class), mock(co.manantial.inventario.persistencia.ReporteDAO.class));
    }

    private static Venta venta(EstadoVenta estado) {
        DetalleVenta d = new DetalleVenta(1L, 1L, 2L, "Arroz", "KG", new BigDecimal("0.450"), new BigDecimal("4000"), new BigDecimal("1800.00"));
        return new Venta(1L, 2L, "tendero", null, new BigDecimal("1800.00"), estado, List.of(d), null);
    }

    @Test
    void efectivoInsuficienteNoConfirmaLaVentaRF09() {
        NegocioException e = assertThrows(NegocioException.class,
                () -> ventasCon(venta(EstadoVenta.PENDIENTE)).confirmar(1L, MedioPago.EFECTIVO, new BigDecimal("1000"), null, 2L));
        assertEquals("PAGO_INSUFICIENTE", e.getCodigo());
    }

    @Test
    void transferenciaExigeReferenciaRF09() {
        assertThrows(NegocioException.class,
                () -> ventasCon(venta(EstadoVenta.PENDIENTE)).confirmar(1L, MedioPago.TRANSFERENCIA, null, " ", 2L));
    }

    @Test
    void soloSeCancelanVentasPendientesRF10() {
        NegocioException e = assertThrows(NegocioException.class, () -> ventasCon(venta(EstadoVenta.COMPLETADA)).cancelar(1L, 2L));
        assertEquals("ESTADO_INVALIDO", e.getCodigo());
    }

    @Test
    void totalDeLaVentaEsLaSumaDeSusDetalles() {
        assertEquals(new BigDecimal("1800.00"), venta(EstadoVenta.PENDIENTE).calcularTotal());
    }

    // ---------------------------------------------------------------- RF-12
    @Test
    void facturaDuplicadaDelMismoProveedorSeBloquea() {
        ProveedorDAO proveedores = mock(ProveedorDAO.class);
        when(proveedores.buscar(1L)).thenReturn(Optional.of(new Proveedor(1L, "La Cosecha", "Carlos Perez", null, true)));
        RecepcionDAO recepciones = mock(RecepcionDAO.class);
        when(recepciones.existeDocumento(1L, "FAC-1")).thenReturn(true);
        GestionCompras compras = new GestionCompras(proveedores, mock(ProductoDAO.class), mock(OrdenCompraDAO.class), recepciones,
                mock(GestionInventario.class), mock(BitacoraDAO.class));
        NegocioException e = assertThrows(NegocioException.class, () -> compras.recibir(1L, null, "FAC-1",
                List.of(new GestionCompras.ItemRecepcion(2L, BigDecimal.ONE, BigDecimal.ONE, BigDecimal.TEN, LocalDate.now().plusDays(30), null, null)), 1L));
        assertEquals("DOCUMENTO_DUPLICADO", e.getCodigo());
        verify(recepciones, never()).insertar(any(), anyLong(), anyString(), anyLong());
    }

    // ---------------------------------------------------------------- metodos del diagrama de clases
    @Test
    void costoRealDelHijoEsCostoPadreSobreFactor() {
        Producto hijo = producto(2, 1L, new BigDecimal("25"), BigDecimal.ZERO);
        assertEquals(new BigDecimal("2800.00"), hijo.calcularCostoReal(new BigDecimal("70000")));
        Producto suelto = producto(3, null, null, BigDecimal.ZERO);
        assertEquals(new BigDecimal("2800"), suelto.calcularCostoReal(null));
    }

    @Test
    void diasParaVencerDelLote() {
        LocalDate hoy = LocalDate.of(2026, 12, 7);
        Lote l = new Lote(1L, 1L, "Leche", "L1", hoy.plusDays(6), BigDecimal.ONE, BigDecimal.ONE, BigDecimal.ONE, null, null);
        assertEquals(6, l.diasParaVencer(hoy));
    }

    // ---------------------------------------------------------------- Metodos del diagrama de clases
    @Test
    void usuarioAutenticarComparaConElHashRF01() {
        co.manantial.inventario.modelo.usuarios.Usuario u = new co.manantial.inventario.modelo.usuarios.Usuario(1L, "ana",
                co.manantial.inventario.modelo.usuarios.Usuario.cifrar("Clave2026*"),
                co.manantial.inventario.modelo.usuarios.Rol.TENDERO, true, "Ana", null);
        assertTrue(u.autenticar("Clave2026*"));
        assertFalse(u.autenticar("otra"));
        assertFalse(u.sinHash().autenticar("Clave2026*"));
    }

    @Test
    void abrirEmpaqueDevuelveElFactorYExigeSerHijoRF08() {
        assertEquals(new BigDecimal("25"), producto(2, 1L, new BigDecimal("25"), BigDecimal.ZERO).abrirEmpaque());
        NegocioException e = assertThrows(NegocioException.class, () -> producto(1, null, null, BigDecimal.ONE).abrirEmpaque());
        assertEquals("REGLA_PADRE_HIJO", e.getCodigo());
    }

    @Test
    void recepcionHayDiscrepanciaSiLosPesosNoCoincidenRF12() {
        co.manantial.inventario.modelo.compras.RecepcionMercancia igual = new co.manantial.inventario.modelo.compras.RecepcionMercancia(
                1L, null, 1L, "La Cosecha", "F-1", 1L, "admin", null, new BigDecimal("50.000"), new BigDecimal("50.000"), BigDecimal.TEN, List.of());
        co.manantial.inventario.modelo.compras.RecepcionMercancia distinta = new co.manantial.inventario.modelo.compras.RecepcionMercancia(
                2L, null, 1L, "La Cosecha", "F-2", 1L, "admin", null, new BigDecimal("50.000"), new BigDecimal("48.500"), BigDecimal.TEN, List.of());
        assertFalse(igual.hayDiscrepancia());
        assertTrue(distinta.hayDiscrepancia());
    }

    @Test
    void ordenCompraGenerarSugerenciaLlegaAlMaximoRF11() {
        Producto p = new Producto(1L, "A", "Aceite", 1L, "Cat", null, null, UnidadMedida.UNIDAD, false, false,
                new BigDecimal("8000"), new BigDecimal("10000"), new BigDecimal("2"), new BigDecimal("5"), new BigDecimal("20"),
                null, null, null, true);
        assertEquals(new BigDecimal("18"), co.manantial.inventario.modelo.compras.OrdenCompra.generarSugerencia(p));
    }
}
