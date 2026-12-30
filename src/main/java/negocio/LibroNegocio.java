package negocio;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonSyntaxException;
import dao.CategoriaDAO;
import dao.LibroDAO;
import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.sql.SQLException;
import java.time.Year;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import modelo.Categoria;
import modelo.ItemLoteLibro;
import modelo.Libro;
import modelo.OpcionCombo;
import modelo.ResultadoLoteLibro;

public class LibroNegocio {

    private final LibroDAO libroDAO = new LibroDAO();
    private final CategoriaDAO categoriaDAO = new CategoriaDAO();

    public List<Categoria> listarCategoriasParaFiltro() throws Exception {
        try {
            return categoriaDAO.listar(true, null);
        } catch (SQLException ex) {
            throw new Exception("Error al cargar categorías de filtro: " + ex.getMessage(), ex);
        }
    }

    public List<Libro> buscarCatalogo(String titulo, String autor, Integer idCategoria,
                                      String anioTexto, boolean soloDisponibles) throws Exception {
        Integer anio = null;
        if (anioTexto != null && !anioTexto.trim().isEmpty()) {
            try {
                anio = Integer.parseInt(anioTexto.trim());
            } catch (NumberFormatException ex) {
                throw new IllegalArgumentException("El año de publicación debe ser un número entero válido.");
            }
            if (anio < 1500) {
                throw new IllegalArgumentException("El año de publicación debe ser mayor o igual a 1500.");
            }
        }
        try {
            return libroDAO.buscarDinamico(titulo, autor, idCategoria, anio, soloDisponibles);
        } catch (SQLException ex) {
            throw new Exception("Error al buscar libros: " + ex.getMessage(), ex);
        }
    }

    public static String normalizarIsbn(String isbn) {
        return isbn == null ? "" : isbn.replaceAll("[\\s-]+", "").toUpperCase();
    }

    public static boolean esIsbnValido(String isbn) {
        String n = normalizarIsbn(isbn);
        return n.matches("\\d{13}") || n.matches("\\d{9}[0-9X]");
    }

    public List<Libro> listarParaMantenimiento(String filtro, boolean incluirInactivos) throws Exception {
        try {
            return libroDAO.listarParaMantenimiento(filtro, incluirInactivos);
        } catch (SQLException ex) {
            throw new Exception("Error al consultar libros: " + ex.getMessage(), ex);
        }
    }

    public List<OpcionCombo> listarCategoriasOpciones() throws Exception {
        return listarCategoriasOpciones(0);
    }

    public List<OpcionCombo> listarCategoriasOpciones(int idIncluir) throws Exception {
        try {
            return libroDAO.listarCategoriasActivas(idIncluir);
        } catch (SQLException ex) {
            throw new Exception("Error al cargar categorias: " + ex.getMessage(), ex);
        }
    }

    public List<OpcionCombo> listarEditorialesOpciones() throws Exception {
        return listarEditorialesOpciones(0);
    }

    public List<OpcionCombo> listarEditorialesOpciones(int idIncluir) throws Exception {
        try {
            return libroDAO.listarEditorialesActivas(idIncluir);
        } catch (SQLException ex) {
            throw new Exception("Error al cargar editoriales: " + ex.getMessage(), ex);
        }
    }

    public List<OpcionCombo> listarAutoresOpciones() throws Exception {
        return listarAutoresOpciones(0);
    }

    public List<OpcionCombo> listarAutoresOpciones(int idLibro) throws Exception {
        try {
            return libroDAO.listarAutoresActivos(idLibro);
        } catch (SQLException ex) {
            throw new Exception("Error al cargar autores: " + ex.getMessage(), ex);
        }
    }

    public List<Integer> obtenerIdsAutores(int idLibro) throws Exception {
        try {
            return libroDAO.listarIdsAutores(idLibro);
        } catch (SQLException ex) {
            throw new Exception("Error al cargar autores del libro: " + ex.getMessage(), ex);
        }
    }

    public int registrarLibro(String isbn, String titulo, String anioTexto, String edicion,
                              int idCategoria, int idEditorial, List<Integer> idsAutores) throws Exception {
        Libro libro = validarLibro(0, isbn, titulo, anioTexto, edicion, idCategoria, idEditorial);
        List<Integer> autores = validarAutores(idsAutores);
        try {
            if (libroDAO.existeIsbnNormalizado(normalizarIsbn(libro.getIsbn()), 0)) {
                throw new IllegalArgumentException("Ya existe un libro registrado con ese ISBN.");
            }
            return libroDAO.insertarLibro(libro, autores);
        } catch (SQLException ex) {
            throw new Exception("No se pudo registrar el libro: " + traducirErrorSql(ex), ex);
        }
    }

