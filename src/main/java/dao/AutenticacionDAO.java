package dao;

import conexion.ConexionPostgres;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import modelo.SesionUsuario;

public class AutenticacionDAO {

    public SesionUsuario autenticarPersonal(String username, String passwordHash) throws SQLException {
        String sql = "SELECT id_usuario, username, nombres, apellidos, rol "
                + "FROM usuario WHERE username = ? AND password_hash = ? AND activo = TRUE";
        Connection con = ConexionPostgres.getInstancia().getConexion();
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, username);
            ps.setString(2, passwordHash);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    String nombre = rs.getString("nombres") + " " + rs.getString("apellidos");
                    return new SesionUsuario(
                            rs.getInt("id_usuario"),
                            rs.getString("username"),
                            nombre.trim(),
                            rs.getString("rol"),
                            null
                    );
                }
            }
        }
        return null;
    }

    public SesionUsuario autenticarLector(String codigoODni, String passwordHash) throws SQLException {
        String sql = "SELECT id_lector, codigo_lector, nombres, apellidos, estado "
                + "FROM lector WHERE (codigo_lector = ? OR dni = ?) AND password_acceso = ? AND activo = TRUE";
        Connection con = ConexionPostgres.getInstancia().getConexion();
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, codigoODni);
            ps.setString(2, codigoODni);
            ps.setString(3, passwordHash);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    String nombre = rs.getString("nombres") + " " + rs.getString("apellidos");
                    return new SesionUsuario(
                            rs.getInt("id_lector"),
                            rs.getString("codigo_lector"),
                            nombre.trim(),
                            "LECTOR",
                            rs.getString("estado")
                    );
                }
            }
        }
        return null;
    }
}
