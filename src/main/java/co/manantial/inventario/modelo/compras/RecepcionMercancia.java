package co.manantial.inventario.modelo.compras;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record RecepcionMercancia(Long id, Long ordenCompraId, Long proveedorId, String proveedorNombre,
                                 String numeroDocumento, Long usuarioId, String usuarioNombre, LocalDateTime fecha,
                                 BigDecimal total, boolean conNovedad, List<NotaRechazoParcial> notas) {

    public RecepcionMercancia conNotas(List<NotaRechazoParcial> n) {
        return new RecepcionMercancia(id, ordenCompraId, proveedorId, proveedorNombre, numeroDocumento, usuarioId,
                usuarioNombre, fecha, total, conNovedad, n);
    }
}
