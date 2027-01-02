package dao;

import conexion.ConexionPostgres;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import modelo.Lector;

public class LectorDAO {

    private static final String COLUMNAS_LECTURA =
            "id_lector, codigo_lector, dni, nombres, apellidos, correo, telefono, direccion, estado, activo, fecha_registro";

    public List<Lector> listar(boolean soloActivos) throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT ").append(COLUMNAS_LECTURA).append(" FROM lector");
        if (soloActivos) {
            sql.append(" WHERE activo = TRUE");
        }
        sql.append(" ORDER BY id_lector ASC");

        List<Lector> lista = new ArrayList<>();
        Connection con = ConexionPostgres.getInstancia().getConexion();
        try (PreparedStatement ps = con.prepareStatement(sql.toString());
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                lista.add(mapear(rs));
            }
        }
        return lista;
    }

    public List<Lector> buscar(String criterio, boolean soloActivos) throws SQLException {
        String texto = criterio == null ? "" : criterio.trim();
        if (texto.isEmpty()) {
            return listar(soloActivos);
        }

        StringBuilder sql = new StringBuilder("SELECT ").append(COLUMNAS_LECTURA)
                .append(" FROM lector WHERE (codigo_lector ILIKE ? OR dni ILIKE ? OR apellidos ILIKE ?)");
        if (soloActivos) {
            sql.append(" AND activo = TRUE");
        }
        sql.append(" ORDER BY id_lector ASC");

        String patron = "%" + texto + "%";
        List<Lector> lista = new ArrayList<>();
        Connection con = ConexionPostgres.getInstancia().getConexion();
        try (PreparedStatement ps = con.prepareStatement(sql.toString())) {
            ps.setString(1, patron);
            ps.setString(2, patron);
            ps.setString(3, patron);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(mapear(rs));
                }
            }
        }
        return lista;
    }

    public Lector buscarPorId(int idLector) throws SQLException {
        String sql = "SELECT " + COLUMNAS_LECTURA + " FROM lector WHERE id_lector = ?";
        Connection con = ConexionPostgres.getInstancia().getConexion();
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, idLector);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapear(rs);
                }
            }
        }
        return null;
    }

    public int obtenerSiguienteNumeroCodigo() throws SQLException {
        String sql = "SELECT COALESCE(MAX(CAST(SUBSTRING(codigo_lector FROM 5) AS INTEGER)), 0) + 1 "
                + "FROM lector WHERE codigo_lector ~ '^LEC-[0-9]+$'";
        Connection con = ConexionPostgres.getInstancia().getConexion();
        try (PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                return rs.getInt(1);
            }
        }
        return 1;
    }

    public int insertar(Lector l) throws SQLException {
        String sql = "INSERT INTO lector (codigo_lector, dni, nombres, apellidos, correo, telefono, direccion, "
                + "password_acceso, estado, activo) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, TRUE) RETURNING id_lector";
        Connection con = ConexionPostgres.getInstancia().getConexion();
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, l.getCodigoLector());
            ps.setString(2, l.getDni());
            ps.setString(3, l.getNombres());
            ps.setString(4, l.getApellidos());
            ps.setString(5, l.getCorreo());
            ps.setString(6, l.getTelefono());
            ps.setString(7, l.getDireccion());
            ps.setString(8, l.getPasswordAcceso());
            ps.setString(9, l.getEstado());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        }
        throw new SQLException("No se obtuvo id_lector generado tras la inserción.");
    }

    public boolean actualizar(Lector l, boolean actualizarPassword) throws SQLException {
        String sql = actualizarPassword
                ? "UPDATE lector SET dni = ?, nombres = ?, apellidos = ?, correo = ?, telefono = ?, "
                        + "direccion = ?, estado = ?, password_acceso = ? WHERE id_lector = ?"
                : "UPDATE lector SET dni = ?, nombres = ?, apellidos = ?, correo = ?, telefono = ?, "
                        + "direccion = ?, estado = ? WHERE id_lector = ?";
        Connection con = ConexionPostgres.getInstancia().getConexion();
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, l.getDni());
            ps.setString(2, l.getNombres());
            ps.setString(3, l.getApellidos());
            ps.setString(4, l.getCorreo());
            ps.setString(5, l.getTelefono());
            ps.setString(6, l.getDireccion());
            ps.setString(7, l.getEstado());
            if (actualizarPassword) {
                ps.setString(8, l.getPasswordAcceso());
                ps.setInt(9, l.getIdLector());
            } else {
                ps.setInt(8, l.getIdLector());
            }
            return ps.executeUpdate() > 0;
        }
    }

    public boolean darDeBaja(int idLector) throws SQLException {
        return cambiarEstadoActivo(idLector, false);
    }

    public boolean reactivar(int idLector) throws SQLException {
        return cambiarEstadoActivo(idLector, true);
    }

    public boolean cambiarEstadoActivo(int idLector, boolean activo) throws SQLException {
        String sql = "UPDATE lector SET activo = ? WHERE id_lector = ?";
        Connection con = ConexionPostgres.getInstancia().getConexion();
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setBoolean(1, activo);
            ps.setInt(2, idLector);
            return ps.executeUpdate() > 0;
        }
    }

    public boolean existeCodigo(String codigoLector, int idExcluir) throws SQLException {
        String sql = "SELECT 1 FROM lector WHERE codigo_lector = ? AND id_lector <> ?";
        Connection con = ConexionPostgres.getInstancia().getConexion();
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, codigoLector);
            ps.setInt(2, idExcluir);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public boolean existeDni(String dni, int idExcluir) throws SQLException {
        String sql = "SELECT 1 FROM lector WHERE dni = ? AND id_lector <> ?";
        Connection con = ConexionPostgres.getInstancia().getConexion();
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, dni);
            ps.setInt(2, idExcluir);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public boolean existeCorreo(String correo, int idExcluir) throws SQLException {
        String sql = "SELECT 1 FROM lector WHERE LOWER(correo) = LOWER(?) AND id_lector <> ?";
        Connection con = ConexionPostgres.getInstancia().getConexion();
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, correo);
            ps.setInt(2, idExcluir);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    private Lector mapear(ResultSet rs) throws SQLException {
        Date fecha = rs.getDate("fecha_registro");
        return new Lector(
                rs.getInt("id_lector"),
                rs.getString("codigo_lector"),
                rs.getString("dni") != null ? rs.getString("dni").trim() : null,
                rs.getString("nombres"),
                rs.getString("apellidos"),
                rs.getString("correo"),
                rs.getString("telefono"),
                rs.getString("direccion"),
                null,
                rs.getString("estado"),
                rs.getBoolean("activo"),
                fecha != null ? fecha.toLocalDate() : null
        );
    }
}
