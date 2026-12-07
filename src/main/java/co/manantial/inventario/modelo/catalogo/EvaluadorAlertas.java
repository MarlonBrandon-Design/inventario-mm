package co.manantial.inventario.modelo.catalogo;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import co.manantial.inventario.persistencia.AlertaDAO;
import co.manantial.inventario.persistencia.LoteDAO;
import co.manantial.inventario.persistencia.MovimientoDAO;
import co.manantial.inventario.persistencia.ParametroDAO;
import co.manantial.inventario.persistencia.ProductoDAO;

/**
 * Evaluacion continua de alertas (RF-15) y de perdida por merma (RN-01).
 * Se ejecuta despues de cada movimiento y, ademas, cada hora y al iniciar la aplicacion.
 */
@Service
public class EvaluadorAlertas {

    private static final Logger LOG = LoggerFactory.getLogger(EvaluadorAlertas.class);

    private final AlertaDAO alertaDAO;
    private final ProductoDAO productoDAO;
    private final LoteDAO loteDAO;
    private final MovimientoDAO movimientoDAO;
    private final ParametroDAO parametroDAO;

    public EvaluadorAlertas(AlertaDAO alertaDAO, ProductoDAO productoDAO, LoteDAO loteDAO, MovimientoDAO movimientoDAO,
                            ParametroDAO parametroDAO) {
        this.alertaDAO = alertaDAO;
        this.productoDAO = productoDAO;
        this.loteDAO = loteDAO;
        this.movimientoDAO = movimientoDAO;
        this.parametroDAO = parametroDAO;
    }

    /** Alertas de stock minimo y maximo de un producto. */
    public void evaluarProducto(Producto p) {
        if (!p.activo()) {
            alertaDAO.cerrarPendientes(p.id(), TipoAlerta.STOCK_BAJO);
            alertaDAO.cerrarPendientes(p.id(), TipoAlerta.STOCK_EXCESO);
            return;
        }
        if (p.stockActual().compareTo(p.stockMinimo()) < 0) {
            NivelAlerta nivel = p.stockActual().signum() == 0 ? NivelAlerta.ROJO : NivelAlerta.AMARILLO;
            alertaDAO.crearSiNoExiste(p.id(), null, TipoAlerta.STOCK_BAJO, nivel,
                    p.nombre() + ": stock " + fmt(p.stockActual()) + " por debajo del minimo " + fmt(p.stockMinimo()) + ".");
        } else {
            alertaDAO.cerrarPendientes(p.id(), TipoAlerta.STOCK_BAJO);
        }
        if (p.perecedero() && p.stockMaximo().signum() > 0 && p.stockActual().compareTo(p.stockMaximo()) >= 0) {
            alertaDAO.crearSiNoExiste(p.id(), null, TipoAlerta.STOCK_EXCESO, NivelAlerta.AMARILLO,
                    p.nombre() + " (perecedero): stock " + fmt(p.stockActual()) + " iguala o supera el maximo " + fmt(p.stockMaximo()) + ".");
        } else {
            alertaDAO.cerrarPendientes(p.id(), TipoAlerta.STOCK_EXCESO);
        }
    }

    public void evaluarProducto(long productoId) {
        productoDAO.buscarPorId(productoId).ifPresent(this::evaluarProducto);
    }

    /** Lotes proximos a vencer (menos de N dias) y lotes vencidos con existencias. */
    public void evaluarVencimientos() {
        LocalDate hoy = LocalDate.now();
        int dias = parametroDAO.decimal(ParametroDAO.DIAS_VENCIMIENTO, "10").intValue();
        for (Lote l : loteDAO.vencenHasta(hoy.plusDays(dias - 1L))) {
            if (l.caducado(hoy)) {
                alertaDAO.cerrarTipoDeLote(l.id(), TipoAlerta.PROXIMO_VENCER);
                alertaDAO.crearSiNoExiste(l.productoId(), l.id(), TipoAlerta.LOTE_VENCIDO, NivelAlerta.ROJO,
                        l.productoNombre() + ": lote " + l.codigoLote() + " vencio el " + l.fechaVencimiento() + " con "
                                + fmt(l.cantidadDisponible()) + " en existencia. Venta bloqueada; registre la merma.");
            } else {
                long faltan = ChronoUnit.DAYS.between(hoy, l.fechaVencimiento());
                alertaDAO.crearSiNoExiste(l.productoId(), l.id(), TipoAlerta.PROXIMO_VENCER, NivelAlerta.AMARILLO,
                        l.productoNombre() + ": lote " + l.codigoLote() + " vence en " + faltan + " dia(s) (" + l.fechaVencimiento()
                                + "), quedan " + fmt(l.cantidadDisponible()) + ".");
            }
        }
    }

    /**
     * RN-01: alerta critica si la perdida por merma del mes supera el porcentaje parametrizado (15%)
     * del margen proyectado del producto. Margen proyectado = (precio venta - precio compra) x
     * (stock actual + unidades vendidas en el mes + unidades perdidas por merma en el mes).
     */
    public void evaluarPerdidaMerma(Producto p) {
        LocalDate hoy = LocalDate.now();
        BigDecimal margenUnitario = p.precioVenta().subtract(p.precioCompra());
        BigDecimal base = p.stockActual()
                .add(movimientoDAO.cantidadMes(p.id(), TipoMovimiento.SALIDA_VENTA, hoy))
                .add(movimientoDAO.cantidadMes(p.id(), TipoMovimiento.MERMA, hoy));
        BigDecimal margenProyectado = margenUnitario.multiply(base);
        BigDecimal perdida = movimientoDAO.perdidaMermaMes(p.id(), hoy);
        BigDecimal limitePct = parametroDAO.decimal(ParametroDAO.LIMITE_MERMA_MARGEN, "15");
        BigDecimal limite = margenProyectado.multiply(limitePct).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        if (perdida.signum() > 0 && perdida.compareTo(limite) > 0) {
            alertaDAO.crearSiNoExiste(p.id(), null, TipoAlerta.MERMA_CRITICA, NivelAlerta.ROJO,
                    p.nombre() + ": perdida por merma del mes $" + perdida.setScale(0, RoundingMode.HALF_UP) + " supera el "
                            + limitePct.stripTrailingZeros().toPlainString() + "% del margen proyectado ($"
                            + limite.setScale(0, RoundingMode.HALF_UP) + ").");
        }
    }

    @Scheduled(cron = "0 0 * * * *")
    @Transactional
    public void evaluacionPeriodica() {
        productoDAO.buscar(null, false).forEach(this::evaluarProducto);
        evaluarVencimientos();
    }

    @EventListener(ApplicationReadyEvent.class)
    @Transactional
    public void alIniciar() {
        try {
            evaluacionPeriodica();
            LOG.info("[M&M] Evaluacion inicial de alertas completada: {} pendientes", alertaDAO.contarPendientes());
        } catch (Exception e) {
            LOG.warn("[M&M] No se pudo evaluar alertas al iniciar: {}", e.getMessage());
        }
    }

    static String fmt(BigDecimal v) {
        return v.stripTrailingZeros().toPlainString();
    }
}
