package co.manantial.inventario.modelo.usuarios;

import java.io.Serializable;
import java.time.LocalDateTime;

/** Usuario del sistema. El hash de la contrasena nunca sale del servidor. */
public record Usuario(Long id, String nombreUsuario, String nombreCompleto, Rol rol,
                      boolean activo, LocalDateTime creadoEn) implements Serializable {

    public boolean esAdministrador() {
        return rol == Rol.ADMINISTRADOR;
    }
}
