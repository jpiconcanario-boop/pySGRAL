package dao;

import conexion.ConexionPostgres;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import modelo.ItemLoteLibro;
import modelo.Libro;
import modelo.OpcionCombo;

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

    public List<Libro> listarParaMantenimiento(String filtro, boolean incluirInactivos) throws SQLException {
        StringBuilder sql = new StringBuilder(
                "SELECT l.id_libro, l.isbn, l.titulo, l.anio_publicacion, l.edicion, "
                + "l.id_categoria, l.id_editorial, l.activo, "
                + "c.nombre AS nombre_categoria, ed.nombre AS nombre_editorial, "
                + "COALESCE(STRING_AGG(DISTINCT (a.nombres || ' ' || a.apellidos), ', '), 'Sin autor') AS autores_texto, "
                + "COUNT(DISTINCT CASE WHEN e.estado_circulacion = 'DISPONIBLE' THEN e.id_ejemplar END) AS disponibles, "
                + "COUNT(DISTINCT CASE WHEN e.estado_circulacion <> 'BAJA' THEN e.id_ejemplar END) AS totales "
                + "FROM libro l "
                + "INNER JOIN categoria c ON c.id_categoria = l.id_categoria "
                + "INNER JOIN editorial ed ON ed.id_editorial = l.id_editorial "
                + "LEFT JOIN libro_autor la ON la.id_libro = l.id_libro "
                + "LEFT JOIN autor a ON a.id_autor = la.id_autor "
                + "LEFT JOIN ejemplar e ON e.id_libro = l.id_libro "
                + "WHERE 1=1"
        );
        List<Object> params = new ArrayList<>();
        if (!incluirInactivos) {
            sql.append(" AND l.activo = TRUE");
        }
        if (filtro != null && !filtro.trim().isEmpty()) {
            sql.append(" AND (l.titulo ILIKE ? OR l.isbn ILIKE ?)");
            String patron = "%" + filtro.trim() + "%";
            params.add(patron);
            params.add(patron);
        }
        sql.append(" GROUP BY l.id_libro, l.isbn, l.titulo, l.anio_publicacion, l.edicion, "
                + "l.id_categoria, l.id_editorial, l.activo, c.nombre, ed.nombre ORDER BY l.titulo ASC");

        List<Libro> lista = new ArrayList<>();
        Connection con = ConexionPostgres.getInstancia().getConexion();
        try (PreparedStatement ps = con.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(mapearLibro(rs));
                }
            }
        }
        return lista;
    }

    public List<Integer> listarIdsAutores(int idLibro) throws SQLException {
        String sql = "SELECT id_autor FROM libro_autor WHERE id_libro = ? ORDER BY CASE WHEN rol_autoria = 'Principal' THEN 0 ELSE 1 END, id_autor";
        List<Integer> ids = new ArrayList<>();
        Connection con = ConexionPostgres.getInstancia().getConexion();
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, idLibro);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ids.add(rs.getInt(1));
                }
            }
        }
        return ids;
    }

    public List<OpcionCombo> listarAutoresActivos() throws SQLException {
        return listarAutoresActivos(0);
    }

    public List<OpcionCombo> listarEditorialesActivas() throws SQLException {
        return listarEditorialesActivas(0);
    }

    public List<OpcionCombo> listarCategoriasActivas() throws SQLException {
        return listarCategoriasActivas(0);
    }

    public List<OpcionCombo> listarAutoresActivos(int idLibro) throws SQLException {
        return listarOpciones("SELECT id_autor, apellidos || ', ' || nombres "
                + "|| CASE WHEN activo THEN '' ELSE ' (inactivo)' END FROM autor "
                + "WHERE activo = TRUE OR id_autor IN (SELECT id_autor FROM libro_autor WHERE id_libro = ?) "
                + "ORDER BY apellidos, nombres", idLibro);
    }

    public List<OpcionCombo> listarEditorialesActivas(int idIncluir) throws SQLException {
        return listarOpciones("SELECT id_editorial, nombre || CASE WHEN activo THEN '' ELSE ' (inactiva)' END "
                + "FROM editorial WHERE activo = TRUE OR id_editorial = ? ORDER BY nombre", idIncluir);
    }

    public List<OpcionCombo> listarCategoriasActivas(int idIncluir) throws SQLException {
        return listarOpciones("SELECT id_categoria, nombre || CASE WHEN activo THEN '' ELSE ' (inactiva)' END "
                + "FROM categoria WHERE activo = TRUE OR id_categoria = ? ORDER BY nombre", idIncluir);
    }

    private List<OpcionCombo> listarOpciones(String sql, int idParametro) throws SQLException {
        List<OpcionCombo> lista = new ArrayList<>();
        Connection con = ConexionPostgres.getInstancia().getConexion();
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, idParametro);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(new OpcionCombo(rs.getInt(1), rs.getString(2)));
                }
            }
        }
        return lista;
    }

    public boolean existeIsbnNormalizado(String isbnNormalizado, int excluirIdLibro) throws SQLException {
        String sql = "SELECT 1 FROM libro WHERE UPPER(REPLACE(REPLACE(isbn, '-', ''), ' ', '')) = ? "
                + "AND id_libro <> ?";
        Connection con = ConexionPostgres.getInstancia().getConexion();
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, isbnNormalizado);
            ps.setInt(2, excluirIdLibro);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public Set<String> listarIsbnsNormalizados() throws SQLException {
        String sql = "SELECT UPPER(REPLACE(REPLACE(isbn, '-', ''), ' ', '')) FROM libro";
        Set<String> isbns = new HashSet<>();
        Connection con = ConexionPostgres.getInstancia().getConexion();
        try (PreparedStatement ps = con.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                isbns.add(rs.getString(1));
            }
        }
        return isbns;
    }

    public int contarEjemplaresEnCirculacion(int idLibro) throws SQLException {
        String sql = "SELECT COUNT(*) FROM ejemplar WHERE id_libro = ? "
                + "AND estado_circulacion IN ('PRESTADO', 'RESERVADO')";
        Connection con = ConexionPostgres.getInstancia().getConexion();
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, idLibro);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    public int insertarLibro(Libro libro, List<Integer> idsAutores) throws SQLException {
        String sql = "INSERT INTO libro (isbn, titulo, anio_publicacion, edicion, id_categoria, id_editorial, activo) "
                + "VALUES (?, ?, ?, ?, ?, ?, TRUE) RETURNING id_libro";
        Connection con = ConexionPostgres.getInstancia().getConexion();
        boolean autoCommitOriginal = con.getAutoCommit();
        try {
            con.setAutoCommit(false);
            int idGenerado;
            try (PreparedStatement ps = con.prepareStatement(sql)) {
                asignarCamposLibro(ps, libro);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        throw new SQLException("No se obtuvo id_libro generado.");
                    }
                    idGenerado = rs.getInt(1);
                }
            }
            insertarAutores(con, idGenerado, idsAutores);
            con.commit();
            return idGenerado;
        } catch (SQLException ex) {
            revertir(con, ex);
            throw ex;
        } finally {
            restaurarAutoCommit(con, autoCommitOriginal);
        }
    }

    public boolean actualizarLibro(Libro libro, List<Integer> idsAutores) throws SQLException {
        String sql = "UPDATE libro SET isbn = ?, titulo = ?, anio_publicacion = ?, edicion = ?, "
                + "id_categoria = ?, id_editorial = ? WHERE id_libro = ?";
        Connection con = ConexionPostgres.getInstancia().getConexion();
        boolean autoCommitOriginal = con.getAutoCommit();
        try {
            con.setAutoCommit(false);
            int filas;
            try (PreparedStatement ps = con.prepareStatement(sql)) {
                asignarCamposLibro(ps, libro);
                ps.setInt(7, libro.getIdLibro());
                filas = ps.executeUpdate();
            }
            if (filas == 0) {
                con.rollback();
                return false;
            }
            try (PreparedStatement ps = con.prepareStatement("DELETE FROM libro_autor WHERE id_libro = ?")) {
                ps.setInt(1, libro.getIdLibro());
                ps.executeUpdate();
            }
            insertarAutores(con, libro.getIdLibro(), idsAutores);
            con.commit();
            return true;
        } catch (SQLException ex) {
            revertir(con, ex);
            throw ex;
        } finally {
            restaurarAutoCommit(con, autoCommitOriginal);
        }
    }

    public boolean cambiarEstadoLibro(int idLibro, boolean activo) throws SQLException {
        String sql = "UPDATE libro SET activo = ? WHERE id_libro = ?";
        Connection con = ConexionPostgres.getInstancia().getConexion();
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setBoolean(1, activo);
            ps.setInt(2, idLibro);
            return ps.executeUpdate() > 0;
        }
    }

    private void asignarCamposLibro(PreparedStatement ps, Libro libro) throws SQLException {
        ps.setString(1, libro.getIsbn());
        ps.setString(2, libro.getTitulo());
        if (libro.getAnioPublicacion() == null) {
            ps.setNull(3, Types.INTEGER);
        } else {
            ps.setInt(3, libro.getAnioPublicacion());
        }
        ps.setString(4, libro.getEdicion());
        ps.setInt(5, libro.getIdCategoria());
        ps.setInt(6, libro.getIdEditorial());
    }

    private void insertarAutores(Connection con, int idLibro, List<Integer> idsAutores) throws SQLException {
        String sql = "INSERT INTO libro_autor (id_libro, id_autor, rol_autoria) VALUES (?, ?, ?)";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            boolean primero = true;
            for (Integer idAutor : idsAutores) {
                ps.setInt(1, idLibro);
                ps.setInt(2, idAutor);
                ps.setString(3, primero ? "Principal" : "Coautor");
                ps.addBatch();
                primero = false;
            }
            ps.executeBatch();
        }
    }

    private void revertir(Connection con, SQLException causa) {
        try {
            con.rollback();
        } catch (SQLException rbEx) {
            causa.addSuppressed(rbEx);
        }
    }

    private void restaurarAutoCommit(Connection con, boolean valor) {
        try {
            con.setAutoCommit(valor);
        } catch (SQLException ignored) {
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
