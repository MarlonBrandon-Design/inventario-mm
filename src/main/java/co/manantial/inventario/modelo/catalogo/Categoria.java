package co.manantial.inventario.modelo.catalogo;

import com.fasterxml.jackson.annotation.JsonProperty;

public record Categoria(@JsonProperty("id") Long idCategoria, String nombre, String descripcion, boolean activa) { }
