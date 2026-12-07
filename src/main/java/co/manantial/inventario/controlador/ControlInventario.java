package co.manantial.inventario.controlador;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import co.manantial.inventario.config.RequiereRol;
import co.manantial.inventario.config.Sesion;
import co.manantial.inventario.modelo.catalogo.CausaMerma;
import co.manantial.inventario.modelo.catalogo.GestionInventario;
import co.manantial.inventario.modelo.catalogo.Merma;
import co.manantial.inventario.modelo.catalogo.MovimientoInventario;
import co.manantial.inventario.modelo.catalogo.Producto;
import co.manantial.inventario.modelo.catalogo.TipoMovimiento;
import co.manantial.inventario.modelo.usuarios.Rol;
import co.manantial.inventario.persistencia.MovimientoDAO;

/** Movimientos de inventario: apertura Padre-Hijo, mermas (ControlMerma) y ajustes manuales. */
@RestController
@RequestMapping("/api/inventario")
public class ControlInventario {

    public record SolicitudMerma(Long productoId, BigDecimal cantidad, CausaMerma causa, String justificacion, String referencia) { }
    public record SolicitudAjuste(Long productoId, boolean positivo, BigDecimal cantidad, String motivo, LocalDate fechaVencimiento,
                                  BigDecimal costoUnitario) { }

    private final GestionInventario inventario;
    private final MovimientoDAO movimientoDAO;
    private final Sesion sesion;

    public ControlInventario(GestionInventario inventario, MovimientoDAO movimientoDAO, Sesion sesion) {
        this.inventario = inventario;
        this.movimientoDAO = movimientoDAO;
        this.sesion = sesion;
    }

    /** RF-08: abrir un empaque Padre para obtener unidades del Hijo. */
    @PostMapping("/apertura")
    public Map<String, Object> abrir(@RequestBody Map<String, Long> cuerpo) {
        return inventario.abrirEmpaquePadre(cuerpo.get("productoId"), sesion.idUsuario());
    }

    /** RF-14: registro de merma (Tendero y Administrador). */
    @PostMapping("/mermas")
    public Merma merma(@RequestBody SolicitudMerma s) {
        return inventario.registrarMerma(s.productoId() == null ? -1 : s.productoId(), s.cantidad(), s.causa(), s.justificacion(),
                s.referencia(), sesion.idUsuario());
    }

    /** Ajuste manual de inventario por conteo fisico: solo Administrador, queda en la bitacora (AS-07). */
    @PostMapping("/ajustes")
    @RequiereRol(Rol.ADMINISTRADOR)
    public Producto ajuste(@RequestBody SolicitudAjuste s) {
        return inventario.ajustar(s.productoId() == null ? -1 : s.productoId(), s.positivo(), s.cantidad(), s.motivo(),
                s.fechaVencimiento(), s.costoUnitario(), sesion.idUsuario());
    }

    @GetMapping("/movimientos")
    @RequiereRol(Rol.ADMINISTRADOR)
    public List<MovimientoInventario> movimientos(@RequestParam(required = false) LocalDate desde,
                                                  @RequestParam(required = false) LocalDate hasta,
                                                  @RequestParam(required = false) Long productoId,
                                                  @RequestParam(required = false) TipoMovimiento tipo) {
        LocalDate h = hasta == null ? LocalDate.now() : hasta;
        return movimientoDAO.listar(desde == null ? h.minusDays(7) : desde, h, productoId, tipo);
    }
}
