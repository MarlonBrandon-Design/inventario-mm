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
import co.manantial.inventario.modelo.catalogo.EvaluadorAlertas;
import co.manantial.inventario.modelo.usuarios.Rol;
import co.manantial.inventario.persistencia.AlertaDAO;
import co.manantial.inventario.persistencia.BitacoraDAO;
import co.manantial.inventario.persistencia.ParametroDAO;

/**
 * IAlertasReportes: alertas para el Administrador (RF-15, RF-14, RN-01) y los parametros
 * que las gobiernan (tolerancia de merma, dias de aviso de vencimiento, limite de perdida).
 */
@RestController
@RequestMapping("/api")
@RequiereRol(Rol.ADMINISTRADOR)
public class ControlAlertas {

    private final AlertaDAO alertaDAO;
    private final EvaluadorAlertas evaluador;
    private final ParametroDAO parametros;
    private final BitacoraDAO bitacora;
    private final Sesion sesion;

    public ControlAlertas(AlertaDAO alertaDAO, EvaluadorAlertas evaluador, ParametroDAO parametros, BitacoraDAO bitacora,
                          Sesion sesion) {
        this.alertaDAO = alertaDAO;
        this.evaluador = evaluador;
        this.parametros = parametros;
        this.bitacora = bitacora;
        this.sesion = sesion;
    }

    @GetMapping("/alertas")
    public List<Alerta> alertas(@RequestParam(defaultValue = "true") boolean pendientes) {
        return alertaDAO.listar(pendientes);
    }

    @PostMapping("/alertas/{id}/leida")
    public Map<String, String> marcarLeida(@PathVariable long id) {
        alertaDAO.marcarLeida(id);
        bitacora.registrar(sesion.idUsuario(), "LEER", "ALERTA", id, "Alerta marcada como leida");
        return Map.of("mensaje", "Alerta marcada como leida");
    }

    @PostMapping("/alertas/evaluar")
    public Map<String, Object> evaluar() {
        evaluador.evaluacionPeriodica();
        return Map.of("pendientes", alertaDAO.contarPendientes());
    }

    @GetMapping("/admin/parametros")
    public List<Map<String, Object>> parametros() {
        return parametros.listar();
    }

    @PutMapping("/admin/parametros/{clave}")
    public List<Map<String, Object>> guardarParametro(@PathVariable String clave, @RequestBody Map<String, String> cuerpo) {
        BigDecimal v;
        try {
            v = new BigDecimal(cuerpo.get("valor"));
        } catch (Exception e) {
            throw new NegocioException("DATOS_INVALIDOS", "El valor debe ser numerico.");
        }
        switch (clave) {
            case ParametroDAO.TOLERANCIA_MERMA -> {
                if (v.compareTo(BigDecimal.ONE) < 0 || v.compareTo(BigDecimal.valueOf(3)) > 0) {
                    throw new NegocioException("DATOS_INVALIDOS", "La tolerancia de merma debe estar entre 1% y 3% (RF-14).");
                }
            }
            case ParametroDAO.DIAS_VENCIMIENTO, ParametroDAO.LIMITE_MERMA_MARGEN -> {
                if (v.signum() <= 0) {
                    throw new NegocioException("DATOS_INVALIDOS", "El valor debe ser mayor a cero.");
                }
            }
            default -> throw new NegocioException("NO_ENCONTRADO", "Parametro desconocido.");
        }
        parametros.guardar(clave, v.toPlainString());
        bitacora.registrar(sesion.idUsuario(), "PARAMETRO", "PARAMETRO", null, clave + " = " + v.toPlainString());
        return parametros.listar();
    }
}
