package dao;

import conexion.ConexionPostgres;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import modelo.Usuario;

public class UsuarioDAO {

    private static final String COLUMNAS_LECTURA =
            "id_usuario, username, nombres, apellidos, rol, activo, fecha_creacion";

    public List<Usuario> listar(boolean soloActivos, String filtro, String rol) throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT ").append(COLUMNAS_LECTURA)
                .append(" FROM usuario WHERE 1=1");
        List<Object> params = new ArrayList<>();

        if (soloActivos) {
            sql.append(" AND activo = TRUE");
        }
        if (filtro != null && !filtro.trim().isEmpty()) {
            sql.append(" AND (username ILIKE ? OR nombres ILIKE ? OR apellidos ILIKE ?)");
            String patron = "%" + filtro.trim() + "%";
            params.add(patron);
            params.add(patron);
            params.add(patron);
        }
        if (rol != null && !rol.trim().isEmpty()) {
            sql.append(" AND rol = ?");
            params.add(rol.trim().toUpperCase());
        }
        sql.append(" ORDER BY id_usuario ASC");

        List<Usuario> lista = new ArrayList<>();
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

    public Usuario buscarPorId(int idUsuario) throws SQLException {
        String sql = "SELECT " + COLUMNAS_LECTURA + " FROM usuario WHERE id_usuario = ?";
        Connection con = ConexionPostgres.getInstancia().getConexion();
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, idUsuario);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapear(rs);
                }
            }
        }
        return null;
    }

    public boolean existeUsername(String username, int idExcluir) throws SQLException {
        String sql = "SELECT 1 FROM usuario WHERE LOWER(username) = LOWER(?) AND id_usuario <> ?";
        Connection con = ConexionPostgres.getInstancia().getConexion();
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, username);
            ps.setInt(2, idExcluir);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public int contarAdminsActivos(int idExcluir) throws SQLException {
        String sql = "SELECT COUNT(*) FROM usuario WHERE rol = 'ADMIN' AND activo = TRUE AND id_usuario <> ?";
        Connection con = ConexionPostgres.getInstancia().getConexion();
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, idExcluir);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    public int insertar(Usuario u) throws SQLException {
        String sql = "INSERT INTO usuario (username, password_hash, nombres, apellidos, rol, activo) "
                + "VALUES (?, ?, ?, ?, ?, TRUE) RETURNING id_usuario";
        Connection con = ConexionPostgres.getInstancia().getConexion();
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, u.getUsername());
            ps.setString(2, u.getPasswordHash());
            ps.setString(3, u.getNombres());
            ps.setString(4, u.getApellidos());
            ps.setString(5, u.getRol());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        }
        throw new SQLException("No se obtuvo id_usuario generado tras la inserción.");
    }

    public boolean actualizar(Usuario u, boolean actualizarPassword) throws SQLException {
        String sql = actualizarPassword
                ? "UPDATE usuario SET username = ?, nombres = ?, apellidos = ?, rol = ?, "
                        + "password_hash = ? WHERE id_usuario = ?"
                : "UPDATE usuario SET username = ?, nombres = ?, apellidos = ?, rol = ? "
                        + "WHERE id_usuario = ?";
        Connection con = ConexionPostgres.getInstancia().getConexion();
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, u.getUsername());
            ps.setString(2, u.getNombres());
            ps.setString(3, u.getApellidos());
            ps.setString(4, u.getRol());
            if (actualizarPassword) {
                ps.setString(5, u.getPasswordHash());
                ps.setInt(6, u.getIdUsuario());
            } else {
                ps.setInt(5, u.getIdUsuario());
            }
            return ps.executeUpdate() > 0;
        }
    }

    public boolean cambiarEstadoActivo(int idUsuario, boolean activo) throws SQLException {
        String sql = "UPDATE usuario SET activo = ? WHERE id_usuario = ?";
        Connection con = ConexionPostgres.getInstancia().getConexion();
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setBoolean(1, activo);
            ps.setInt(2, idUsuario);
            return ps.executeUpdate() > 0;
        }
    }

    private Usuario mapear(ResultSet rs) throws SQLException {
        Timestamp ts = rs.getTimestamp("fecha_creacion");
        return new Usuario(
                rs.getInt("id_usuario"),
                rs.getString("username"),
                null,
                rs.getString("nombres"),
                rs.getString("apellidos"),
                rs.getString("rol"),
                rs.getBoolean("activo"),
                ts != null ? ts.toLocalDateTime() : null
        );
    }
}
