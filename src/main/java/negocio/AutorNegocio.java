package negocio;

import dao.AutorDAO;
import java.sql.SQLException;
import java.util.List;
import modelo.Autor;

public class AutorNegocio {

    private final AutorDAO autorDAO = new AutorDAO();

    public List<Autor> listar(boolean soloActivos, String filtroNombre, String filtroNacionalidad) throws Exception {
        try {
            return autorDAO.listar(soloActivos, filtroNombre, filtroNacionalidad);
        } catch (SQLException ex) {
            throw new Exception("Error al consultar autores: " + ex.getMessage(), ex);
        }
    }

    public int registrar(String nombres, String apellidos, String nacionalidad) throws Exception {
        Autor a = validarYConstruir(0, nombres, apellidos, nacionalidad, true);
        try {
            return autorDAO.insertar(a);
        } catch (SQLException ex) {
            throw new Exception("No se pudo registrar el autor: " + ex.getMessage(), ex);
        }
    }

    public boolean actualizar(int idAutor, String nombres, String apellidos, String nacionalidad, boolean activo) throws Exception {
        if (idAutor <= 0) {
            throw new IllegalArgumentException("Seleccione un autor válido para modificar.");
        }
        Autor a = validarYConstruir(idAutor, nombres, apellidos, nacionalidad, activo);
        try {
            return autorDAO.actualizar(a);
        } catch (SQLException ex) {
            throw new Exception("No se pudo actualizar el autor: " + ex.getMessage(), ex);
        }
    }

    public boolean cambiarEstado(int idAutor, boolean activo) throws Exception {
        if (idAutor <= 0) {
            throw new IllegalArgumentException("Seleccione un autor válido.");
        }
        try {
            return autorDAO.cambiarEstado(idAutor, activo);
        } catch (SQLException ex) {
            throw new Exception("Error al cambiar estado del autor: " + ex.getMessage(), ex);
        }
    }

    private Autor validarYConstruir(int id, String nombres, String apellidos, String nacionalidad, boolean activo) {
        String nom = nombres == null ? "" : nombres.trim();
        if (nom.isEmpty()) {
            throw new IllegalArgumentException("Los nombres del autor son obligatorios.");
        }
        if (nom.length() > 80) {
            throw new IllegalArgumentException("Los nombres no pueden exceder los 80 caracteres.");
        }
        String ape = apellidos == null ? "" : apellidos.trim();
        if (ape.isEmpty()) {
            throw new IllegalArgumentException("Los apellidos del autor son obligatorios.");
        }
        if (ape.length() > 80) {
            throw new IllegalArgumentException("Los apellidos no pueden exceder los 80 caracteres.");
        }
        String nac = nacionalidad == null ? "" : nacionalidad.trim();
        if (nac.length() > 60) {
            throw new IllegalArgumentException("La nacionalidad no puede exceder los 60 caracteres.");
        }
        return new Autor(id, nom, ape, nac.isEmpty() ? null : nac, activo);
    }
}
