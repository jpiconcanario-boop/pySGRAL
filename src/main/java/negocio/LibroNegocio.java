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
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import modelo.Categoria;
import modelo.ItemLoteLibro;
import modelo.Libro;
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

    // Valida todo el archivo JSON antes de iniciar el registro en BD
    public ResultadoLoteLibro auditarArchivoJson(File archivo) throws Exception {
        if (archivo == null || !archivo.exists() || !archivo.isFile()) {
            throw new IllegalArgumentException("Seleccione un archivo JSON existente.");
        }

        ResultadoLoteLibro resultado = new ResultadoLoteLibro();
        Set<String> isbnsEnLote = new HashSet<>();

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
                validarObjetoJson(elem.getAsJsonObject(), fila, isbnsEnLote, resultado);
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
                                   ResultadoLoteLibro resultado) {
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
            String isbnNorm = isbn.replaceAll("[\\s-]+", "").toUpperCase();
            if (isbnNorm.length() < 10) {
                err.append("isbn inválido; ");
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
