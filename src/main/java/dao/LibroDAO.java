package dao;

import conexion.ConexionPostgres;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import modelo.ItemLoteLibro;
import modelo.Libro;

public class LibroDAO {

    public List<Libro> buscarDinamico(String titulo, String autor, Integer idCategoria,
                                      Integer anio, boolean soloDisponibles) throws SQLException {
        StringBuilder sql = new StringBuilder(
                "SELECT l.id_libro, l.isbn, l.titulo, l.anio_publicacion, l.edicion, "
                + "l.id_categoria, l.id_editorial, l.activo, "
                + "c.nombre AS nombre_categoria, ed.nombre AS nombre_editorial, "
                + "COALESCE(STRING_AGG(DISTINCT (a.nombres || ' ' || a.apellidos), ', '), 'Sin autor') AS autores_texto, "
                + "COUNT(DISTINCT CASE WHEN e.estado_circulacion = 'DISPONIBLE' THEN e.id_ejemplar END) AS disponibles, "
                + "COUNT(DISTINCT e.id_ejemplar) AS totales "
                + "FROM libro l "
                + "INNER JOIN categoria c ON c.id_categoria = l.id_categoria "
                + "INNER JOIN editorial ed ON ed.id_editorial = l.id_editorial "
                + "LEFT JOIN libro_autor la ON la.id_libro = l.id_libro "
                + "LEFT JOIN autor a ON a.id_autor = la.id_autor "
                + "LEFT JOIN ejemplar e ON e.id_libro = l.id_libro "
                + "WHERE 1=1 AND l.activo = TRUE"
        );
        List<Object> params = new ArrayList<>();

        if (titulo != null && !titulo.trim().isEmpty()) {
            sql.append(" AND l.titulo ILIKE ?");
            params.add("%" + titulo.trim() + "%");
        }
        if (autor != null && !autor.trim().isEmpty()) {
            sql.append(" AND EXISTS (SELECT 1 FROM libro_autor la2 "
                    + "INNER JOIN autor a2 ON a2.id_autor = la2.id_autor "
                    + "WHERE la2.id_libro = l.id_libro AND (a2.nombres || ' ' || a2.apellidos) ILIKE ?)");
            params.add("%" + autor.trim() + "%");
        }
        if (idCategoria != null && idCategoria > 0) {
            sql.append(" AND l.id_categoria = ?");
            params.add(idCategoria);
        }
        if (anio != null && anio >= 1500) {
            sql.append(" AND l.anio_publicacion = ?");
            params.add(anio);
        }

        sql.append(" GROUP BY l.id_libro, l.isbn, l.titulo, l.anio_publicacion, l.edicion, "
                + "l.id_categoria, l.id_editorial, l.activo, c.nombre, ed.nombre");

        if (soloDisponibles) {
            sql.append(" HAVING COUNT(DISTINCT CASE WHEN e.estado_circulacion = 'DISPONIBLE' THEN e.id_ejemplar END) > 0");
        }
        sql.append(" ORDER BY l.titulo ASC");

        List<Libro> resultados = new ArrayList<>();
        Connection con = ConexionPostgres.getInstancia().getConexion();
        try (PreparedStatement ps = con.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    resultados.add(mapearLibro(rs));
                }
            }
        }
        return resultados;
    }

    // Inserta libros, autores y ejemplares en una sola transaccion
    public int[] registrarLoteCatalogo(List<ItemLoteLibro> lote) throws SQLException {
        Connection con = ConexionPostgres.getInstancia().getConexion();
        boolean autoCommitOriginal = con.getAutoCommit();

        String sqlLibro = "INSERT INTO libro (isbn, titulo, anio_publicacion, edicion, id_categoria, id_editorial, activo) "
                + "VALUES (?, ?, ?, ?, ?, ?, TRUE) RETURNING id_libro";
        String sqlAutor = "INSERT INTO libro_autor (id_libro, id_autor, rol_autoria) VALUES (?, ?, 'Principal')";
        String sqlEjemplar = "INSERT INTO ejemplar (codigo_inventario, id_libro, ubicacion_estante, estado_conservacion, estado_circulacion) "
                + "VALUES (?, ?, ?, 'BUENO', 'DISPONIBLE')";

        int librosInsertados = 0;
        int ejemplaresInsertados = 0;

        try {
            con.setAutoCommit(false);

            try (PreparedStatement psLibro = con.prepareStatement(sqlLibro);
                 PreparedStatement psAutor = con.prepareStatement(sqlAutor);
                 PreparedStatement psEjemplar = con.prepareStatement(sqlEjemplar)) {

                for (ItemLoteLibro item : lote) {
                    psLibro.setString(1, item.getIsbn());
                    psLibro.setString(2, item.getTitulo());
                    psLibro.setInt(3, item.getAnioPublicacion());
                    psLibro.setString(4, item.getEdicion());
                    psLibro.setInt(5, item.getIdCategoria());
                    psLibro.setInt(6, item.getIdEditorial());

                    int idLibroGenerado;
                    try (ResultSet rs = psLibro.executeQuery()) {
                        if (!rs.next()) {
                            throw new SQLException("No se generó id_libro para ISBN: " + item.getIsbn());
                        }
                        idLibroGenerado = rs.getInt(1);
                    }
                    librosInsertados++;

                    psAutor.setInt(1, idLibroGenerado);
                    psAutor.setInt(2, item.getIdAutorPrincipal());
                    psAutor.addBatch();

                    String isbnCompacto = item.getIsbn().replaceAll("[^0-9Xx]", "");
                    if (isbnCompacto.isEmpty()) {
                        isbnCompacto = String.valueOf(idLibroGenerado);
                    }
                    for (int copia = 1; copia <= item.getCantidadEjemplares(); copia++) {
                        String codigoInv = String.format("INV-%s-%02d", isbnCompacto, copia);
                        if (codigoInv.length() > 30) {
                            codigoInv = codigoInv.substring(0, 30);
                        }
                        psEjemplar.setString(1, codigoInv);
                        psEjemplar.setInt(2, idLibroGenerado);
                        psEjemplar.setString(3, item.getUbicacionEstante());
                        psEjemplar.addBatch();
                        ejemplaresInsertados++;
                    }
                }

                psAutor.executeBatch();
                psEjemplar.executeBatch();
            }

            con.commit();
            return new int[]{librosInsertados, ejemplaresInsertados};
        } catch (SQLException ex) {
            try {
                con.rollback();
            } catch (SQLException rbEx) {
                ex.addSuppressed(rbEx);
            }
            throw new SQLException("Transacción revertida (rollback): " + ex.getMessage(), ex);
        } finally {
            try {
                con.setAutoCommit(autoCommitOriginal);
            } catch (SQLException ignored) {
            }
        }
    }

    private Libro mapearLibro(ResultSet rs) throws SQLException {
        Libro l = new Libro();
        l.setIdLibro(rs.getInt("id_libro"));
        l.setIsbn(rs.getString("isbn"));
        l.setTitulo(rs.getString("titulo"));
        int anio = rs.getInt("anio_publicacion");
        l.setAnioPublicacion(rs.wasNull() ? null : anio);
        l.setEdicion(rs.getString("edicion"));
        l.setIdCategoria(rs.getInt("id_categoria"));
        l.setIdEditorial(rs.getInt("id_editorial"));
        l.setActivo(rs.getBoolean("activo"));
        l.setNombreCategoria(rs.getString("nombre_categoria"));
        l.setNombreEditorial(rs.getString("nombre_editorial"));
        l.setAutoresTexto(rs.getString("autores_texto"));
        l.setEjemplaresDisponibles(rs.getInt("disponibles"));
        l.setEjemplaresTotales(rs.getInt("totales"));
        return l;
    }
}
