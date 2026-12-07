package co.manantial.inventario.controlador;

import java.math.BigDecimal;

import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import co.manantial.inventario.config.Sesion;
import co.manantial.inventario.modelo.ventas.GestionVentas;
import co.manantial.inventario.modelo.ventas.MedioPago;
import co.manantial.inventario.modelo.ventas.Venta;

/** IProcesarVenta: registro del pago en efectivo o transferencia (RF-09, IS-02). */
@RestController
@RequestMapping("/api/ventas")
public class ControlPago {

    public record SolicitudPago(MedioPago medio, BigDecimal valorRecibido, String referencia) { }

    private final GestionVentas ventas;
    private final Sesion sesion;

    public ControlPago(GestionVentas ventas, Sesion sesion) {
        this.ventas = ventas;
        this.sesion = sesion;
    }

    @PostMapping("/{id}/pago")
    public Venta pagar(@PathVariable long id, @RequestBody SolicitudPago p) {
        return ventas.confirmar(id, p.medio(), p.valorRecibido(), p.referencia(), sesion.idUsuario());
    }
}
