package negocio;

import dao.SistemaDAO;
import java.sql.SQLException;

public class SistemaNegocio {

    private final SistemaDAO sistemaDAO = new SistemaDAO();

    public String verificarConexion() throws Exception {
        try {
            return sistemaDAO.obtenerDiagnosticoBd();
        } catch (SQLException ex) {
            throw new Exception("No se pudo conectar con PostgreSQL (bdsgral): " + ex.getMessage(), ex);
        }
    }
}
