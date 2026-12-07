package co.manantial.inventario.modelo.catalogo;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import co.manantial.inventario.config.NegocioException;
import co.manantial.inventario.persistencia.AlertaDAO;
import co.manantial.inventario.persistencia.BitacoraDAO;
import co.manantial.inventario.persistencia.LoteDAO;
import co.manantial.inventario.persistencia.MovimientoDAO;
import co.manantial.inventario.persistencia.ParametroDAO;
import co.manantial.inventario.persistencia.ProductoDAO;

/**
 * Interfaz IGestionInventario: existencias por lote, movimientos (RF-13), apertura Padre-Hijo (RF-08),
 * mermas (RF-14), ajustes manuales y bloqueo de caducados (RF-16).
 */
@Service
public class GestionInventario {

    public static final int DECIMALES = 3;   // RD-03

    private final ProductoDAO productoDAO;
    private final LoteDAO loteDAO;
    private final MovimientoDAO movimientoDAO;
    private final AlertaDAO alertaDAO;
    private final ParametroDAO parametroDAO;
    private final BitacoraDAO bitacora;
    private final EvaluadorAlertas evaluador;

    public GestionInventario(ProductoDAO productoDAO, LoteDAO loteDAO, MovimientoDAO movimientoDAO, AlertaDAO alertaDAO,
                             ParametroDAO parametroDAO, BitacoraDAO bitacora, EvaluadorAlertas evaluador) {
        this.productoDAO = productoDAO;
        this.loteDAO = loteDAO;
        this.movimientoDAO = movimientoDAO;
        this.alertaDAO = alertaDAO;
        this.parametroDAO = parametroDAO;
        this.bitacora = bitacora;
        this.evaluador = evaluador;
    }

    // ------------------------------------------------------------------ consultas

    /** Existencias vendibles: solo lotes no caducados (RF-16). */
    public BigDecimal disponibleParaVenta(long productoId) {
        return loteDAO.disponibleVigente(productoId, LocalDate.now());
    }

    public BigDecimal disponibleCaducado(long productoId) {
        return loteDAO.disponibleCaducado(productoId, LocalDate.now());
    }

    public Producto productoBloqueado(long id) {
        return productoDAO.buscarParaActualizar(id).orElseThrow(() -> new NegocioException("NO_ENCONTRADO", "El producto no existe."));
    }

    /** Valida que una cantidad sea positiva, con maximo 3 decimales, y entera si el producto no es a granel. */
    public static BigDecimal validarCantidad(Producto p, BigDecimal cantidad) {
        if (cantidad == null || cantidad.signum() <= 0) {
            throw new NegocioException("DATOS_INVALIDOS", "La cantidad debe ser mayor a cero.");
        }
        if (cantidad.stripTrailingZeros().scale() > DECIMALES) {
            throw new NegocioException("DATOS_INVALIDOS", "El peso o cantidad admite maximo 3 decimales (0.001).");
        }
        if (!p.esFraccionado() && p.unidadMedida() == UnidadMedida.UNIDAD && cantidad.stripTrailingZeros().scale() > 0) {
            throw new NegocioException("DATOS_INVALIDOS", p.nombre() + " se vende por unidad: digite una cantidad entera.");
        }
        return cantidad.setScale(DECIMALES, RoundingMode.HALF_UP);
    }

    // ------------------------------------------------------------------ entradas

