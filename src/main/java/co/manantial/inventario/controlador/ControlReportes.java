package co.manantial.inventario.controlador;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import co.manantial.inventario.config.NegocioException;
import co.manantial.inventario.config.RequiereRol;
import co.manantial.inventario.modelo.usuarios.BitacoraAuditoria;
import co.manantial.inventario.modelo.usuarios.Rol;
import co.manantial.inventario.persistencia.AlertaDAO;
import co.manantial.inventario.persistencia.BitacoraDAO;
import co.manantial.inventario.persistencia.ReporteDAO;
import co.manantial.inventario.persistencia.RespaldoBD;

/** IAlertasReportes: panel ejecutivo (IU-02), informes exportables (RF-17) y consulta de la bitacora (AS-07). Solo ADMINISTRADOR. */
@RestController
@RequestMapping("/api")
@RequiereRol(Rol.ADMINISTRADOR)
public class ControlReportes {

    private final AlertaDAO alertaDAO;
    private final ReporteDAO reporteDAO;
    private final BitacoraDAO bitacora;

    private final RespaldoBD respaldo;

    public ControlReportes(AlertaDAO alertaDAO, ReporteDAO reporteDAO, BitacoraDAO bitacora, RespaldoBD respaldo) {
        this.alertaDAO = alertaDAO;
        this.reporteDAO = reporteDAO;
        this.bitacora = bitacora;
        this.respaldo = respaldo;
    }

    /** AS-04: respaldo manual ademas del automatico diario. */
    @org.springframework.web.bind.annotation.PostMapping("/admin/respaldo")
    public Map<String, Object> respaldoAhora() {
        java.io.File f = respaldo.ejecutar();
        if (f == null) {
            throw new NegocioException("RESPALDO_FALLIDO", "No se pudo crear el respaldo. Verifique que mysqldump este instalado en el servidor.");
        }
        return Map.of("archivo", f.getName(), "bytes", f.length());
    }

    /** Bitacora de auditoria inalterable (AS-07). */
    @GetMapping("/admin/bitacora")
    public List<BitacoraAuditoria> bitacora(@RequestParam(required = false) LocalDate desde,
                                            @RequestParam(required = false) LocalDate hasta) {
        LocalDate h = hasta == null ? LocalDate.now() : hasta;
        return bitacora.listar(desde == null ? h.minusDays(30) : desde, h);
    }

    @GetMapping("/panel")
    public Map<String, Object> panel() {
        LocalDate hoy = LocalDate.now();
        Map<String, Object> r = new LinkedHashMap<>(reporteDAO.metricasDelDia(hoy));
        r.put("ventasUltimos7Dias", reporteDAO.ventasUltimosDias(hoy.minusDays(6)));
        r.put("alertas", alertaDAO.listar(true).stream().limit(8).toList());
        return r;
    }

    /** Reportes: inventario, movimientos, mermas, ventas. formato=csv para exportar. */
    @GetMapping("/reportes/{tipo}")
    public ResponseEntity<?> reporte(@PathVariable String tipo, @RequestParam(required = false) LocalDate desde,
                                     @RequestParam(required = false) LocalDate hasta,
                                     @RequestParam(defaultValue = "json") String formato) {
        LocalDate h = hasta == null ? LocalDate.now() : hasta;
        LocalDate d = desde == null ? h.withDayOfMonth(1) : desde;
        if (d.isAfter(h)) {
            throw new NegocioException("DATOS_INVALIDOS", "La fecha inicial no puede ser posterior a la final.");
        }
        List<Map<String, Object>> filas = switch (tipo) {
            case "inventario" -> reporteDAO.estadoInventario();
            case "movimientos" -> reporteDAO.movimientosResumen(d, h);
            case "mermas" -> reporteDAO.perdidasPorMerma(d, h);
            case "ventas" -> reporteDAO.ventasPorProducto(d, h);
            default -> throw new NegocioException("NO_ENCONTRADO", "Tipo de reporte desconocido.");
        };
        if ("csv".equalsIgnoreCase(formato)) {
            String nombre = "reporte_" + tipo + "_" + d + "_" + h + ".csv";
            byte[] cuerpo = ("﻿" + aCsv(filas)).getBytes(StandardCharsets.UTF_8);
            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + nombre + "\"")
                    .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                    .body(cuerpo);
        }
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("tipo", tipo);
        r.put("desde", d);
        r.put("hasta", h);
        r.put("filas", filas);
        return ResponseEntity.ok(r);
    }

    private static String aCsv(List<Map<String, Object>> filas) {
        if (filas.isEmpty()) {
            return "sin datos\n";
        }
        StringBuilder sb = new StringBuilder(String.join(";", filas.get(0).keySet())).append('\n');
        for (Map<String, Object> f : filas) {
            sb.append(String.join(";", f.values().stream().map(ControlReportes::celda).toList())).append('\n');
        }
        return sb.toString();
    }

    private static String celda(Object v) {
        if (v == null) {
            return "";
        }
        String s = v instanceof BigDecimal b ? b.toPlainString() : v.toString();
        if (v instanceof String && (s.startsWith("=") || s.startsWith("+") || s.startsWith("-") || s.startsWith("@"))) {
            s = "'" + s;   // evita inyeccion de formulas en hojas de calculo
        }
        return s.contains(";") || s.contains("\"") ? "\"" + s.replace("\"", "\"\"") + "\"" : s;
    }
}
