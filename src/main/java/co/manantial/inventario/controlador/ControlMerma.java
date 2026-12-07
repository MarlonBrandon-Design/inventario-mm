package co.manantial.inventario.controlador;

import java.math.BigDecimal;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import co.manantial.inventario.config.Sesion;
import co.manantial.inventario.modelo.catalogo.CausaMerma;
import co.manantial.inventario.modelo.catalogo.GestionInventario;
import co.manantial.inventario.modelo.catalogo.Merma;

/** CU Registro de Merma (RF-14): Tendero y Administrador. */
@RestController
@RequestMapping("/api/inventario")
public class ControlMerma {

    public record SolicitudMerma(Long productoId, BigDecimal cantidad, CausaMerma causa, String justificacion, String referencia) { }

    private final GestionInventario inventario;
    private final Sesion sesion;

    public ControlMerma(GestionInventario inventario, Sesion sesion) {
        this.inventario = inventario;
        this.sesion = sesion;
    }

    @PostMapping("/mermas")
    public Merma registrar(@RequestBody SolicitudMerma s) {
        return inventario.registrarMerma(s.productoId() == null ? -1 : s.productoId(), s.cantidad(), s.causa(), s.justificacion(),
                s.referencia(), sesion.idUsuario());
    }
}
