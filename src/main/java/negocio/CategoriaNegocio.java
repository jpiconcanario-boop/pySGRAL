package negocio;

import dao.CategoriaDAO;
import java.sql.SQLException;
import java.util.List;
import modelo.Categoria;

public class CategoriaNegocio {

    private final CategoriaDAO categoriaDAO = new CategoriaDAO();

    public List<Categoria> listar(boolean soloActivas, String filtroNombre) throws Exception {
        try {
            return categoriaDAO.listar(soloActivas, filtroNombre);
        } catch (SQLException ex) {
            throw new Exception("Error al consultar categorías: " + ex.getMessage(), ex);
        }
    }

    public int registrar(String nombre, String descripcion) throws Exception {
        Categoria c = validarYConstruir(0, nombre, descripcion, true);
        try {
            return categoriaDAO.insertar(c);
        } catch (SQLException ex) {
            throw new Exception("No se pudo registrar la categoría: " + traducirErrorSql(ex), ex);
        }
    }

    public boolean actualizar(int idCategoria, String nombre, String descripcion, boolean activo) throws Exception {
        if (idCategoria <= 0) {
            throw new IllegalArgumentException("Seleccione una categoría válida para modificar.");
        }
        Categoria c = validarYConstruir(idCategoria, nombre, descripcion, activo);
        try {
            return categoriaDAO.actualizar(c);
        } catch (SQLException ex) {
            throw new Exception("No se pudo actualizar la categoría: " + traducirErrorSql(ex), ex);
        }
    }

    public boolean cambiarEstado(int idCategoria, boolean activo) throws Exception {
        if (idCategoria <= 0) {
            throw new IllegalArgumentException("Seleccione una categoría válida.");
        }
        try {
            return categoriaDAO.cambiarEstado(idCategoria, activo);
        } catch (SQLException ex) {
            throw new Exception("Error al cambiar estado de la categoría: " + ex.getMessage(), ex);
        }
    }

    private Categoria validarYConstruir(int id, String nombre, String descripcion, boolean activo) {
        String nom = nombre == null ? "" : nombre.trim();
        if (nom.isEmpty()) {
            throw new IllegalArgumentException("El nombre de la categoría es obligatorio.");
        }
        if (nom.length() > 80) {
            throw new IllegalArgumentException("El nombre no puede exceder los 80 caracteres.");
        }
        String desc = descripcion == null ? "" : descripcion.trim();
        if (desc.length() > 200) {
            throw new IllegalArgumentException("La descripción no puede exceder los 200 caracteres.");
        }
        return new Categoria(id, nom, desc.isEmpty() ? null : desc, activo);
    }

    private String traducirErrorSql(SQLException ex) {
        if ("23505".equals(ex.getSQLState())) {
            return "Ya existe una categoría registrada con ese nombre.";
        }
        return ex.getMessage();
    }
}
