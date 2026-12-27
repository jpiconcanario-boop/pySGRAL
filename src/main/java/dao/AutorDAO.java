package dao;

import conexion.ConexionPostgres;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import modelo.Autor;

public class AutorDAO {

    public List<Autor> listar(boolean soloActivos, String filtroNombre, String filtroNacionalidad) throws SQLException {
        StringBuilder sql = new StringBuilder(
                "SELECT id_autor, nombres, apellidos, nacionalidad, activo FROM autor WHERE 1=1"
        );
        List<Object> params = new ArrayList<>();

        if (soloActivos) {
            sql.append(" AND activo = TRUE");
        }
        if (filtroNombre != null && !filtroNombre.trim().isEmpty()) {
            sql.append(" AND (nombres ILIKE ? OR apellidos ILIKE ? OR (nombres || ' ' || apellidos) ILIKE ? OR (apellidos || ' ' || nombres) ILIKE ? OR (apellidos || ', ' || nombres) ILIKE ?)");
            String patron = "%" + filtroNombre.trim() + "%";
            params.add(patron);
            params.add(patron);
            params.add(patron);
            params.add(patron);
            params.add(patron);
        }
        if (filtroNacionalidad != null && !filtroNacionalidad.trim().isEmpty()) {
            sql.append(" AND nacionalidad ILIKE ?");
            params.add("%" + filtroNacionalidad.trim() + "%");
        }
        sql.append(" ORDER BY id_autor ASC");

        List<Autor> lista = new ArrayList<>();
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

    public int insertar(Autor a) throws SQLException {
        String sql = "INSERT INTO autor (nombres, apellidos, nacionalidad, activo) VALUES (?, ?, ?, TRUE) RETURNING id_autor";
        Connection con = ConexionPostgres.getInstancia().getConexion();
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, a.getNombres());
            ps.setString(2, a.getApellidos());
            ps.setString(3, a.getNacionalidad());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        }
        throw new SQLException("No se obtuvo id_autor generado tras la inserción.");
    }

    public boolean actualizar(Autor a) throws SQLException {
        String sql = "UPDATE autor SET nombres = ?, apellidos = ?, nacionalidad = ?, activo = ? WHERE id_autor = ?";
        Connection con = ConexionPostgres.getInstancia().getConexion();
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, a.getNombres());
            ps.setString(2, a.getApellidos());
            ps.setString(3, a.getNacionalidad());
            ps.setBoolean(4, a.isActivo());
            ps.setInt(5, a.getIdAutor());
            return ps.executeUpdate() > 0;
        }
    }

    public boolean cambiarEstado(int idAutor, boolean activo) throws SQLException {
        String sql = "UPDATE autor SET activo = ? WHERE id_autor = ?";
        Connection con = ConexionPostgres.getInstancia().getConexion();
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setBoolean(1, activo);
            ps.setInt(2, idAutor);
            return ps.executeUpdate() > 0;
        }
    }

    private Autor mapear(ResultSet rs) throws SQLException {
        return new Autor(
                rs.getInt("id_autor"),
                rs.getString("nombres"),
                rs.getString("apellidos"),
                rs.getString("nacionalidad"),
                rs.getBoolean("activo")
        );
    }
}
