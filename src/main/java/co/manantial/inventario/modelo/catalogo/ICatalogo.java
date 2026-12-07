package co.manantial.inventario.modelo.catalogo;

import java.io.File;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * Interfaz ICatalogo del diagrama de componentes: la ofrece el componente "Catalogo e Inventario" y la usan
 * "Controlador inventario", "Controlador venta", "Controlador compras" y "Controlador AlertasReportes".
 * La implementa CatalogoInventario, que reune GestionCatalogo, GestionInventario y EvaluadorAlertas.
 */
public interface ICatalogo {

    // --- Catalogo (RF-03, RF-04, IU-03, CUS-08, CUS-11)
    List<ProductoConEstado> buscarConEstado(String texto, boolean soloActivos);

    Producto obtener(long id);

    List<Lote> lotesDe(long productoId);

    /** CUS-11: crea el producto y, si hay stock inicial, su primer lote, en una sola operacion atomica. */
    Producto crearProducto(Producto p, BigDecimal stockInicial, LocalDate fechaVencimiento, long usuarioId);

    Producto actualizar(long id, Producto p, long usuarioId);

    void cambiarActivo(long id, boolean activo, long usuarioId);

    List<Categoria> categorias();

    Categoria guardarCategoria(Long idCategoria, String nombre, String descripcion, boolean activa, long usuarioId);

    // --- Inventario (RF-08, RF-13, RF-14, CUS-02, CUS-09)
    Map<String, Object> abrirEmpaque(long hijoId, long usuarioId);

    Merma registrarMerma(long productoId, BigDecimal cantidad, CausaMerma causa, String justificacion, String referencia,
                         long usuarioId);

    Producto ajustar(long productoId, boolean positivo, BigDecimal cantidad, String motivo, LocalDate vencimiento,
                     BigDecimal costoUnitario, long usuarioId);

    List<MovimientoInventario> movimientos(LocalDate desde, LocalDate hasta, Long productoId, TipoMovimiento tipo);

    // --- Alertas y parametros (RF-14, RF-15, RN-01)
    List<Alerta> alertas(boolean soloPendientes);

    void marcarAlertaLeida(long idAlerta, long usuarioId);

    int evaluarAlertas();

    List<Map<String, Object>> parametros();

    List<Map<String, Object>> guardarParametro(String clave, String valor, long usuarioId);

    // --- Reportes y respaldo (RF-17, AS-04)
    List<Map<String, Object>> estadoInventario();

    List<Map<String, Object>> movimientosResumen(LocalDate desde, LocalDate hasta);

    List<Map<String, Object>> perdidasPorMerma(LocalDate desde, LocalDate hasta);

    File respaldarBaseDatos();
}
