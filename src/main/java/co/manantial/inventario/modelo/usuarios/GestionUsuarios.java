package co.manantial.inventario.modelo.usuarios;

import java.util.List;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import co.manantial.inventario.config.NegocioException;
import co.manantial.inventario.persistencia.BitacoraDAO;
import co.manantial.inventario.persistencia.UsuarioDAO;

/** Interfaz IGestionUsuarios del paquete "Usuarios y Accesos". */
@Service
public class GestionUsuarios {

    private final UsuarioDAO usuarioDAO;
    private final BitacoraDAO bitacora;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder(10);   // AS-01

    public GestionUsuarios(UsuarioDAO usuarioDAO, BitacoraDAO bitacora) {
        this.usuarioDAO = usuarioDAO;
        this.bitacora = bitacora;
    }

    /** RF-01: valida usuario y contrasena contra la base de datos. */
    public Usuario autenticar(String nombreUsuario, String clave) {
        if (nombreUsuario == null || nombreUsuario.isBlank() || clave == null || clave.isBlank()) {
            throw new NegocioException("DATOS_INVALIDOS", "Ingrese usuario y contrasena.");
        }
        Usuario u = usuarioDAO.buscarPorNombreUsuario(nombreUsuario.trim())
                .filter(x -> encoder.matches(clave, usuarioDAO.hashDe(x.id()).orElse("")))
                .orElseThrow(() -> new NegocioException("CREDENCIALES_INVALIDAS", "Usuario o contrasena incorrectos."));
        if (!u.activo()) {
            throw new NegocioException("USUARIO_INACTIVO", "El usuario esta inactivo. Consulte al Administrador.");
        }
        return u;
    }

    public List<Usuario> listar() {
        return usuarioDAO.listar();
    }

    @Transactional
    public Usuario crear(String nombreUsuario, String nombreCompleto, String clave, Rol rol, long adminId) {
        if (nombreUsuario == null || !nombreUsuario.matches("[a-zA-Z0-9._-]{3,50}")) {
            throw new NegocioException("DATOS_INVALIDOS", "El usuario debe tener de 3 a 50 letras, numeros, punto, guion o guion bajo.");
        }
        validarClave(clave);
        if (nombreCompleto == null || nombreCompleto.isBlank() || rol == null) {
            throw new NegocioException("DATOS_INVALIDOS", "Nombre completo y rol son obligatorios.");
        }
        if (usuarioDAO.buscarPorNombreUsuario(nombreUsuario).isPresent()) {
            throw new NegocioException("DUPLICADO", "Ya existe un usuario con ese nombre.");
        }
        long id = usuarioDAO.insertar(nombreUsuario, nombreCompleto.trim(), encoder.encode(clave), rol);
        bitacora.registrar(adminId, "CREAR", "USUARIO", id, "Usuario " + nombreUsuario + " con rol " + rol);
        return usuarioDAO.buscarPorId(id).orElseThrow();
    }

    @Transactional
    public Usuario actualizar(long id, String nombreCompleto, Rol rol, boolean activo, long adminId) {
        Usuario actual = usuarioDAO.buscarPorId(id).orElseThrow(() -> new NegocioException("NO_ENCONTRADO", "Usuario no existe."));
        boolean dejaDeSerAdmin = actual.esAdministrador() && actual.activo() && (rol != Rol.ADMINISTRADOR || !activo);
        if (dejaDeSerAdmin && usuarioDAO.contarAdministradoresActivos() <= 1) {
            throw new NegocioException("REGLA", "Debe quedar al menos un Administrador activo.");
        }
        usuarioDAO.actualizar(id, nombreCompleto, rol, activo);
        bitacora.registrar(adminId, activo ? "MODIFICAR" : "INACTIVAR", "USUARIO", id,
                "Usuario " + actual.nombreUsuario() + ": rol " + actual.rol() + " -> " + rol + ", activo " + actual.activo() + " -> " + activo);
        return usuarioDAO.buscarPorId(id).orElseThrow();
    }

    @Transactional
    public void restablecerClave(long id, String nueva, long adminId) {
        validarClave(nueva);
        Usuario u = usuarioDAO.buscarPorId(id).orElseThrow(() -> new NegocioException("NO_ENCONTRADO", "Usuario no existe."));
        usuarioDAO.cambiarHash(id, encoder.encode(nueva));
        bitacora.registrar(adminId, "CAMBIAR_CLAVE", "USUARIO", id, "Se restablecio la contrasena de " + u.nombreUsuario());
    }

    @Transactional
    public void cambiarClavePropia(long id, String actual, String nueva) {
        if (!encoder.matches(actual == null ? "" : actual, usuarioDAO.hashDe(id).orElse(""))) {
            throw new NegocioException("CREDENCIALES_INVALIDAS", "La contrasena actual no es correcta.");
        }
        validarClave(nueva);
        usuarioDAO.cambiarHash(id, encoder.encode(nueva));
        bitacora.registrar(id, "CAMBIAR_CLAVE", "USUARIO", id, "El usuario cambio su propia contrasena");
    }

    private void validarClave(String clave) {
        if (clave == null || clave.length() < 8) {
            throw new NegocioException("DATOS_INVALIDOS", "La contrasena debe tener al menos 8 caracteres.");
        }
    }
}
