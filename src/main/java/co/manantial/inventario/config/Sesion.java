package co.manantial.inventario.config;

import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import co.manantial.inventario.modelo.usuarios.Usuario;
import jakarta.servlet.http.HttpSession;

/** Acceso al usuario autenticado de la peticion actual. */
@Component
public class Sesion {

    public static final String ATRIBUTO_USUARIO = "usuarioMM";

    public Usuario usuarioActual() {
        Usuario u = (Usuario) sesion().getAttribute(ATRIBUTO_USUARIO);
        if (u == null) {
            throw new NegocioException("NO_AUTENTICADO", "Su sesion expiro. Ingrese de nuevo.");
        }
        return u;
    }

    public long idUsuario() {
        return usuarioActual().idUsuario();
    }

    public HttpSession sesion() {
        ServletRequestAttributes attrs = (ServletRequestAttributes) RequestContextHolder.currentRequestAttributes();
        return attrs.getRequest().getSession(true);
    }
}
