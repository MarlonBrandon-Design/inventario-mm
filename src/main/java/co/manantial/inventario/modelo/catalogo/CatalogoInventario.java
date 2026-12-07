package co.manantial.inventario.modelo.catalogo;

import java.io.File;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import co.manantial.inventario.config.NegocioException;
import co.manantial.inventario.persistencia.AlertaDAO;
import co.manantial.inventario.persistencia.BitacoraDAO;
import co.manantial.inventario.persistencia.MovimientoDAO;
import co.manantial.inventario.persistencia.ParametroDAO;
import co.manantial.inventario.persistencia.ReporteDAO;
import co.manantial.inventario.persistencia.RespaldoBD;

/**
 * Componente "Catalogo e Inventario" del diagrama de componentes: implementa la interfaz ICatalogo.
 * Reune las clases del paquete (GestionCatalogo, GestionInventario, EvaluadorAlertas) para que los
 * controladores usen una sola interfaz y nunca llamen a la Persistencia directamente.
 */
@Service
public class CatalogoInventario implements ICatalogo {

    private final GestionCatalogo catalogo;
    private final GestionInventario inventario;
    private final EvaluadorAlertas evaluador;
    private final MovimientoDAO movimientoDAO;
    private final AlertaDAO alertaDAO;
    private final ParametroDAO parametroDAO;
    private final ReporteDAO reporteDAO;
    private final RespaldoBD respaldo;
    private final BitacoraDAO bitacora;

    public CatalogoInventario(GestionCatalogo catalogo, GestionInventario inventario, EvaluadorAlertas evaluador,
                              MovimientoDAO movimientoDAO, AlertaDAO alertaDAO, ParametroDAO parametroDAO,
                              ReporteDAO reporteDAO, RespaldoBD respaldo, BitacoraDAO bitacora) {
        this.catalogo = catalogo;
        this.inventario = inventario;
        this.evaluador = evaluador;
        this.movimientoDAO = movimientoDAO;
        this.alertaDAO = alertaDAO;
        this.parametroDAO = parametroDAO;
        this.reporteDAO = reporteDAO;
        this.respaldo = respaldo;
        this.bitacora = bitacora;
    }

    // ------------------------------------------------------------------ Catalogo

    @Override
    public List<ProductoConEstado> buscarConEstado(String texto, boolean soloActivos) {
        return catalogo.buscarConEstado(texto, soloActivos);
    }

    @Override
    public Producto obtener(long id) {
        return catalogo.obtener(id);
    }

    @Override
    public List<Lote> lotesDe(long productoId) {
        return catalogo.lotesDe(productoId);
    }

    /** CUS-11: el producto y su stock inicial se guardan en una sola transaccion (si falla el lote, no se crea el producto). */
    @Override
    @Transactional
    public Producto crearProducto(Producto p, BigDecimal stockInicial, LocalDate fechaVencimiento, long usuarioId) {
        Producto creado = catalogo.crear(p, usuarioId);
        if (stockInicial != null && stockInicial.signum() > 0) {
            if (fechaVencimiento == null) {
                throw new NegocioException("DATOS_INVALIDOS", "La fecha de vencimiento del stock inicial es obligatoria (RF-06).");
            }
            inventario.ingresarLote(creado.id(), null, fechaVencimiento, stockInicial, creado.precioCompra(), null,
                    TipoMovimiento.ENTRADA, "STOCK-INICIAL", "Stock inicial al crear el producto", usuarioId);
            return catalogo.obtener(creado.id());
        }
        return creado;
    }

    @Override
    public Producto actualizar(long id, Producto p, long usuarioId) {
        return catalogo.actualizar(id, p, usuarioId);
    }

    @Override
    public void cambiarActivo(long id, boolean activo, long usuarioId) {
        catalogo.cambiarActivo(id, activo, usuarioId);
    }

    @Override
    public List<Categoria> categorias() {
        return catalogo.categorias();
    }

    @Override
    public Categoria guardarCategoria(Long idCategoria, String nombre, String descripcion, boolean activa, long usuarioId) {
        return catalogo.guardarCategoria(idCategoria, nombre, descripcion, activa, usuarioId);
    }

