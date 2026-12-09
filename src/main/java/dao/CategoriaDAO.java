package dao;

import conexion.ConexionPostgres;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import modelo.Categoria;

public class CategoriaDAO {

    public List<Categoria> listar(boolean soloActivas, String filtroNombre) throws SQLException {
        StringBuilder sql = new StringBuilder(
                "SELECT id_categoria, nombre, descripcion, activo FROM categoria WHERE 1=1"
        );
        List<Object> params = new ArrayList<>();

        if (soloActivas) {
            sql.append(" AND activo = TRUE");
        }
        if (filtroNombre != null && !filtroNombre.trim().isEmpty()) {
            sql.append(" AND nombre ILIKE ?");
            params.add("%" + filtroNombre.trim() + "%");
        }
        sql.append(" ORDER BY id_categoria ASC");

        List<Categoria> lista = new ArrayList<>();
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

    public int insertar(Categoria c) throws SQLException {
        String sql = "INSERT INTO categoria (nombre, descripcion, activo) VALUES (?, ?, TRUE) RETURNING id_categoria";
        Connection con = ConexionPostgres.getInstancia().getConexion();
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, c.getNombre());
            ps.setString(2, c.getDescripcion());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        }
        throw new SQLException("No se obtuvo id_categoria generado tras la inserción.");
    }

    public boolean actualizar(Categoria c) throws SQLException {
        String sql = "UPDATE categoria SET nombre = ?, descripcion = ?, activo = ? WHERE id_categoria = ?";
        Connection con = ConexionPostgres.getInstancia().getConexion();
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, c.getNombre());
            ps.setString(2, c.getDescripcion());
            ps.setBoolean(3, c.isActivo());
            ps.setInt(4, c.getIdCategoria());
            return ps.executeUpdate() > 0;
        }
    }

    public boolean cambiarEstado(int idCategoria, boolean activo) throws SQLException {
        String sql = "UPDATE categoria SET activo = ? WHERE id_categoria = ?";
        Connection con = ConexionPostgres.getInstancia().getConexion();
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setBoolean(1, activo);
            ps.setInt(2, idCategoria);
            return ps.executeUpdate() > 0;
        }
    }

    private Categoria mapear(ResultSet rs) throws SQLException {
        return new Categoria(
                rs.getInt("id_categoria"),
                rs.getString("nombre"),
                rs.getString("descripcion"),
                rs.getBoolean("activo")
        );
    }
}
