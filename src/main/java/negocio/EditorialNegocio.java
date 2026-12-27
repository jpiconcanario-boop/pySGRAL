package negocio;

import dao.EditorialDAO;
import java.sql.SQLException;
import java.util.List;
import modelo.Editorial;

public class EditorialNegocio {

    private final EditorialDAO editorialDAO = new EditorialDAO();

    public List<Editorial> listar(boolean soloActivas, String filtroNombre, String filtroPais) throws Exception {
        try {
            return editorialDAO.listar(soloActivas, filtroNombre, filtroPais);
        } catch (SQLException ex) {
            throw new Exception("Error al consultar editoriales: " + ex.getMessage(), ex);
        }
    }

    public int registrar(String nombre, String pais) throws Exception {
        Editorial e = validarYConstruir(0, nombre, pais, true);
        try {
            return editorialDAO.insertar(e);
        } catch (SQLException ex) {
            throw new Exception("No se pudo registrar la editorial: " + traducirErrorSql(ex), ex);
        }
    }

    public boolean actualizar(int idEditorial, String nombre, String pais, boolean activo) throws Exception {
        if (idEditorial <= 0) {
            throw new IllegalArgumentException("Seleccione una editorial válida para modificar.");
        }
        Editorial e = validarYConstruir(idEditorial, nombre, pais, activo);
        try {
            return editorialDAO.actualizar(e);
        } catch (SQLException ex) {
            throw new Exception("No se pudo actualizar la editorial: " + traducirErrorSql(ex), ex);
        }
    }

    public boolean cambiarEstado(int idEditorial, boolean activo) throws Exception {
        if (idEditorial <= 0) {
            throw new IllegalArgumentException("Seleccione una editorial válida.");
        }
        try {
            return editorialDAO.cambiarEstado(idEditorial, activo);
        } catch (SQLException ex) {
            throw new Exception("Error al cambiar estado de la editorial: " + ex.getMessage(), ex);
        }
    }

    private Editorial validarYConstruir(int id, String nombre, String pais, boolean activo) {
        String nom = nombre == null ? "" : nombre.trim();
        if (nom.isEmpty()) {
            throw new IllegalArgumentException("El nombre de la editorial es obligatorio.");
        }
        if (nom.length() > 100) {
            throw new IllegalArgumentException("El nombre no puede exceder los 100 caracteres.");
        }
        String paisLimpio = pais == null ? "" : pais.trim();
        if (paisLimpio.length() > 60) {
            throw new IllegalArgumentException("El país no puede exceder los 60 caracteres.");
        }
        return new Editorial(id, nom, paisLimpio.isEmpty() ? null : paisLimpio, activo);
    }

    private String traducirErrorSql(SQLException ex) {
        if ("23505".equals(ex.getSQLState())) {
            return "Ya existe una editorial registrada con ese nombre.";
        }
        return ex.getMessage();
    }
}
