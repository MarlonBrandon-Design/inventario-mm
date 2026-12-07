package co.manantial.inventario.modelo.catalogo;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Transaccion que altera la cantidad de un producto (RF-13). */
public class MovimientoInventario {

    private Long idMovimiento;
    private Long productoId;
    private String productoNombre;
    private Long loteId;
    private TipoMovimiento tipo;
    private BigDecimal cantidad;
    private BigDecimal stockResultante;
    private BigDecimal costoUnitario;
    private String referencia;
    private String motivo;
    private Long usuarioId;
    private String usuarioNombre;
    private LocalDateTime fecha;

    public MovimientoInventario() { }

    public MovimientoInventario(Long productoId, Long loteId, TipoMovimiento tipo, BigDecimal cantidad,
                                BigDecimal costoUnitario, String referencia, String motivo, Long usuarioId) {
        this.productoId = productoId;
        this.loteId = loteId;
        this.tipo = tipo;
        this.cantidad = cantidad;
        this.costoUnitario = costoUnitario;
        this.referencia = referencia;
        this.motivo = motivo;
        this.usuarioId = usuarioId;
    }

    @com.fasterxml.jackson.annotation.JsonProperty("id")
    public Long getIdMovimiento() { return idMovimiento; }
    public void setIdMovimiento(Long idMovimiento) { this.idMovimiento = idMovimiento; }
    public Long getProductoId() { return productoId; }
    public void setProductoId(Long productoId) { this.productoId = productoId; }
    public String getProductoNombre() { return productoNombre; }
    public void setProductoNombre(String productoNombre) { this.productoNombre = productoNombre; }
    public Long getLoteId() { return loteId; }
    public void setLoteId(Long loteId) { this.loteId = loteId; }
    public TipoMovimiento getTipo() { return tipo; }
    public void setTipo(TipoMovimiento tipo) { this.tipo = tipo; }
    public BigDecimal getCantidad() { return cantidad; }
    public void setCantidad(BigDecimal cantidad) { this.cantidad = cantidad; }
    public BigDecimal getStockResultante() { return stockResultante; }
    public void setStockResultante(BigDecimal stockResultante) { this.stockResultante = stockResultante; }
    public BigDecimal getCostoUnitario() { return costoUnitario; }
    public void setCostoUnitario(BigDecimal costoUnitario) { this.costoUnitario = costoUnitario; }
    public String getReferencia() { return referencia; }
    public void setReferencia(String referencia) { this.referencia = referencia; }
    public String getMotivo() { return motivo; }
    public void setMotivo(String motivo) { this.motivo = motivo; }
    public Long getUsuarioId() { return usuarioId; }
    public void setUsuarioId(Long usuarioId) { this.usuarioId = usuarioId; }
    public String getUsuarioNombre() { return usuarioNombre; }
    public void setUsuarioNombre(String usuarioNombre) { this.usuarioNombre = usuarioNombre; }
    public LocalDateTime getFecha() { return fecha; }
    public void setFecha(LocalDateTime fecha) { this.fecha = fecha; }
}
