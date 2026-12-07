package co.manantial.inventario.controlador;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import co.manantial.inventario.config.RequiereRol;
import co.manantial.inventario.config.Sesion;
import co.manantial.inventario.modelo.compras.EstadoOrden;
import co.manantial.inventario.modelo.compras.GestionCompras;
import co.manantial.inventario.modelo.compras.OrdenCompra;
import co.manantial.inventario.modelo.compras.Proveedor;
import co.manantial.inventario.modelo.compras.RecepcionMercancia;
import co.manantial.inventario.modelo.usuarios.Rol;

/** IAbastecimiento: proveedores y ordenes (ControlCompra) y recepcion de mercancia (ControlRecepcion). */
@RestController
@RequestMapping("/api/compras")
public class ControlCompra {

    public record SolicitudOrden(Long proveedorId, List<GestionCompras.ItemOrden> items, String observaciones) { }
    public record SolicitudRecepcion(Long proveedorId, Long ordenCompraId, String numeroDocumento,
                                     List<GestionCompras.ItemRecepcion> items) { }

    private final GestionCompras compras;
    private final Sesion sesion;

    public ControlCompra(GestionCompras compras, Sesion sesion) {
        this.compras = compras;
        this.sesion = sesion;
    }

    @GetMapping("/proveedores")
    public List<Proveedor> proveedores() {
        return compras.proveedores();
    }

    @PostMapping("/proveedores")
    @RequiereRol(Rol.ADMINISTRADOR)
    public Proveedor crearProveedor(@RequestBody Proveedor p) {
        return compras.guardarProveedor(null, p, sesion.idUsuario());
    }

    @PutMapping("/proveedores/{id}")
    @RequiereRol(Rol.ADMINISTRADOR)
    public Proveedor actualizarProveedor(@PathVariable long id, @RequestBody Proveedor p) {
        return compras.guardarProveedor(id, p, sesion.idUsuario());
    }

    @GetMapping("/sugerencias")
    @RequiereRol(Rol.ADMINISTRADOR)
    public List<Map<String, Object>> sugerencias() {
        return compras.sugerenciasDeCompra();
    }

    @GetMapping("/ordenes")
    public List<OrdenCompra> ordenes() {
        return compras.ordenes();
    }

    @GetMapping("/ordenes/{id}")
    public OrdenCompra orden(@PathVariable long id) {
        return compras.obtenerOrden(id);
    }

    @PostMapping("/ordenes")
    @RequiereRol(Rol.ADMINISTRADOR)
    public OrdenCompra crearOrden(@RequestBody SolicitudOrden s) {
        return compras.crearOrden(s.proveedorId(), s.items(), s.observaciones(), sesion.idUsuario());
    }

    @PostMapping("/ordenes/{id}/estado")
    @RequiereRol(Rol.ADMINISTRADOR)
    public OrdenCompra estado(@PathVariable long id, @RequestBody Map<String, EstadoOrden> cuerpo) {
        return compras.cambiarEstadoOrden(id, cuerpo.get("estado"), sesion.idUsuario());
    }

    /** CU Registrar entrada / RF-12: Tendero y Administrador. */
    @PostMapping("/recepciones")
    public RecepcionMercancia recibir(@RequestBody SolicitudRecepcion s) {
        return compras.recibir(s.proveedorId(), s.ordenCompraId(), s.numeroDocumento(), s.items(), sesion.idUsuario());
    }

    @GetMapping("/recepciones")
    public List<RecepcionMercancia> recepciones() {
        return compras.recepciones();
    }

    @GetMapping("/recepciones/{id}")
    public RecepcionMercancia recepcion(@PathVariable long id) {
        return compras.obtenerRecepcion(id);
    }

    @GetMapping("/hoy")
    public LocalDate hoy() {
        return LocalDate.now();
    }
}
