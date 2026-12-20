package dao;

import conexion.ConexionPostgres;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import modelo.Ejemplar;

public class EjemplarDAO {

    public List<Ejemplar> listarPorLibro(int idLibro, boolean incluirBaja) throws SQLException {
        String sql = "SELECT id_ejemplar, codigo_inventario, id_libro, ubicacion_estante, " + "estado_conservacion, estado_circulacion FROM ejemplar WHERE id_libro = ?"
                + (incluirBaja ? "" : " AND estado_circulacion <> 'BAJA'") + " ORDER BY codigo_inventario";
        List<Ejemplar> lista = new ArrayList<>();
        Connection con = ConexionPostgres.getInstancia().getConexion();
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, idLibro);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Ejemplar e = new Ejemplar();
                    e.setIdEjemplar(rs.getInt("id_ejemplar"));
                    e.setCodigoInventario(rs.getString("codigo_inventario"));
                    e.setIdLibro(rs.getInt("id_libro"));
                    e.setUbicacionEstante(rs.getString("ubicacion_estante"));
                    e.setEstadoConservacion(rs.getString("estado_conservacion"));
                    e.setEstadoCirculacion(rs.getString("estado_circulacion"));
                    lista.add(e);
                }
            }
        }
        return lista;
    }

    public String isbnDeLibroActivo(int idLibro) throws SQLException {
        String sql = "SELECT isbn FROM libro WHERE id_libro = ? AND activo = TRUE";
        Connection con = ConexionPostgres.getInstancia().getConexion();
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, idLibro);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getString(1) : null;
            }
        }
    }

    public String insertar(int idLibro, String isbn, String ubicacion, String conservacion) throws SQLException {
        String isbnCompacto = isbn.replaceAll("[^0-9Xx]", "");
        if (isbnCompacto.isEmpty()) {
            isbnCompacto = String.valueOf(idLibro);
        }
        Connection con = ConexionPostgres.getInstancia().getConexion();

        int total;
        try (PreparedStatement ps = con.prepareStatement("SELECT COUNT(*) FROM ejemplar WHERE id_libro = ?")) {
            ps.setInt(1, idLibro);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                total = rs.getInt(1);
            }
        }

        String sql = "INSERT INTO ejemplar (codigo_inventario, id_libro, ubicacion_estante, "
                + "estado_conservacion, estado_circulacion) VALUES (?, ?, ?, ?, 'DISPONIBLE')";
        SQLException ultimo = null;
        for (int intento = 1; intento <= 5; intento++) {
            String codigo = String.format("INV-%s-%02d", isbnCompacto, total + intento);
            if (codigo.length() > 30) {
                codigo = codigo.substring(0, 30);
            }
            try (PreparedStatement ps = con.prepareStatement(sql)) {
                ps.setString(1, codigo);
                ps.setInt(2, idLibro);
                ps.setString(3, ubicacion);
                ps.setString(4, conservacion);
                ps.executeUpdate();
                return codigo;
            } catch (SQLException ex) {
                if (!"23505".equals(ex.getSQLState())) {
                    throw ex;
                }
                ultimo = ex;
            }
        }
        throw ultimo;
    }

    public boolean actualizar(int idEjemplar, String ubicacion, String conservacion) throws SQLException {
        String sql = "UPDATE ejemplar SET ubicacion_estante = ?, estado_conservacion = ? "
                + "WHERE id_ejemplar = ? AND estado_circulacion <> 'BAJA'";
        Connection con = ConexionPostgres.getInstancia().getConexion();
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, ubicacion);
            ps.setString(2, conservacion);
            ps.setInt(3, idEjemplar);
            return ps.executeUpdate() > 0;
        }
    }

    public boolean darDeBaja(int idEjemplar) throws SQLException {
        String sql = "UPDATE ejemplar SET estado_circulacion = 'BAJA' " + "WHERE id_ejemplar = ? AND estado_circulacion = 'DISPONIBLE'";
        Connection con = ConexionPostgres.getInstancia().getConexion();
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, idEjemplar);
            return ps.executeUpdate() > 0;
        }
    }

    public boolean reincorporar(int idEjemplar) throws SQLException {
        String sql = "UPDATE ejemplar SET estado_circulacion = 'DISPONIBLE' "
                + "WHERE id_ejemplar = ? AND estado_circulacion = 'BAJA'";
        Connection con = ConexionPostgres.getInstancia().getConexion();
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, idEjemplar);
            return ps.executeUpdate() > 0;
        }
    }
}
