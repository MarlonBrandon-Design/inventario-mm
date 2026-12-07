package co.manantial.inventario.config;

import java.util.LinkedHashMap;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Convierte los errores en respuestas JSON uniformes (IC-02). */
@RestControllerAdvice
public class ManejadorErrores {

    private static final Logger LOG = LoggerFactory.getLogger(ManejadorErrores.class);

    @ExceptionHandler(NegocioException.class)
    public ResponseEntity<Map<String, Object>> negocio(NegocioException e) {
        HttpStatus estado = switch (e.getCodigo()) {
            case "NO_AUTENTICADO" -> HttpStatus.UNAUTHORIZED;
            case "ACCESO_DENEGADO" -> HttpStatus.FORBIDDEN;
            case "NO_ENCONTRADO" -> HttpStatus.NOT_FOUND;
            default -> HttpStatus.UNPROCESSABLE_ENTITY;
        };
        return ResponseEntity.status(estado).body(cuerpo(e.getCodigo(), e.getMessage(), e.getDatos()));
    }

    @ExceptionHandler(DuplicateKeyException.class)
    public ResponseEntity<Map<String, Object>> duplicado(DuplicateKeyException e) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(cuerpo("DUPLICADO", "Ya existe un registro con ese dato unico (codigo, nombre o documento).", null));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Map<String, Object>> malFormado(HttpMessageNotReadableException e) {
        return ResponseEntity.badRequest().body(cuerpo("DATOS_INVALIDOS", "La solicitud tiene datos con formato invalido.", null));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> general(Exception e) {
        LOG.error("Error no controlado", e);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(cuerpo("ERROR_INTERNO", "Ocurrio un error al guardar. No se aplicaron cambios; intente de nuevo.", null));
    }

    private Map<String, Object> cuerpo(String codigo, String mensaje, Object datos) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("codigo", codigo);
        m.put("mensaje", mensaje);
        if (datos != null) {
            m.put("datos", datos);
        }
        return m;
    }
}