    /** Ingresa existencias en un nuevo lote con fecha de vencimiento obligatoria (RF-06). */
    @Transactional
    public Lote ingresarLote(long productoId, String codigoLote, LocalDate vencimiento, BigDecimal cantidad, BigDecimal costoUnitario,
                             Long recepcionId, TipoMovimiento tipo, String referencia, String motivo, long usuarioId) {
        Producto p = productoBloqueado(productoId);
        BigDecimal cant = validarCantidad(p, cantidad);
        if (vencimiento == null) {
            throw new NegocioException("DATOS_INVALIDOS", "La fecha de vencimiento es obligatoria para " + p.nombre() + ".");
        }
        if (!vencimiento.isAfter(LocalDate.now())) {
            throw new NegocioException("DATOS_INVALIDOS", "No se puede ingresar " + p.nombre() + " con fecha de vencimiento vencida.");
        }
        if (costoUnitario == null || costoUnitario.signum() < 0) {
            throw new NegocioException("DATOS_INVALIDOS", "El costo unitario no puede ser negativo.");
        }
        String codigo = (codigoLote == null || codigoLote.isBlank()) ? "L" + System.currentTimeMillis() % 100000000 : codigoLote.trim();
        long loteId = loteDAO.insertar(productoId, codigo, vencimiento, cant, costoUnitario, recepcionId);
        BigDecimal stock = productoDAO.sumarStock(productoId, cant);
        MovimientoInventario m = new MovimientoInventario(productoId, loteId, tipo, cant, costoUnitario, referencia, motivo, usuarioId);
        m.setStockResultante(stock);
        movimientoDAO.insertar(m);
        evaluador.evaluarProducto(productoId);
        evaluador.evaluarVencimientos();
        return loteDAO.deProducto(productoId).stream().filter(l -> l.id() == loteId).findFirst().orElseThrow();
    }

    // ------------------------------------------------------------------ salidas

    /**
     * Descuenta existencias consumiendo primero los lotes que vencen antes (FEFO).
     * Si soloVigentes es true no toca lotes caducados (ventas, RF-16).
     * Devuelve el costo total de lo descontado.
     */
    @Transactional
    public BigDecimal descontar(Producto p, BigDecimal cantidad, boolean soloVigentes, TipoMovimiento tipo, String referencia,
                                String motivo, long usuarioId, List<MovimientoInventario> creados) {
        LocalDate hoy = LocalDate.now();
        BigDecimal restante = cantidad;
        BigDecimal costo = BigDecimal.ZERO;
        List<Lote> lotes = loteDAO.conExistencias(p.id());
        BigDecimal disponible = lotes.stream().filter(l -> !soloVigentes || !l.caducado(hoy))
                .map(Lote::cantidadDisponible).reduce(BigDecimal.ZERO, BigDecimal::add);
        if (disponible.compareTo(cantidad) < 0) {
            throw new NegocioException("STOCK_INSUFICIENTE", "Existencias insuficientes de " + p.nombre() + ": disponible "
                    + EvaluadorAlertas.fmt(disponible) + ", solicitado " + EvaluadorAlertas.fmt(cantidad) + ".");
        }
        for (Lote l : lotes) {
            if (restante.signum() == 0) {
                break;
            }
            if (soloVigentes && l.caducado(hoy)) {
                continue;
            }
            BigDecimal tomar = l.cantidadDisponible().min(restante);
            loteDAO.descontar(l.id(), tomar);
            if (l.cantidadDisponible().compareTo(tomar) == 0) {
                alertaDAO.cerrarDeLote(l.id());
            }
            BigDecimal stock = productoDAO.sumarStock(p.id(), tomar.negate());
            MovimientoInventario m = new MovimientoInventario(p.id(), l.id(), tipo, tomar, l.costoUnitario(), referencia, motivo, usuarioId);
            m.setStockResultante(stock);
            if (creados != null) {
                creados.add(m);
            } else {
                movimientoDAO.insertar(m);
            }
            costo = costo.add(tomar.multiply(l.costoUnitario()));
            restante = restante.subtract(tomar);
        }
        return costo.setScale(2, RoundingMode.HALF_UP);
    }

    // ------------------------------------------------------------------ RF-08 apertura Padre-Hijo

