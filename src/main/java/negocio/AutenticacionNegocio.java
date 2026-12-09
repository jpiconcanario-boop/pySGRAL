package negocio;

import dao.AutenticacionDAO;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.sql.SQLException;
import modelo.SesionUsuario;

public class AutenticacionNegocio {

    private final AutenticacionDAO dao = new AutenticacionDAO();

    public SesionUsuario iniciarSesion(boolean esLector, String identificador, String clave) throws Exception {
        String id = identificador == null ? "" : identificador.trim();
        String pass = clave == null ? "" : clave;

        if (id.isEmpty()) {
            throw new IllegalArgumentException(esLector
                    ? "Ingrese su código de lector o DNI."
                    : "Ingrese su nombre de usuario.");
        }
        if (pass.isEmpty()) {
            throw new IllegalArgumentException("Ingrese su contraseña.");
        }

        String hash = calcularSha256(pass);

        try {
            SesionUsuario sesion = esLector
                    ? dao.autenticarLector(id, hash)
                    : dao.autenticarPersonal(id, hash);

            if (sesion == null) {
                throw new IllegalArgumentException("Credenciales incorrectas o cuenta inactiva.");
            }
            if (sesion.esLector() && "SUSPENDIDO".equalsIgnoreCase(sesion.getEstadoLector())) {
                throw new IllegalArgumentException("Su cuenta de lector se encuentra suspendida.");
            }
            return sesion;
        } catch (SQLException ex) {
            throw new Exception("No se pudo verificar el acceso en la base de datos: " + ex.getMessage(), ex);
        }
    }

    public static String calcularSha256(String texto) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(texto.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder(digest.length * 2);
            for (byte b : digest) {
                hex.append(String.format("%02x", b));
            }
            return hex.toString();
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("Algoritmo SHA-256 no disponible.", ex);
        }
    }
}
