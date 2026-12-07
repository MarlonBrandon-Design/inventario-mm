package co.manantial.inventario.modelo.usuarios;

import java.io.Serializable;
import java.time.LocalDateTime;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Clase Usuario del diagrama de clases: idUsuario, nombreUsuario, contraseñaHash, rol, activo y autenticar().
 * nombreCompleto y creadoEn son datos de apoyo para la interfaz. El hash nunca sale del servidor (@JsonIgnore).
 */
public record Usuario(@JsonProperty("id") Long idUsuario, String nombreUsuario, @JsonIgnore String contraseñaHash,
                      Rol rol, boolean activo, String nombreCompleto, LocalDateTime creadoEn) implements Serializable {

    private static final BCryptPasswordEncoder CIFRADO = new BCryptPasswordEncoder(10);   // AS-01

    /** RF-01: compara la contrasena digitada con el hash guardado. */
    public boolean autenticar(String contraseña) {
        return contraseña != null && contraseñaHash != null && CIFRADO.matches(contraseña, contraseñaHash);
    }

    /** AS-01: genera el hash BCrypt de una contrasena nueva. */
    public static String cifrar(String contraseña) {
        return CIFRADO.encode(contraseña);
    }

    public boolean esAdministrador() {
        return rol == Rol.ADMINISTRADOR;
    }

    /** Copia sin el hash, para guardar en la sesion HTTP. */
    public Usuario sinHash() {
        return new Usuario(idUsuario, nombreUsuario, null, rol, activo, nombreCompleto, creadoEn);
    }
}
