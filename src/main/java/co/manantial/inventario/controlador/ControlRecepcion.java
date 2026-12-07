package co.manantial.inventario.controlador;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import co.manantial.inventario.config.Sesion;
import co.manantial.inventario.modelo.compras.IStock;
import co.manantial.inventario.modelo.compras.RecepcionMercancia;

/** Componente "Controlador compras" (ofrece IAbastecimiento, usa IStock): CU Registrar entrada y RF-12 (Nota de Rechazo Parcial). Tendero y Administrador. */
@RestController
@RequestMapping("/api/compras/recepciones")
public class ControlRecepcion {

    public record SolicitudRecepcion(Long proveedorId, Long ordenCompraId, String numeroDocumento,
                                     List<IStock.ItemRecepcion> items) { }

    private final IStock compras;
    private final Sesion sesion;

    public ControlRecepcion(IStock compras, Sesion sesion) {
        this.compras = compras;
        this.sesion = sesion;
    }

    @PostMapping
    public RecepcionMercancia recibir(@RequestBody SolicitudRecepcion s) {
        return compras.recibir(s.proveedorId(), s.ordenCompraId(), s.numeroDocumento(), s.items(), sesion.idUsuario());
    }

    @GetMapping
    public List<RecepcionMercancia> listar() {
        return compras.recepciones();
    }

    @GetMapping("/{id}")
    public RecepcionMercancia obtener(@PathVariable long id) {
        return compras.obtenerRecepcion(id);
    }
}