    // ------------------------------------------------------------------ Inventario

    @Override
    public Map<String, Object> abrirEmpaque(long hijoId, long usuarioId) {
        return inventario.abrirEmpaque(hijoId, usuarioId);
    }

    @Override
    public Merma registrarMerma(long productoId, BigDecimal cantidad, CausaMerma causa, String justificacion,
                                String referencia, long usuarioId) {
        return inventario.registrarMerma(productoId, cantidad, causa, justificacion, referencia, usuarioId);
    }

    @Override
    public Producto ajustar(long productoId, boolean positivo, BigDecimal cantidad, String motivo, LocalDate vencimiento,
                            BigDecimal costoUnitario, long usuarioId) {
        return inventario.ajustar(productoId, positivo, cantidad, motivo, vencimiento, costoUnitario, usuarioId);
    }

    @Override
    public List<MovimientoInventario> movimientos(LocalDate desde, LocalDate hasta, Long productoId, TipoMovimiento tipo) {
        LocalDate h = hasta == null ? LocalDate.now() : hasta;
        return movimientoDAO.listar(desde == null ? h.minusDays(7) : desde, h, productoId, tipo);
    }

    // ------------------------------------------------------------------ Alertas y parametros

    @Override
    public List<Alerta> alertas(boolean soloPendientes) {
        return alertaDAO.listar(soloPendientes);
    }

    @Override
    public void marcarAlertaLeida(long idAlerta, long usuarioId) {
        alertaDAO.marcarLeida(idAlerta);
        bitacora.registrar(usuarioId, "LEER", "ALERTA", idAlerta, "Alerta marcada como leida");
    }

    @Override
    public int evaluarAlertas() {
        evaluador.evaluacionPeriodica();
        return alertaDAO.contarPendientes();
    }

    @Override
    public List<Map<String, Object>> parametros() {
        return parametroDAO.listar();
    }

    @Override
    @Transactional
    public List<Map<String, Object>> guardarParametro(String clave, String valor, long usuarioId) {
        BigDecimal v;
        try {
            v = new BigDecimal(valor);
        } catch (Exception e) {
            throw new NegocioException("DATOS_INVALIDOS", "El valor debe ser numerico.");
        }
        switch (clave) {
            case ParametroDAO.TOLERANCIA_MERMA -> {
                if (v.compareTo(BigDecimal.ONE) < 0 || v.compareTo(BigDecimal.valueOf(3)) > 0) {
                    throw new NegocioException("DATOS_INVALIDOS", "La tolerancia de merma debe estar entre 1% y 3% (RF-14).");
                }
            }
            case ParametroDAO.DIAS_VENCIMIENTO, ParametroDAO.LIMITE_MERMA_MARGEN -> {
                if (v.signum() <= 0) {
                    throw new NegocioException("DATOS_INVALIDOS", "El valor debe ser mayor a cero.");
                }
            }
            default -> throw new NegocioException("NO_ENCONTRADO", "Parametro desconocido.");
        }
        parametroDAO.guardar(clave, v.toPlainString());
        bitacora.registrar(usuarioId, "PARAMETRO", "PARAMETRO", null, clave + " = " + v.toPlainString());
        return parametroDAO.listar();
    }

    // ------------------------------------------------------------------ Reportes y respaldo

    @Override
    public List<Map<String, Object>> estadoInventario() {
        return reporteDAO.estadoInventario();
    }

    @Override
    public List<Map<String, Object>> movimientosResumen(LocalDate desde, LocalDate hasta) {
        return reporteDAO.movimientosResumen(desde, hasta);
    }

    @Override
    public List<Map<String, Object>> perdidasPorMerma(LocalDate desde, LocalDate hasta) {
        return reporteDAO.perdidasPorMerma(desde, hasta);
    }

    @Override
    public File respaldarBaseDatos() {
        File f = respaldo.ejecutar();
        if (f == null) {
            throw new NegocioException("RESPALDO_FALLIDO", "No se pudo crear el respaldo. Verifique que mysqldump este instalado en el servidor.");
        }
        return f;
    }
}
