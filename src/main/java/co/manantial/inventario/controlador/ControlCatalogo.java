package co.manantial.inventario.controlador;

import java.util.List;
import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import co.manantial.inventario.config.RequiereRol;
import co.manantial.inventario.config.Sesion;
import co.manantial.inventario.modelo.catalogo.Categoria;
import co.manantial.inventario.modelo.catalogo.GestionCatalogo;
import co.manantial.inventario.modelo.catalogo.Lote;
import co.manantial.inventario.modelo.catalogo.Producto;
import co.manantial.inventario.modelo.catalogo.ProductoConEstado;
import co.manantial.inventario.modelo.usuarios.Rol;

/** IGestionCatalogo: consulta (ambos roles) y administracion del catalogo (solo ADMINISTRADOR). */
@RestController
@RequestMapping("/api/catalogo")
public class ControlCatalogo {

    private final GestionCatalogo catalogo;
    private final Sesion sesion;

    public ControlCatalogo(GestionCatalogo catalogo, Sesion sesion) {
        this.catalogo = catalogo;
        this.sesion = sesion;
    }

    /** Consulta agil por codigo o nombre con semaforo de estado (IU-03, RP-01). */
    @GetMapping("/productos")
    public List<ProductoConEstado> buscar(@RequestParam(required = false) String q,
                                         @RequestParam(defaultValue = "true") boolean soloActivos) {
        boolean admin = sesion.usuarioActual().esAdministrador();
        List<ProductoConEstado> lista = catalogo.buscarConEstado(q, soloActivos || !admin);
        if (admin) {
            return lista;
        }
        return lista.stream().map(pe -> new ProductoConEstado(sinCosto(pe.producto()), pe.estado(), pe.proximoVencimiento(),
                pe.motivoEstado())).toList();
    }

    /** RF-02: el Tendero no ve el precio de compra (informacion financiera). */
    private Producto sinCosto(Producto p) {
        return new Producto(p.id(), p.codigo(), p.nombre(), p.categoriaId(), p.categoriaNombre(), p.proveedorId(), p.proveedorNombre(),
                p.unidadMedida(), p.esFraccionado(), p.esPerecedero(), null, p.precioVenta(), p.stockActual(), p.stockMinimo(),
                p.stockMaximo(), p.productoPadreId(), p.productoPadreNombre(), p.factorConversion(), p.activo());
    }

    @GetMapping("/productos/{id}")
    public Producto obtener(@PathVariable long id) {
        Producto p = catalogo.obtener(id);
        return sesion.usuarioActual().esAdministrador() ? p : sinCosto(p);
    }

    @GetMapping("/productos/{id}/lotes")
    public List<Lote> lotes(@PathVariable long id) {
        return catalogo.lotesDe(id);
    }

    @PostMapping("/productos")
    @RequiereRol(Rol.ADMINISTRADOR)
    public Producto crear(@RequestBody Producto p) {
        return catalogo.crear(p, sesion.idUsuario());
    }

    @PutMapping("/productos/{id}")
    @RequiereRol(Rol.ADMINISTRADOR)
    public Producto actualizar(@PathVariable long id, @RequestBody Producto p) {
        return catalogo.actualizar(id, p, sesion.idUsuario());
    }

    @PostMapping("/productos/{id}/activo")
    @RequiereRol(Rol.ADMINISTRADOR)
    public Producto activar(@PathVariable long id, @RequestBody Map<String, Boolean> cuerpo) {
        catalogo.cambiarActivo(id, Boolean.TRUE.equals(cuerpo.get("activo")), sesion.idUsuario());
        return catalogo.obtener(id);
    }

    @GetMapping("/categorias")
    public List<Categoria> categorias() {
        return catalogo.categorias();
    }

    @PostMapping("/categorias")
    @RequiereRol(Rol.ADMINISTRADOR)
    public Categoria crearCategoria(@RequestBody Categoria c) {
        return catalogo.guardarCategoria(null, c.nombre(), c.descripcion(), true, sesion.idUsuario());
    }

    @PutMapping("/categorias/{id}")
    @RequiereRol(Rol.ADMINISTRADOR)
    public Categoria actualizarCategoria(@PathVariable long id, @RequestBody Categoria c) {
        return catalogo.guardarCategoria(id, c.nombre(), c.descripcion(), c.activa(), sesion.idUsuario());
    }
}
