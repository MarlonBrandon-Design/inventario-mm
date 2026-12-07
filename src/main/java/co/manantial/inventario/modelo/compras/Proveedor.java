package co.manantial.inventario.modelo.compras;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Clase Proveedor del diagrama de clases: idProveedor, empresaMarca, preventistaNombre, telefono.
 * Un proveedor recibe 0..* ordenes de compra. "activo" permite inactivarlo sin borrar su historial.
 */
public record Proveedor(@JsonProperty("id") Long idProveedor, String empresaMarca, String preventistaNombre,
                        String telefono, boolean activo) { }
