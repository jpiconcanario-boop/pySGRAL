package negocio;

import dao.UsuarioDAO;
import java.sql.SQLException;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;
import modelo.SesionUsuario;
import modelo.Usuario;

public class UsuarioNegocio {

    public static final String ROL_ADMIN = "ADMIN";
    public static final String ROL_BIBLIOTECARIO = "BIBLIOTECARIO";

    private static final Set<String> ROLES_VALIDOS = Set.of(ROL_ADMIN, ROL_BIBLIOTECARIO);
    private static final Pattern PATRON_USERNAME = Pattern.compile("^[a-zA-Z0-9._-]{3,40}$");
    private static final int LONGITUD_MIN_PASSWORD = 6;

    private final UsuarioDAO usuarioDAO;

    public UsuarioNegocio() {
        this(new UsuarioDAO());
    }

    public UsuarioNegocio(UsuarioDAO usuarioDAO) {
        if (usuarioDAO == null) {
            throw new IllegalArgumentException("El DAO de usuario no puede ser nulo.");
        }
        this.usuarioDAO = usuarioDAO;
    }

    public List<Usuario> listar(SesionUsuario sesion, boolean soloActivos, String filtro, String rol)
            throws Exception {
        validarAdmin(sesion);
        String rolNorm = null;
        if (rol != null && !rol.isBlank()) {
            rolNorm = rol.trim().toUpperCase(Locale.ROOT);
            if (!ROLES_VALIDOS.contains(rolNorm)) {
                throw new IllegalArgumentException("Rol no válido. Valores permitidos: ADMIN, BIBLIOTECARIO.");
            }
        }
        try {
            return usuarioDAO.listar(soloActivos, filtro, rolNorm);
        } catch (SQLException ex) {
            throw new Exception("Error al consultar usuarios: " + sanitizarMensaje(ex.getMessage(), null), ex);
        }
    }

    public Usuario buscarPorId(SesionUsuario sesion, int idUsuario) throws Exception {
        validarAdmin(sesion);
        if (idUsuario <= 0) {
            throw new IllegalArgumentException("Seleccione un usuario válido.");
        }
        try {
            return usuarioDAO.buscarPorId(idUsuario);
        } catch (SQLException ex) {
            throw new Exception("Error al consultar el usuario: " + sanitizarMensaje(ex.getMessage(), null), ex);
        }
    }

    public int registrar(SesionUsuario sesion, String username, String nombres, String apellidos,
            String rol, String password) throws Exception {
        validarAdmin(sesion);
        Usuario usuario = validarYConstruir(0, username, nombres, apellidos, rol);
        String pass = validarPasswordObligatoria(password);
        String hash = AutenticacionNegocio.calcularSha256(pass);
        usuario.setPasswordHash(hash);
        usuario.setActivo(true);

        try {
            if (usuarioDAO.existeUsername(usuario.getUsername(), 0)) {
                throw new IllegalArgumentException(
                        "Ya existe un usuario registrado con el nombre de usuario " + usuario.getUsername() + ".");
            }
            return usuarioDAO.insertar(usuario);
        } catch (SQLException ex) {
            throw new Exception("No se pudo registrar el usuario: " + traducirErrorSql(ex, hash), ex);
        }
    }

    public boolean actualizar(SesionUsuario sesion, int idUsuario, String username, String nombres,
            String apellidos, String rol, String password) throws Exception {
        validarAdmin(sesion);
        if (idUsuario <= 0) {
            throw new IllegalArgumentException("Seleccione un usuario válido para modificar.");
        }
        Usuario usuario = validarYConstruir(idUsuario, username, nombres, apellidos, rol);

        boolean actualizarPassword = false;
        String hash = null;
        if (password != null && !password.isBlank()) {
            validarLongitudMinimaPassword(password);
            hash = AutenticacionNegocio.calcularSha256(password);
            usuario.setPasswordHash(hash);
            actualizarPassword = true;
        }

        try {
            Usuario actual = usuarioDAO.buscarPorId(idUsuario);
            if (actual == null) {
                throw new IllegalArgumentException("El usuario seleccionado no existe.");
            }
            if (usuarioDAO.existeUsername(usuario.getUsername(), idUsuario)) {
                throw new IllegalArgumentException(
                        "Ya existe otro usuario registrado con el nombre de usuario " + usuario.getUsername() + ".");
            }
            if (actual.isActivo() && ROL_ADMIN.equals(actual.getRol()) && !ROL_ADMIN.equals(usuario.getRol())) {
                if (usuarioDAO.contarAdminsActivos(idUsuario) == 0) {
                    throw new IllegalArgumentException(
                            "No se puede cambiar el rol del último administrador activo.");
                }
            }
            return usuarioDAO.actualizar(usuario, actualizarPassword);
        } catch (SQLException ex) {
            throw new Exception("No se pudo actualizar el usuario: " + traducirErrorSql(ex, hash), ex);
        }
    }

