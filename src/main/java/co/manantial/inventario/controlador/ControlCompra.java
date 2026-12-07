package co.manantial.inventario.controlador;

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
import co.manantial.inventario.modelo.compras.IStock;
import co.manantial.inventario.modelo.compras.OrdenCompra;
import co.manantial.inventario.modelo.compras.Proveedor;
import co.manantial.inventario.modelo.usuarios.Rol;

/** Componente "Controlador compras" (ofrece IAbastecimiento, usa IStock): proveedores, sugerencias (RF-11) y ordenes de compra. La recepcion esta en ControlRecepcion. */
@RestController
@RequestMapping("/api/compras")
public class ControlCompra {

    public record SolicitudOrden(Long proveedorId, List<IStock.ItemOrden> items, String observaciones) { }

    private final IStock compras;
    private final Sesion sesion;

    public ControlCompra(IStock compras, Sesion sesion) {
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

    /** RF-11 y CUS-06: el Administrador y el Tendero ven las sugerencias; al Tendero no se le envia el costo (RF-02). */
    @GetMapping("/sugerencias")
    public List<Map<String, Object>> sugerencias() {
        List<Map<String, Object>> grupos = compras.generarSugerencias();
        if (!sesion.usuarioActual().esAdministrador()) {
            for (Map<String, Object> g : grupos) {
                @SuppressWarnings("unchecked")
                List<Map<String, Object>> items = (List<Map<String, Object>>) g.get("items");
                items.forEach(i -> i.remove("costoUnitario"));
            }
        }
        return grupos;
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

}
