package co.manantial.inventario.controlador;

import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import co.manantial.inventario.config.Sesion;
import co.manantial.inventario.modelo.usuarios.GestionUsuarios;
import co.manantial.inventario.modelo.usuarios.Usuario;
import co.manantial.inventario.persistencia.BitacoraDAO;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

/** IAutenticacion: inicio y cierre de sesion (RF-01). */
@RestController
@RequestMapping("/api/acceso")
public class ControlAcceso {

    public record Credenciales(String usuario, String clave) { }
    public record CambioClave(String actual, String nueva) { }

    private final GestionUsuarios usuarios;
    private final BitacoraDAO bitacora;
    private final Sesion sesion;

    public ControlAcceso(GestionUsuarios usuarios, BitacoraDAO bitacora, Sesion sesion) {
        this.usuarios = usuarios;
        this.bitacora = bitacora;
        this.sesion = sesion;
    }

    @PostMapping("/login")
    public Usuario login(@RequestBody Credenciales c, HttpServletRequest req) {
        Usuario u = usuarios.autenticar(c.usuario(), c.clave());
        HttpSession anterior = req.getSession(false);
        if (anterior != null) {
            anterior.invalidate();   // evita fijacion de sesion
        }
        req.getSession(true).setAttribute(Sesion.ATRIBUTO_USUARIO, u);
        bitacora.registrar(u.id(), "INICIO_SESION", "USUARIO", u.id(), "Ingreso de " + u.nombreUsuario());
        return u;
    }

    /** Devuelve el usuario de la sesion o 401 si no hay sesion (lo usa la Vista al cargar). */
    @GetMapping("/sesion")
    public Usuario sesionActual() {
        return sesion.usuarioActual();
    }

    @PostMapping("/logout")
    public Map<String, String> logout(HttpServletRequest req) {
        HttpSession s = req.getSession(false);
        if (s != null) {
            s.invalidate();
        }
        return Map.of("mensaje", "Sesion cerrada");
    }

    @PostMapping("/cambiar-clave")
    public Map<String, String> cambiarClave(@RequestBody CambioClave c) {
        usuarios.cambiarClavePropia(sesion.idUsuario(), c.actual(), c.nueva());
        return Map.of("mensaje", "Contrasena actualizada");
    }
}
