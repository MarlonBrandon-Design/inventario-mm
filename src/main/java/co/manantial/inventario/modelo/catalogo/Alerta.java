package co.manantial.inventario.modelo.catalogo;

import java.time.LocalDateTime;

/** Aviso preventivo para el Administrador (RF-15). */
public record Alerta(Long id, Long productoId, String productoNombre, Long loteId, TipoAlerta tipo,
                     NivelAlerta nivel, String mensaje, LocalDateTime fecha, boolean atendida) { }