    /**
     * Abre una unidad del Producto Padre y la convierte en existencias del Producto Hijo
     * segun el factor de conversion. El lote del hijo hereda la fecha de vencimiento del padre.
     */
    @Transactional
    public Map<String, Object> abrirEmpaque(long hijoId, long usuarioId) {
        Producto hijo = productoBloqueado(hijoId);
        if (hijo.productoPadreId() == null || hijo.factorConversion() == null) {
            throw new NegocioException("REGLA_PADRE_HIJO", hijo.nombre() + " no tiene un empaque padre configurado.");
        }
        Producto padre = productoBloqueado(hijo.productoPadreId());
        LocalDate hoy = LocalDate.now();
        Lote lotePadre = loteDAO.conExistencias(padre.id()).stream()
                .filter(l -> !l.caducado(hoy) && l.cantidadDisponible().compareTo(BigDecimal.ONE) >= 0)
                .findFirst()
                .orElseThrow(() -> new NegocioException("STOCK_INSUFICIENTE", "No hay empaques vigentes de " + padre.nombre() + " para abrir."));
        String ref = "APERTURA-" + padre.codigo();
        loteDAO.descontar(lotePadre.id(), BigDecimal.ONE);
        if (lotePadre.cantidadDisponible().compareTo(BigDecimal.ONE) == 0) {
            alertaDAO.cerrarDeLote(lotePadre.id());
        }
        BigDecimal stockPadre = productoDAO.sumarStock(padre.id(), BigDecimal.ONE.negate());
        MovimientoInventario salida = new MovimientoInventario(padre.id(), lotePadre.id(), TipoMovimiento.APERTURA_PADRE,
                BigDecimal.ONE, lotePadre.costoUnitario(), ref, "Apertura para fraccionar en " + hijo.nombre(), usuarioId);
        salida.setStockResultante(stockPadre);
        movimientoDAO.insertar(salida);

        BigDecimal costoHijo = hijo.calcularCostoReal(lotePadre.costoUnitario());
        Lote nuevo = ingresarLote(hijo.id(), lotePadre.codigoLote() + "-F", lotePadre.fechaVencimiento(), hijo.factorConversion(),
                costoHijo, null, TipoMovimiento.APERTURA_HIJO, ref, "Fraccionamiento de 1 " + padre.nombre(), usuarioId);
        evaluador.evaluarProducto(padre.id());
        bitacora.registrar(usuarioId, "APERTURA_EMPAQUE", "PRODUCTO", hijo.id(), "Se abrio 1 " + padre.nombre() + " -> "
                + EvaluadorAlertas.fmt(hijo.factorConversion()) + " de " + hijo.nombre());
        return Map.of("padre", padre.nombre(), "hijo", hijo.nombre(), "cantidadGenerada", hijo.factorConversion(),
                "loteGenerado", nuevo.codigoLote(), "stockHijo", productoDAO.buscarPorId(hijo.id()).orElseThrow().stockActual(),
                "stockPadre", stockPadre);
    }

    // ------------------------------------------------------------------ RF-14 merma

