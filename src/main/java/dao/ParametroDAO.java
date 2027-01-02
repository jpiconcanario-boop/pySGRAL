package dao;

import conexion.ConexionPostgres;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import modelo.ParametroSistema;

public class ParametroDAO {

    private static final String COLUMNAS =
            "id_parametro, clave, valor, tipo_dato, descripcion, fecha_actualizacion";

    public List<ParametroSistema> listar() throws SQLException {
        String sql = "SELECT " + COLUMNAS + " FROM parametro_sistema ORDER BY clave ASC";
        List<ParametroSistema> lista = new ArrayList<>();
        Connection con = ConexionPostgres.getInstancia().getConexion();
        try (PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                lista.add(mapear(rs));
            }
        }
        return lista;
    }

    public ParametroSistema buscarPorClave(String clave) throws SQLException {
        String sql = "SELECT " + COLUMNAS + " FROM parametro_sistema WHERE clave = ?";
        Connection con = ConexionPostgres.getInstancia().getConexion();
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, clave);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapear(rs);
                }
            }
        }
        return null;
    }

    public ParametroSistema buscarPorId(int idParametro) throws SQLException {
        String sql = "SELECT " + COLUMNAS + " FROM parametro_sistema WHERE id_parametro = ?";
        Connection con = ConexionPostgres.getInstancia().getConexion();
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, idParametro);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapear(rs);
                }
            }
        }
        return null;
    }

    public boolean actualizarValor(String clave, String nuevoValor) throws SQLException {
        String sql = "UPDATE parametro_sistema SET valor = ?, fecha_actualizacion = CURRENT_TIMESTAMP "
                + "WHERE clave = ?";
        Connection con = ConexionPostgres.getInstancia().getConexion();
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, nuevoValor);
            ps.setString(2, clave);
            return ps.executeUpdate() > 0;
        }
    }

    private ParametroSistema mapear(ResultSet rs) throws SQLException {
        Timestamp ts = rs.getTimestamp("fecha_actualizacion");
        return new ParametroSistema(
                rs.getInt("id_parametro"),
                rs.getString("clave"),
                rs.getString("valor"),
                rs.getString("tipo_dato"),
                rs.getString("descripcion"),
                ts != null ? ts.toLocalDateTime() : null
        );
    }
}
