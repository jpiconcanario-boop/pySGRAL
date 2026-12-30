package dao;

import conexion.ConexionPostgres;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import modelo.Editorial;

public class EditorialDAO {

    public List<Editorial> listar(boolean soloActivas, String filtroNombre, String filtroPais) throws SQLException {
        StringBuilder sql = new StringBuilder(
                "SELECT id_editorial, nombre, pais, activo FROM editorial WHERE 1=1"
        );
        List<Object> params = new ArrayList<>();

        if (soloActivas) {
            sql.append(" AND activo = TRUE");
        }
        if (filtroNombre != null && !filtroNombre.trim().isEmpty()) {
            sql.append(" AND nombre ILIKE ?");
            params.add("%" + filtroNombre.trim() + "%");
        }
        if (filtroPais != null && !filtroPais.trim().isEmpty()) {
            sql.append(" AND pais ILIKE ?");
            params.add("%" + filtroPais.trim() + "%");
        }
        sql.append(" ORDER BY id_editorial ASC");

        List<Editorial> lista = new ArrayList<>();
        Connection con = ConexionPostgres.getInstancia().getConexion();
        try (PreparedStatement ps = con.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(mapear(rs));
                }
            }
        }
        return lista;
    }

    public int insertar(Editorial e) throws SQLException {
        String sql = "INSERT INTO editorial (nombre, pais, activo) VALUES (?, ?, TRUE) RETURNING id_editorial";
        Connection con = ConexionPostgres.getInstancia().getConexion();
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, e.getNombre());
            ps.setString(2, e.getPais());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        }
        throw new SQLException("No se obtuvo id_editorial generado tras la inserción.");
    }

    public boolean actualizar(Editorial e) throws SQLException {
        String sql = "UPDATE editorial SET nombre = ?, pais = ?, activo = ? WHERE id_editorial = ?";
        Connection con = ConexionPostgres.getInstancia().getConexion();
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, e.getNombre());
            ps.setString(2, e.getPais());
            ps.setBoolean(3, e.isActivo());
            ps.setInt(4, e.getIdEditorial());
            return ps.executeUpdate() > 0;
        }
    }

    public boolean cambiarEstado(int idEditorial, boolean activo) throws SQLException {
        String sql = "UPDATE editorial SET activo = ? WHERE id_editorial = ?";
        Connection con = ConexionPostgres.getInstancia().getConexion();
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setBoolean(1, activo);
            ps.setInt(2, idEditorial);
            return ps.executeUpdate() > 0;
        }
    }

    private Editorial mapear(ResultSet rs) throws SQLException {
        return new Editorial(
                rs.getInt("id_editorial"),
                rs.getString("nombre"),
                rs.getString("pais"),
                rs.getBoolean("activo")
        );
    }
}