    @Transactional
    public Merma registrarMerma(long productoId, BigDecimal cantidad, CausaMerma causa, String justificacion, String referencia,
                                long usuarioId) {
        Producto p = productoBloqueado(productoId);
        BigDecimal cant = validarCantidad(p, cantidad);
        if (causa == null) {
            throw new NegocioException("DATOS_INVALIDOS", "Seleccione la causa de la merma.");
        }
        if (p.stockActual().compareTo(cant) < 0) {
            throw new NegocioException("STOCK_INSUFICIENTE", "La merma no puede superar el stock actual ("
                    + EvaluadorAlertas.fmt(p.stockActual()) + ").");
        }
        BigDecimal tolerancia = parametroDAO.decimal(ParametroDAO.TOLERANCIA_MERMA, "2");
        BigDecimal porcentaje = cant.multiply(BigDecimal.valueOf(100)).divide(p.stockActual(), 3, RoundingMode.HALF_UP);
        Merma propuesta = new Merma();
        propuesta.setPorcentaje(porcentaje);
        boolean supera = propuesta.excedeTolerancia(tolerancia);
        String just = justificacion == null ? null : justificacion.trim();
        if (supera && (just == null || just.length() < 5)) {
            throw new NegocioException("REQUIERE_JUSTIFICACION", "La merma es " + porcentaje.stripTrailingZeros().toPlainString()
                    + "% del stock y supera la tolerancia de " + tolerancia.stripTrailingZeros().toPlainString()
                    + "%. Escriba el motivo de justificacion.", Map.of("porcentaje", porcentaje, "tolerancia", tolerancia));
        }
        List<MovimientoInventario> movs = new ArrayList<>();
        BigDecimal costo = descontar(p, cant, false, TipoMovimiento.MERMA, referencia, causa.name(), usuarioId, movs);
        // Cada lote afectado queda como un registro de Merma (subclase de MovimientoInventario)
        Merma ultima = null;
        for (MovimientoInventario m : movs) {
            Merma merma = new Merma();
            merma.setProductoId(m.getProductoId());
            merma.setLoteId(m.getLoteId());
            merma.setCantidad(m.getCantidad());
            merma.setStockResultante(m.getStockResultante());
            merma.setCostoUnitario(m.getCostoUnitario());
            merma.setReferencia(referencia);
            merma.setMotivo(causa.name());
            merma.setUsuarioId(usuarioId);
            merma.setCausa(causa);
            merma.setPorcentaje(porcentaje);
            merma.setCostoPerdida(m.getCantidad().multiply(m.getCostoUnitario()).setScale(2, RoundingMode.HALF_UP));
            merma.setSuperaTolerancia(supera);
            merma.setJustificacion(just);
            movimientoDAO.insertar(merma);
            ultima = merma;
        }
        if (supera) {
            alertaDAO.crear(p.id(), null, TipoAlerta.MERMA_TOLERANCIA, NivelAlerta.ROJO, p.nombre() + ": merma de "
                    + EvaluadorAlertas.fmt(cant) + " (" + porcentaje.stripTrailingZeros().toPlainString() + "%) supera la tolerancia de "
                    + tolerancia.stripTrailingZeros().toPlainString() + "%. Causa " + causa + ". Justificacion: " + just);
        }
        bitacora.registrar(usuarioId, "MERMA", "PRODUCTO", p.id(), p.nombre() + ": baja de " + EvaluadorAlertas.fmt(cant)
                + " por " + causa + ", costo $" + costo + (supera ? " (supera tolerancia)" : ""));
        Producto actualizado = productoDAO.buscarPorId(p.id()).orElseThrow();
        evaluador.evaluarProducto(actualizado);
        evaluador.evaluarPerdidaMerma(actualizado);
        evaluador.evaluarVencimientos();
        if (ultima != null) {
            ultima.setCantidad(cant);
            ultima.setCostoPerdida(costo);
            ultima.setProductoNombre(p.nombre());
        }
        return ultima;
    }

    // ------------------------------------------------------------------ ajuste manual

    /** Ajuste por conteo fisico, autoconsumo u otra causa. Queda en la bitacora (AS-07). */
    @Transactional
    public Producto ajustar(long productoId, boolean positivo, BigDecimal cantidad, String motivo, LocalDate vencimiento,
                            BigDecimal costoUnitario, long usuarioId) {
        if (motivo == null || motivo.isBlank()) {
            throw new NegocioException("DATOS_INVALIDOS", "El motivo del ajuste es obligatorio.");
        }
        Producto p = productoBloqueado(productoId);
        BigDecimal cant = validarCantidad(p, cantidad);
        if (positivo) {
            ingresarLote(productoId, "AJ" + System.currentTimeMillis() % 1000000, vencimiento, cant,
                    costoUnitario == null ? p.precioCompra() : costoUnitario, null, TipoMovimiento.AJUSTE_POSITIVO, "AJUSTE", motivo, usuarioId);
        } else {
            descontar(p, cant, false, TipoMovimiento.AJUSTE_NEGATIVO, "AJUSTE", motivo, usuarioId, null);
        }
        bitacora.registrar(usuarioId, "AJUSTE_MANUAL", "PRODUCTO", p.id(), p.nombre() + ": " + (positivo ? "+" : "-")
                + EvaluadorAlertas.fmt(cant) + ". Motivo: " + motivo);
        evaluador.evaluarProducto(p.id());
        return productoDAO.buscarPorId(p.id()).orElseThrow();
    }
}
