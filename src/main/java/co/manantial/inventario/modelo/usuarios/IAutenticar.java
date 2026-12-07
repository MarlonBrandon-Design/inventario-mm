package co.manantial.inventario.modelo.usuarios;

import java.time.LocalDate;
import java.util.List;

/**
 * Interfaz IAutenticar del diagrama de componentes: la ofrece el componente "Usuarios y Accesos"
 * y la usa el componente "Controlador acceso" (RF-01, RF-02, AS-01, AS-07).
 */
public interface IAutenticar {

    Usuario autenticar(String nombreUsuario, String contraseña);

    List<Usuario> listar();

    Usuario crear(String nombreUsuario, String nombreCompleto, String contraseña, Rol rol, long adminId);

    Usuario actualizar(long idUsuario, String nombreCompleto, Rol rol, boolean activo, long adminId);

    void restablecerClave(long idUsuario, String nueva, long adminId);

    void cambiarClavePropia(long idUsuario, String actual, String nueva);

    /** AS-07: deja un registro inalterable en la bitacora. */
    void registrarEvento(long idUsuario, String accion, String entidad, Long entidadId, String detalle);

    List<BitacoraAuditoria> consultarBitacora(LocalDate desde, LocalDate hasta);
}
