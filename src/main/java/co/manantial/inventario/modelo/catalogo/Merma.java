package co.manantial.inventario.modelo.catalogo;

import java.math.BigDecimal;

/** Merma: movimiento de salida por perdida fisica. Hereda de MovimientoInventario (RF-14). */
public class Merma extends MovimientoInventario {

    private CausaMerma causa;
    private BigDecimal porcentaje;
    private BigDecimal costoPerdida;
    private boolean superaTolerancia;
    private String justificacion;

    public Merma() {
        setTipo(TipoMovimiento.MERMA);
    }

    public CausaMerma getCausa() { return causa; }
    public void setCausa(CausaMerma causa) { this.causa = causa; }
    public BigDecimal getPorcentaje() { return porcentaje; }
    public void setPorcentaje(BigDecimal porcentaje) { this.porcentaje = porcentaje; }
    public BigDecimal getCostoPerdida() { return costoPerdida; }
    public void setCostoPerdida(BigDecimal costoPerdida) { this.costoPerdida = costoPerdida; }
    public boolean isSuperaTolerancia() { return superaTolerancia; }
    public void setSuperaTolerancia(boolean superaTolerancia) { this.superaTolerancia = superaTolerancia; }
    public String getJustificacion() { return justificacion; }
    public void setJustificacion(String justificacion) { this.justificacion = justificacion; }
}
