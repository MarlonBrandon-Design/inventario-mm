package co.manantial.inventario.modelo.catalogo;

import java.time.LocalDate;

public record ProductoConEstado(Producto producto, EstadoStock estado, LocalDate proximoVencimiento, String motivoEstado) { }
