package co.manantial.inventario.modelo.usuarios;

import java.time.LocalDateTime;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Clase BitacoraAuditoria del diagrama de clases: idLog, accion, entidad, fechaHora (AS-07).
 * Un Usuario genera 0..* registros. usuarioId, nombreUsuario, entidadId y detalle completan el registro.
 */
public record BitacoraAuditoria(@JsonProperty("id") Long idLog, Long usuarioId, String nombreUsuario, String accion,
                                String entidad, Long entidadId, String detalle,
                                @JsonProperty("fecha") LocalDateTime fechaHora) { }