    public boolean actualizarLibro(int idLibro, String isbn, String titulo, String anioTexto, String edicion,
                                   int idCategoria, int idEditorial, List<Integer> idsAutores) throws Exception {
        if (idLibro <= 0) {
            throw new IllegalArgumentException("Seleccione un libro valido para modificar.");
        }
        Libro libro = validarLibro(idLibro, isbn, titulo, anioTexto, edicion, idCategoria, idEditorial);
        List<Integer> autores = validarAutores(idsAutores);
        try {
            if (libroDAO.existeIsbnNormalizado(normalizarIsbn(libro.getIsbn()), idLibro)) {
                throw new IllegalArgumentException("Otro libro ya usa ese ISBN.");
            }
            return libroDAO.actualizarLibro(libro, autores);
        } catch (SQLException ex) {
            throw new Exception("No se pudo actualizar el libro: " + traducirErrorSql(ex), ex);
        }
    }

    public boolean cambiarEstadoLibro(int idLibro, boolean activo) throws Exception {
        if (idLibro <= 0) {
            throw new IllegalArgumentException("Seleccione un libro valido.");
        }
        try {
            if (!activo) {
                int enCirculacion = libroDAO.contarEjemplaresEnCirculacion(idLibro);
                if (enCirculacion > 0) {
                    throw new IllegalArgumentException("No se puede dar de baja: el libro tiene " + enCirculacion
                            + " ejemplar(es) prestado(s) o reservado(s).");
                }
            }
            return libroDAO.cambiarEstadoLibro(idLibro, activo);
        } catch (SQLException ex) {
            throw new Exception("Error al cambiar el estado del libro: " + ex.getMessage(), ex);
        }
    }

    private Libro validarLibro(int id, String isbn, String titulo, String anioTexto, String edicion,
                               int idCategoria, int idEditorial) {
        String isbnLimpio = isbn == null ? "" : isbn.trim().toUpperCase();
        if (isbnLimpio.isEmpty()) {
            throw new IllegalArgumentException("El ISBN es obligatorio.");
        }
        if (isbnLimpio.length() > 20) {
            throw new IllegalArgumentException("El ISBN no puede exceder 20 caracteres.");
        }
        if (!esIsbnValido(isbnLimpio)) {
            throw new IllegalArgumentException("ISBN no valido: use 10 o 13 caracteres (guiones opcionales; "
                    + "el ultimo puede ser X en ISBN-10).");
        }
        String tit = titulo == null ? "" : titulo.trim();
        if (tit.isEmpty()) {
            throw new IllegalArgumentException("El titulo es obligatorio.");
        }
        if (tit.length() > 200) {
            throw new IllegalArgumentException("El titulo no puede exceder 200 caracteres.");
        }
        String ed = edicion == null ? "" : edicion.trim();
        if (ed.length() > 30) {
            throw new IllegalArgumentException("La edicion no puede exceder 30 caracteres.");
        }
        Integer anio = null;
        if (anioTexto != null && !anioTexto.trim().isEmpty()) {
            try {
                anio = Integer.parseInt(anioTexto.trim());
            } catch (NumberFormatException ex) {
                throw new IllegalArgumentException("El anio de publicacion debe ser un numero entero.");
            }
            if (anio < 1500 || anio > Year.now().getValue() + 1) {
                throw new IllegalArgumentException("El anio de publicacion debe estar entre 1500 y "
                        + (Year.now().getValue() + 1) + ".");
            }
        }
        if (idCategoria <= 0) {
            throw new IllegalArgumentException("Seleccione una categoria.");
        }
        if (idEditorial <= 0) {
            throw new IllegalArgumentException("Seleccione una editorial.");
        }
        Libro l = new Libro();
        l.setIdLibro(id);
        l.setIsbn(isbnLimpio);
        l.setTitulo(tit);
        l.setAnioPublicacion(anio);
        l.setEdicion(ed.isEmpty() ? null : ed);
        l.setIdCategoria(idCategoria);
        l.setIdEditorial(idEditorial);
        return l;
    }

    private List<Integer> validarAutores(List<Integer> idsAutores) {
        if (idsAutores == null || idsAutores.isEmpty()) {
            throw new IllegalArgumentException("Seleccione al menos un autor.");
        }
        return new ArrayList<>(new LinkedHashSet<>(idsAutores));
    }

    private String traducirErrorSql(SQLException ex) {
        String estado = ex.getSQLState();
        if ("23505".equals(estado)) {
            return "ISBN duplicado.";
        }
        if ("23503".equals(estado)) {
            return "Categoria, editorial o autor no valido.";
        }
        if ("23514".equals(estado)) {
            return "Un valor esta fuera del rango permitido.";
        }
        return ex.getMessage();
    }

