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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import co.manantial.inventario.config.RequiereRol;
import co.manantial.inventario.config.Sesion;
import co.manantial.inventario.modelo.usuarios.BitacoraAuditoria;
import co.manantial.inventario.modelo.usuarios.IAutenticar;
import co.manantial.inventario.modelo.usuarios.Rol;
import co.manantial.inventario.modelo.usuarios.Usuario;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

/**
 * Componente "Controlador acceso": ofrece la interfaz IAutenticacion a UIAcceso y usa IAutenticar del Modelo.
 * Inicio y cierre de sesion (RF-01) y administracion de perfiles y roles (RF-02) y consulta de la bitacora (AS-07).
 */
@RestController
@RequestMapping("/api")
public class ControlAcceso {

    public record Credenciales(String usuario, String clave) { }
    public record CambioClave(String actual, String nueva) { }
    public record NuevoUsuario(String nombreUsuario, String nombreCompleto, String clave, Rol rol) { }
    public record EdicionUsuario(String nombreCompleto, Rol rol, boolean activo) { }
    public record NuevaClave(String clave) { }

    private final IAutenticar usuarios;
    private final Sesion sesion;

    public ControlAcceso(IAutenticar usuarios, Sesion sesion) {
        this.usuarios = usuarios;
        this.sesion = sesion;
    }

    @PostMapping("/acceso/login")
    public Usuario login(@RequestBody Credenciales c, HttpServletRequest req) {
        Usuario u = usuarios.autenticar(c.usuario(), c.clave());
        HttpSession anterior = req.getSession(false);
        if (anterior != null) {
            anterior.invalidate();   // evita fijacion de sesion
        }
        req.getSession(true).setAttribute(Sesion.ATRIBUTO_USUARIO, u);
        return u;
    }

    /** Devuelve el usuario de la sesion o 401 si no hay sesion (lo usa la Vista al cargar). */
    @GetMapping("/acceso/sesion")
    public Usuario sesionActual() {
        return sesion.usuarioActual();
    }

    @PostMapping("/acceso/logout")
    public Map<String, String> logout(HttpServletRequest req) {
        HttpSession s = req.getSession(false);
        if (s != null) {
            s.invalidate();
        }
        return Map.of("mensaje", "Sesion cerrada");
    }

    @PostMapping("/acceso/cambiar-clave")
    public Map<String, String> cambiarClave(@RequestBody CambioClave c) {
        usuarios.cambiarClavePropia(sesion.idUsuario(), c.actual(), c.nueva());
        return Map.of("mensaje", "Contrasena actualizada");
    }

    // ---------------------------------------------------------------- administracion de perfiles (solo ADMINISTRADOR)

    @GetMapping("/admin/usuarios")
    @RequiereRol(Rol.ADMINISTRADOR)
    public List<Usuario> listarUsuarios() {
        return usuarios.listar();
    }

    @PostMapping("/admin/usuarios")
    @RequiereRol(Rol.ADMINISTRADOR)
    public Usuario crearUsuario(@RequestBody NuevoUsuario u) {
        return usuarios.crear(u.nombreUsuario(), u.nombreCompleto(), u.clave(), u.rol(), sesion.idUsuario());
    }

    @PutMapping("/admin/usuarios/{id}")
    @RequiereRol(Rol.ADMINISTRADOR)
    public Usuario actualizarUsuario(@PathVariable long id, @RequestBody EdicionUsuario u) {
        return usuarios.actualizar(id, u.nombreCompleto(), u.rol(), u.activo(), sesion.idUsuario());
    }

    @PostMapping("/admin/usuarios/{id}/clave")
    @RequiereRol(Rol.ADMINISTRADOR)
    public Map<String, String> restablecerClave(@PathVariable long id, @RequestBody NuevaClave c) {
        usuarios.restablecerClave(id, c.clave(), sesion.idUsuario());
        return Map.of("mensaje", "Contrasena restablecida");
    }

    /** Bitacora de auditoria inalterable (AS-07). */
    @GetMapping("/admin/bitacora")
    @RequiereRol(Rol.ADMINISTRADOR)
    public List<BitacoraAuditoria> bitacora(@RequestParam(required = false) LocalDate desde,
                                            @RequestParam(required = false) LocalDate hasta) {
        return usuarios.consultarBitacora(desde, hasta);
    }
}
