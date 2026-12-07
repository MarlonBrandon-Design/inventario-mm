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

import co.manantial.inventario.config.NegocioException;
import co.manantial.inventario.config.RequiereRol;
import co.manantial.inventario.config.Sesion;
import co.manantial.inventario.modelo.usuarios.BitacoraAuditoria;
import co.manantial.inventario.modelo.usuarios.GestionUsuarios;
import co.manantial.inventario.modelo.usuarios.Rol;
import co.manantial.inventario.modelo.usuarios.Usuario;
import co.manantial.inventario.persistencia.BitacoraDAO;
import co.manantial.inventario.persistencia.ParametroDAO;

/** Administracion de perfiles, bitacora y parametros. Solo ADMINISTRADOR (RF-02). */
@RestController
@RequestMapping("/api/admin")
@RequiereRol(Rol.ADMINISTRADOR)
public class ControlUsuarios {

    public record NuevoUsuario(String nombreUsuario, String nombreCompleto, String clave, Rol rol) { }
    public record EdicionUsuario(String nombreCompleto, Rol rol, boolean activo) { }
    public record NuevaClave(String clave) { }

    private final GestionUsuarios usuarios;
    private final BitacoraDAO bitacora;
    private final ParametroDAO parametros;
    private final Sesion sesion;

    public ControlUsuarios(GestionUsuarios usuarios, BitacoraDAO bitacora, ParametroDAO parametros, Sesion sesion) {
        this.usuarios = usuarios;
        this.bitacora = bitacora;
        this.parametros = parametros;
        this.sesion = sesion;
    }

    @GetMapping("/usuarios")
    public List<Usuario> listar() {
        return usuarios.listar();
    }

    @PostMapping("/usuarios")
    public Usuario crear(@RequestBody NuevoUsuario u) {
        return usuarios.crear(u.nombreUsuario(), u.nombreCompleto(), u.clave(), u.rol(), sesion.idUsuario());
    }

    @PutMapping("/usuarios/{id}")
    public Usuario actualizar(@PathVariable long id, @RequestBody EdicionUsuario u) {
        return usuarios.actualizar(id, u.nombreCompleto(), u.rol(), u.activo(), sesion.idUsuario());
    }

    @PostMapping("/usuarios/{id}/clave")
    public Map<String, String> restablecer(@PathVariable long id, @RequestBody NuevaClave c) {
        usuarios.restablecerClave(id, c.clave(), sesion.idUsuario());
        return Map.of("mensaje", "Contrasena restablecida");
    }

    @GetMapping("/bitacora")
    public List<BitacoraAuditoria> bitacora(@RequestParam(required = false) LocalDate desde,
                                            @RequestParam(required = false) LocalDate hasta) {
        LocalDate h = hasta == null ? LocalDate.now() : hasta;
        return bitacora.listar(desde == null ? h.minusDays(30) : desde, h);
    }

    @GetMapping("/parametros")
    public List<Map<String, Object>> parametros() {
        return parametros.listar();
    }

    @PutMapping("/parametros/{clave}")
    public List<Map<String, Object>> guardarParametro(@PathVariable String clave, @RequestBody Map<String, String> cuerpo) {
        String valor = cuerpo.get("valor");
        java.math.BigDecimal v;
        try {
            v = new java.math.BigDecimal(valor);
        } catch (Exception e) {
            throw new NegocioException("DATOS_INVALIDOS", "El valor debe ser numerico.");
        }
        switch (clave) {
            case ParametroDAO.TOLERANCIA_MERMA -> {
                if (v.compareTo(java.math.BigDecimal.ONE) < 0 || v.compareTo(java.math.BigDecimal.valueOf(3)) > 0) {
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
