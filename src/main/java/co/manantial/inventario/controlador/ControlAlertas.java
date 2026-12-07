package co.manantial.inventario.controlador;

import java.math.BigDecimal;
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

import co.manantial.inventario.config.NegocioException;
import co.manantial.inventario.config.RequiereRol;
import co.manantial.inventario.config.Sesion;
import co.manantial.inventario.modelo.catalogo.Alerta;
import co.manantial.inventario.modelo.usuarios.Rol;
import co.manantial.inventario.modelo.catalogo.ICatalogo;

/**
 * Componente "Controlador AlertasReportes" (interfaz IAlertasReportes, usa ICatalogo): alertas para el Administrador (RF-15, RF-14, RN-01) y los parametros
 * que las gobiernan (tolerancia de merma, dias de aviso de vencimiento, limite de perdida).
 */
@RestController
@RequestMapping("/api")
@RequiereRol(Rol.ADMINISTRADOR)
public class ControlAlertas {

    private final ICatalogo catalogo;
    private final Sesion sesion;

    public ControlAlertas(ICatalogo catalogo, Sesion sesion) {
        this.catalogo = catalogo;
        this.sesion = sesion;
    }

    @GetMapping("/alertas")
    public List<Alerta> alertas(@RequestParam(defaultValue = "true") boolean pendientes) {
        return catalogo.alertas(pendientes);
    }

    @PostMapping("/alertas/{id}/leida")
    public Map<String, String> marcarLeida(@PathVariable long id) {
        catalogo.marcarAlertaLeida(id, sesion.idUsuario());
        return Map.of("mensaje", "Alerta marcada como leida");
    }

    @PostMapping("/alertas/evaluar")
    public Map<String, Object> evaluar() {
        return Map.of("pendientes", catalogo.evaluarAlertas());
    }

    @GetMapping("/admin/parametros")
    public List<Map<String, Object>> parametros() {
        return catalogo.parametros();
    }

    @PutMapping("/admin/parametros/{clave}")
    public List<Map<String, Object>> guardarParametro(@PathVariable String clave, @RequestBody Map<String, String> cuerpo) {
        return catalogo.guardarParametro(clave, cuerpo.get("valor"), sesion.idUsuario());
    }
}
