package co.manantial.inventario.config;

import java.util.Arrays;

import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import co.manantial.inventario.modelo.usuarios.Usuario;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

/**
 * Exige sesion iniciada en toda la API (RF-01) y valida el rol requerido (RF-02).
 * La sesion expira tras 30 minutos de inactividad (AS-02, ver application.properties).
 */
@Component
public class InterceptorSeguridad implements HandlerInterceptor {

    @Override
    public boolean preHandle(HttpServletRequest req, HttpServletResponse res, Object handler) {
        if (!(handler instanceof HandlerMethod metodo)) {
            return true;
        }
        HttpSession sesion = req.getSession(false);
        Usuario usuario = sesion == null ? null : (Usuario) sesion.getAttribute(Sesion.ATRIBUTO_USUARIO);
        if (usuario == null) {
            throw new NegocioException("NO_AUTENTICADO", "Debe iniciar sesion.");
        }
        RequiereRol regla = metodo.getMethodAnnotation(RequiereRol.class);
        if (regla == null) {
            regla = metodo.getBeanType().getAnnotation(RequiereRol.class);
        }
        if (regla != null && Arrays.stream(regla.value()).noneMatch(r -> r == usuario.rol())) {
            throw new NegocioException("ACCESO_DENEGADO", "Su rol no tiene permiso para esta opcion.");
        }
        return true;
    }
}
