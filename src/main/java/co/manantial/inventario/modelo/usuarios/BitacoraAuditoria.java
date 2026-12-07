package co.manantial.inventario.modelo.usuarios;

import java.time.LocalDateTime;

/** Registro inalterable de auditoria (AS-07). */
public record BitacoraAuditoria(Long id, Long usuarioId, String nombreUsuario, String accion,
                                String entidad, Long entidadId, String detalle, LocalDateTime fecha) { }