    public ResultadoLoteLibro auditarArchivoJson(File archivo) throws Exception {
        if (archivo == null || !archivo.exists() || !archivo.isFile()) {
            throw new IllegalArgumentException("Seleccione un archivo JSON existente.");
        }

        ResultadoLoteLibro resultado = new ResultadoLoteLibro();
        Set<String> isbnsEnLote = new HashSet<>();

        Set<String> isbnsEnBd;
        try {
            isbnsEnBd = libroDAO.listarIsbnsNormalizados();
        } catch (SQLException ex) {
            throw new Exception("No se pudo verificar los ISBN existentes: " + ex.getMessage(), ex);
        }

        try (BufferedReader reader = Files.newBufferedReader(archivo.toPath(), StandardCharsets.UTF_8)) {
            JsonElement root = JsonParser.parseReader(reader);
            if (!root.isJsonArray()) {
                throw new IllegalArgumentException("El archivo JSON debe contener un arreglo [...] de objetos de libro.");
            }

            JsonArray array = root.getAsJsonArray();
            resultado.setTotalLeidos(array.size());
            if (array.isEmpty()) {
                resultado.agregarError("El archivo JSON no contiene registros.");
                return resultado;
            }

            for (int idx = 0; idx < array.size(); idx++) {
                int fila = idx + 1;
                JsonElement elem = array.get(idx);
                if (!elem.isJsonObject()) {
                    resultado.agregarError("Fila " + fila + ": el elemento no es un objeto JSON válido.");
                    continue;
                }
                validarObjetoJson(elem.getAsJsonObject(), fila, isbnsEnLote, isbnsEnBd, resultado);
            }
        } catch (JsonSyntaxException ex) {
            throw new IllegalArgumentException("Sintaxis JSON inválida: " + ex.getMessage(), ex);
        } catch (IOException ex) {
            throw new Exception("No se pudo leer el archivo JSON: " + ex.getMessage(), ex);
        }

        return resultado;
    }

    public ResultadoLoteLibro confirmarImportacionAtomica(ResultadoLoteLibro auditoria) throws Exception {
        if (auditoria == null) {
            throw new IllegalArgumentException("Primero analice un archivo JSON.");
        }
        if (!auditoria.esLoteAptoParaImportar()) {
            throw new IllegalArgumentException("El lote contiene errores o está vacío; corrija el archivo antes de importar.");
        }

        try {
            int[] conteos = libroDAO.registrarLoteCatalogo(auditoria.getValidos());
            auditoria.setLibrosInsertados(conteos[0]);
            auditoria.setEjemplaresInsertados(conteos[1]);
            return auditoria;
        } catch (SQLException ex) {
            throw new Exception("No se pudo completar la importación: " + ex.getMessage(), ex);
        }
    }

    private void validarObjetoJson(JsonObject obj, int fila, Set<String> isbnsEnLote,
                                   Set<String> isbnsEnBd, ResultadoLoteLibro resultado) {
        String isbn = leerTexto(obj, "isbn");
        String titulo = leerTexto(obj, "titulo");
        String edicion = leerTexto(obj, "edicion");
        String ubicacion = leerTexto(obj, "ubicacion_estante");
        Integer anio = leerEntero(obj, "anio_publicacion");
        Integer idCat = leerEntero(obj, "id_categoria");
        Integer idEd = leerEntero(obj, "id_editorial");
        Integer idAutor = leerEntero(obj, "id_autor_principal");
        Integer cantidad = leerEntero(obj, "cantidad_ejemplares");

        StringBuilder err = new StringBuilder();
        if (isbn == null || isbn.isEmpty() || isbn.length() > 20) {
            err.append("isbn obligatorio (máx. 20 caracteres); ");
        } else {
            String isbnNorm = normalizarIsbn(isbn);
            if (!esIsbnValido(isbn)) {
                err.append("isbn invalido (debe tener 10 o 13 caracteres); ");
            } else if (isbnsEnBd.contains(isbnNorm)) {
                err.append("isbn ya registrado en el catalogo (" + isbn + "); ");
            } else if (!isbnsEnLote.add(isbnNorm)) {
                err.append("isbn duplicado dentro del lote (" + isbn + "); ");
            }
        }
        if (titulo == null || titulo.isEmpty()) {
            err.append("titulo obligatorio; ");
        }
        if (anio == null || anio < 1500) {
            err.append("anio_publicacion >= 1500 requerido; ");
        }
        if (idCat == null || idCat <= 0) {
            err.append("id_categoria > 0 requerido; ");
        }
        if (idEd == null || idEd <= 0) {
            err.append("id_editorial > 0 requerido; ");
        }
        if (idAutor == null || idAutor <= 0) {
            err.append("id_autor_principal > 0 requerido; ");
        }
        if (cantidad == null || cantidad < 1) {
            err.append("cantidad_ejemplares >= 1 requerido; ");
        }
        if (ubicacion == null || ubicacion.isEmpty()) {
            err.append("ubicacion_estante obligatoria; ");
        }

        if (err.length() > 0) {
            resultado.agregarError("Fila " + fila + ": " + err);
            return;
        }

        resultado.agregarValido(new ItemLoteLibro(
                fila, isbn, titulo, anio, edicion, idCat, idEd, idAutor, cantidad, ubicacion
        ));
    }

    private String leerTexto(JsonObject obj, String campo) {
        if (!obj.has(campo) || obj.get(campo).isJsonNull()) {
            return null;
        }
        String val = obj.get(campo).getAsString();
        return val != null ? val.trim() : null;
    }

    private Integer leerEntero(JsonObject obj, String campo) {
        if (!obj.has(campo) || obj.get(campo).isJsonNull()) {
            return null;
        }
        try {
            return obj.get(campo).getAsInt();
        } catch (RuntimeException ex) {
            return null;
        }
    }
}
