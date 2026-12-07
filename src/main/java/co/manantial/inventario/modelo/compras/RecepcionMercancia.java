package co.manantial.inventario.modelo.compras;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Clase RecepcionMercancia del diagrama de clases: idRecepcion, fecha, pesoFacturado, pesoRecibido y
 * hayDiscrepancia() (RF-12). Crea los Lotes y emite 0..1 NotaRechazoParcial.
 */
public record RecepcionMercancia(@JsonProperty("id") Long idRecepcion, Long ordenCompraId, Long proveedorId, String proveedorNombre,
                                 String numeroDocumento, Long usuarioId, String usuarioNombre, LocalDateTime fecha,
                                 BigDecimal pesoFacturado, BigDecimal pesoRecibido,
                                 BigDecimal total, List<NotaRechazoParcial> notas) {

    /** RF-12: hay discrepancia si lo recibido no coincide con lo facturado. */
    @JsonProperty("conNovedad")
    public boolean hayDiscrepancia() {
        if (pesoFacturado != null && pesoRecibido != null && pesoFacturado.compareTo(pesoRecibido) != 0) {
            return true;
        }
        return notas != null && !notas.isEmpty();
    }

    public RecepcionMercancia conNotas(List<NotaRechazoParcial> n) {
        return new RecepcionMercancia(idRecepcion, ordenCompraId, proveedorId, proveedorNombre, numeroDocumento, usuarioId,
                usuarioNombre, fecha, pesoFacturado, pesoRecibido, total, n);
    }
}