    public boolean cambiarEstadoActivo(SesionUsuario sesion, int idUsuario, boolean activo) throws Exception {
        validarAdmin(sesion);
        if (idUsuario <= 0) {
            throw new IllegalArgumentException("Seleccione un usuario válido.");
        }
        if (!activo && sesion.getId() == idUsuario) {
            throw new IllegalArgumentException("No puede dar de baja su propia cuenta en sesión.");
        }
        try {
            Usuario actual = usuarioDAO.buscarPorId(idUsuario);
            if (actual == null) {
                throw new IllegalArgumentException("El usuario seleccionado no existe.");
            }
            if (!activo && ROL_ADMIN.equals(actual.getRol()) && actual.isActivo()) {
                if (usuarioDAO.contarAdminsActivos(idUsuario) == 0) {
                    throw new IllegalArgumentException(
                            "No se puede dar de baja al último administrador activo.");
                }
            }
            return usuarioDAO.cambiarEstadoActivo(idUsuario, activo);
        } catch (SQLException ex) {
            throw new Exception("No se pudo cambiar el estado del usuario: "
                    + sanitizarMensaje(ex.getMessage(), null), ex);
        }
    }

    private void validarAdmin(SesionUsuario sesion) {
        if (sesion == null || !sesion.esAdmin()) {
            throw new IllegalArgumentException("Esta operación está permitida únicamente para administradores.");
        }
    }

    private Usuario validarYConstruir(int idUsuario, String username, String nombres,
            String apellidos, String rol) {
        String user = username == null ? "" : username.trim();
        if (user.isEmpty()) {
            throw new IllegalArgumentException("El nombre de usuario es obligatorio.");
        }
        if (!PATRON_USERNAME.matcher(user).matches()) {
            throw new IllegalArgumentException(
                    "El usuario debe tener entre 3 y 40 caracteres (letras, números, punto, guión o guión bajo).");
        }

        String nom = nombres == null ? "" : nombres.trim();
        if (nom.isEmpty()) {
            throw new IllegalArgumentException("Los nombres son obligatorios.");
        }
        if (nom.length() > 80) {
            throw new IllegalArgumentException("Los nombres no pueden exceder los 80 caracteres.");
        }

        String ape = apellidos == null ? "" : apellidos.trim();
        if (ape.isEmpty()) {
            throw new IllegalArgumentException("Los apellidos son obligatorios.");
        }
        if (ape.length() > 80) {
            throw new IllegalArgumentException("Los apellidos no pueden exceder los 80 caracteres.");
        }

        String rolNorm = rol == null ? "" : rol.trim().toUpperCase(Locale.ROOT);
        if (!ROLES_VALIDOS.contains(rolNorm)) {
            throw new IllegalArgumentException("Rol no válido. Valores permitidos: ADMIN, BIBLIOTECARIO.");
        }

        Usuario u = new Usuario();
        u.setIdUsuario(idUsuario);
        u.setUsername(user);
        u.setNombres(nom);
        u.setApellidos(ape);
        u.setRol(rolNorm);
        return u;
    }

    private String validarPasswordObligatoria(String password) {
        if (password == null || password.isBlank()) {
            throw new IllegalArgumentException("La contraseña es obligatoria.");
        }
        validarLongitudMinimaPassword(password);
        return password;
    }

    private void validarLongitudMinimaPassword(String password) {
        if (password.length() < LONGITUD_MIN_PASSWORD) {
            throw new IllegalArgumentException(
                    "La contraseña debe tener al menos " + LONGITUD_MIN_PASSWORD + " caracteres.");
        }
    }

    private String traducirErrorSql(SQLException ex, String hashOculto) {
        if ("23505".equals(ex.getSQLState())) {
            return "Ya existe un usuario registrado con ese nombre de usuario.";
        }
        return sanitizarMensaje(ex.getMessage(), hashOculto);
    }

    private String sanitizarMensaje(String mensaje, String hashOculto) {
        if (mensaje == null || mensaje.isBlank()) {
            return "Error inesperado en la base de datos.";
        }
        String limpio = mensaje;
        if (hashOculto != null && !hashOculto.isEmpty()) {
            limpio = limpio.replace(hashOculto, "[oculto]");
        }
        return limpio;
    }
}
