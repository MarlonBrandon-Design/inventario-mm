package co.manantial.inventario.controlador;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import co.manantial.inventario.config.NegocioException;
import co.manantial.inventario.config.Sesion;
import co.manantial.inventario.modelo.usuarios.Usuario;
import co.manantial.inventario.modelo.ventas.ICobrar;
import co.manantial.inventario.modelo.ventas.Venta;

/** Componente "Controlador venta" (ofrece IProcesarVenta, usa ICobrar): carrito, confirmacion y cancelacion de ventas (RF-05, RF-07, RF-10). El cobro esta en ControlPago. */
@RestController
@RequestMapping("/api/ventas")
public class ControlVenta {

    public record SolicitudVenta(List<ICobrar.ItemVenta> items) { }

    private final ICobrar ventas;
    private final Sesion sesion;

    public ControlVenta(ICobrar ventas, Sesion sesion) {
        this.ventas = ventas;
        this.sesion = sesion;
    }

    @PostMapping("/validar-linea")
    public Map<String, Object> validar(@RequestBody ICobrar.ItemVenta item) {
        return ventas.validarLinea(item.productoId() == null ? -1 : item.productoId(), item.cantidad());
    }

    @PostMapping
    public Venta crear(@RequestBody SolicitudVenta s) {
        return ventas.crearVenta(s.items(), sesion.idUsuario());
    }

    @PostMapping("/{id}/cancelar")
    public Venta cancelar(@PathVariable long id) {
        return ventas.cancelar(id, sesion.idUsuario());
    }

    /** Comprobante de la venta. El Tendero solo ve sus propias ventas. */
    @GetMapping("/{id}")
    public Venta obtener(@PathVariable long id) {
        Venta v = ventas.obtener(id);
        Usuario u = sesion.usuarioActual();
        if (!u.esAdministrador() && !v.usuarioId().equals(u.idUsuario())) {
            throw new NegocioException("ACCESO_DENEGADO", "Solo puede consultar sus propias ventas.");
        }
        return v;
    }

    /** El Administrador ve todas; el Tendero, solo las suyas del dia. */
    @GetMapping
    public List<Venta> listar(@RequestParam(required = false) LocalDate desde, @RequestParam(required = false) LocalDate hasta) {
        Usuario u = sesion.usuarioActual();
        if (!u.esAdministrador()) {
            return ventas.listar(LocalDate.now(), LocalDate.now(), u.idUsuario());
        }
        LocalDate h = hasta == null ? LocalDate.now() : hasta;
        return ventas.listar(desde == null ? h : desde, h, null);
    }
}
