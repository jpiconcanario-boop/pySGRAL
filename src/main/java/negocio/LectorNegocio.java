package negocio;

import dao.LectorDAO;
import java.sql.SQLException;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;
import modelo.Lector;

public class LectorNegocio {

    public static final String ESTADO_HABILITADO = "HABILITADO";
    public static final String ESTADO_MOROSO = "MOROSO";
    public static final String ESTADO_SUSPENDIDO = "SUSPENDIDO";

    private static final Set<String> ESTADOS_VALIDOS = Set.of(
            ESTADO_HABILITADO, ESTADO_MOROSO, ESTADO_SUSPENDIDO
    );
    private static final Pattern PATRON_DNI = Pattern.compile("^\\d{8}$");
    private static final Pattern PATRON_CORREO = Pattern.compile("^[a-z0-9._%+-]+@([a-z0-9-]+\\.)+[a-z]{2,}$");
    private static final int LONGITUD_MIN_PASSWORD = 6;
    private static final int MAX_INTENTOS_CODIGO = 5;

    private final LectorDAO lectorDAO;

    public LectorNegocio() {
        this(new LectorDAO());
    }

    public LectorNegocio(LectorDAO lectorDAO) {
        if (lectorDAO == null) {
            throw new IllegalArgumentException("El DAO de lector no puede ser nulo.");
        }
        this.lectorDAO = lectorDAO;
    }

    public List<Lector> listar(boolean soloActivos) throws Exception {
        try {
            return lectorDAO.listar(soloActivos);
        } catch (SQLException ex) {
            throw new Exception("Error al consultar lectores: " + sanitizarMensaje(ex.getMessage(), null), ex);
        }
    }

    public List<Lector> buscar(String criterio, boolean soloActivos) throws Exception {
        try {
            return lectorDAO.buscar(criterio, soloActivos);
        } catch (SQLException ex) {
            throw new Exception("Error al buscar lectores: " + sanitizarMensaje(ex.getMessage(), null), ex);
        }
    }

    public int registrar(String dni, String nombres, String apellidos, String correo,
            String telefono, String direccion, String password) throws Exception {
        Lector lector = validarYConstruir(0, dni, nombres, apellidos, correo, telefono, direccion,
                ESTADO_HABILITADO);
        String passValida = validarPasswordObligatoria(password);
        String hash = AutenticacionNegocio.calcularSha256(passValida);
        lector.setPasswordAcceso(hash);
        lector.setActivo(true);

        try {
            validarUnicidad(lector.getDni(), lector.getCorreo(), 0);

            for (int intento = 1; intento <= MAX_INTENTOS_CODIGO; intento++) {
                int siguiente = lectorDAO.obtenerSiguienteNumeroCodigo();
                String codigo = formatearCodigo(siguiente);
                if (lectorDAO.existeCodigo(codigo, 0)) {
                    if (intento == MAX_INTENTOS_CODIGO) {
                        throw new Exception("No se pudo generar un código de lector único tras varios intentos.");
                    }
                    continue;
                }
                lector.setCodigoLector(codigo);
                try {
                    return lectorDAO.insertar(lector);
                } catch (SQLException ex) {
                    if (esErrorCodigoDuplicado(ex) && intento < MAX_INTENTOS_CODIGO) {
                        continue;
                    }
                    throw ex;
                }
            }
            throw new Exception("No se pudo generar un código de lector único tras varios intentos.");
        } catch (SQLException ex) {
            throw new Exception("No se pudo registrar el lector: " + traducirErrorSql(ex, hash), ex);
        }
    }

    public boolean editar(int idLector, String dni, String nombres, String apellidos, String correo,
            String telefono, String direccion, String password, String estado) throws Exception {
        if (idLector <= 0) {
            throw new IllegalArgumentException("Seleccione un lector válido para modificar.");
        }

        Lector lector = validarYConstruir(idLector, dni, nombres, apellidos, correo, telefono, direccion, estado);
        boolean actualizarPassword = false;
        String hash = null;
        if (password != null && !password.isBlank()) {
            validarLongitudMinimaPassword(password);
            hash = AutenticacionNegocio.calcularSha256(password);
            lector.setPasswordAcceso(hash);
            actualizarPassword = true;
        }

        try {
            validarUnicidad(lector.getDni(), lector.getCorreo(), idLector);
            return lectorDAO.actualizar(lector, actualizarPassword);
        } catch (SQLException ex) {
            throw new Exception("No se pudo actualizar el lector: " + traducirErrorSql(ex, hash), ex);
        }
    }

    public boolean darDeBaja(int idLector) throws Exception {
        if (idLector <= 0) {
            throw new IllegalArgumentException("Seleccione un lector válido.");
        }
        try {
            return lectorDAO.darDeBaja(idLector);
        } catch (SQLException ex) {
            throw new Exception("No se pudo dar de baja al lector: " + sanitizarMensaje(ex.getMessage(), null), ex);
        }
    }

    public boolean reactivar(int idLector) throws Exception {
        if (idLector <= 0) {
            throw new IllegalArgumentException("Seleccione un lector válido.");
        }
        try {
            return lectorDAO.reactivar(idLector);
        } catch (SQLException ex) {
            throw new Exception("No se pudo reactivar al lector: " + sanitizarMensaje(ex.getMessage(), null), ex);
        }
    }

