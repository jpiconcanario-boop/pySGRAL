package dao;

import conexion.ConexionPostgres;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class SistemaDAO {

    public String obtenerDiagnosticoBd() throws SQLException {
        ConexionPostgres cfg = ConexionPostgres.getInstancia();
        Connection con = cfg.getConexion();
        try (PreparedStatement ps = con.prepareStatement("SELECT current_database(), version()");
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                String db = rs.getString(1);
                String ver = rs.getString(2);
                String shortVer = ver != null && ver.contains(",") ? ver.substring(0, ver.indexOf(",")) : ver;
                return "Conectado a " + db + " (" + shortVer + ")";
            }
            return "Conectado a " + cfg.getUrlDestino();
        }
    }
}