    private void validarUnicidad(String dni, String correo, int idExcluir) throws SQLException {
        if (lectorDAO.existeDni(dni, idExcluir)) {
            throw new IllegalArgumentException("Ya existe un lector registrado con el DNI " + dni + ".");
        }
        if (correo != null && lectorDAO.existeCorreo(correo, idExcluir)) {
            throw new IllegalArgumentException("Ya existe un lector registrado con ese correo electrónico.");
        }
    }

    private Lector validarYConstruir(int idLector, String dni, String nombres, String apellidos,
            String correo, String telefono, String direccion, String estado) {
        String dniLimpio = dni == null ? "" : dni.trim();
        if (dniLimpio.isEmpty()) {
            throw new IllegalArgumentException("El DNI del lector es obligatorio.");
        }
        if (!PATRON_DNI.matcher(dniLimpio).matches()) {
            throw new IllegalArgumentException("El DNI debe tener exactamente 8 dígitos numéricos.");
        }

        String nom = nombres == null ? "" : nombres.trim();
        if (nom.isEmpty()) {
            throw new IllegalArgumentException("Los nombres del lector son obligatorios.");
        }
        if (nom.length() > 80) {
            throw new IllegalArgumentException("Los nombres no pueden exceder los 80 caracteres.");
        }

        String ape = apellidos == null ? "" : apellidos.trim();
        if (ape.isEmpty()) {
            throw new IllegalArgumentException("Los apellidos del lector son obligatorios.");
        }
        if (ape.length() > 80) {
            throw new IllegalArgumentException("Los apellidos no pueden exceder los 80 caracteres.");
        }

        String correoLimpio = correo == null ? "" : correo.trim().toLowerCase(Locale.ROOT);
        if (!correoLimpio.isEmpty()) {
            if (correoLimpio.length() > 100) {
                throw new IllegalArgumentException("El correo electrónico no puede exceder los 100 caracteres.");
            }
            if (!PATRON_CORREO.matcher(correoLimpio).matches()) {
                throw new IllegalArgumentException("El correo electrónico no tiene un formato válido (ejemplo: usuario@dominio.com).");
            }
        }

        String telLimpio = telefono == null ? "" : telefono.trim();
        if (telLimpio.length() > 15) {
            throw new IllegalArgumentException("El teléfono no puede exceder los 15 caracteres.");
        }

        String dirLimpia = direccion == null ? "" : direccion.trim();
        if (dirLimpia.length() > 150) {
            throw new IllegalArgumentException("La dirección no puede exceder los 150 caracteres.");
        }

        String estadoLimpio = estado == null ? "" : estado.trim().toUpperCase(Locale.ROOT);
        if (!ESTADOS_VALIDOS.contains(estadoLimpio)) {
            throw new IllegalArgumentException("Estado no válido. Valores permitidos: HABILITADO, MOROSO, SUSPENDIDO.");
        }

        Lector lector = new Lector();
        lector.setIdLector(idLector);
        lector.setDni(dniLimpio);
        lector.setNombres(nom);
        lector.setApellidos(ape);
        lector.setCorreo(correoLimpio.isEmpty() ? null : correoLimpio);
        lector.setTelefono(telLimpio.isEmpty() ? null : telLimpio);
        lector.setDireccion(dirLimpia.isEmpty() ? null : dirLimpia);
        lector.setEstado(estadoLimpio);
        return lector;
    }

    private String validarPasswordObligatoria(String password) {
        if (password == null || password.isBlank()) {
            throw new IllegalArgumentException("La contraseña de acceso es obligatoria.");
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

    private String formatearCodigo(int numero) {
        if (numero < 1) {
            throw new IllegalStateException("Número de secuencia inválido para código de lector.");
        }
        String codigo = String.format("LEC-%03d", numero);
        if (codigo.length() > 15) {
            throw new IllegalStateException("El código generado excede la longitud máxima permitida.");
        }
        return codigo;
    }

    private boolean esErrorDuplicado(SQLException ex) {
        return "23505".equals(ex.getSQLState());
    }

    private boolean esErrorCodigoDuplicado(SQLException ex) {
        if (!esErrorDuplicado(ex)) {
            return false;
        }
        String msg = ex.getMessage() == null ? "" : ex.getMessage().toLowerCase(Locale.ROOT);
        return msg.contains("codigo_lector");
    }

    private String traducirErrorSql(SQLException ex, String hashOculto) {
        if (esErrorDuplicado(ex)) {
            String msg = ex.getMessage() == null ? "" : ex.getMessage().toLowerCase(Locale.ROOT);
            if (msg.contains("codigo_lector")) {
                return "Ya existe un lector registrado con ese código.";
            }
            if (msg.contains("dni")) {
                return "Ya existe un lector registrado con ese DNI.";
            }
            if (msg.contains("correo")) {
                return "Ya existe un lector registrado con ese correo electrónico.";
            }
            return "Ya existe un lector registrado con datos únicos duplicados.";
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
