package negocio;

import dao.EjemplarDAO;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.List;
import modelo.Ejemplar;

public class EjemplarNegocio {

    private static final List<String> CONSERVACION = Arrays.asList("NUEVO", "BUENO", "REGULAR", "DETERIORADO");

    private final EjemplarDAO ejemplarDAO = new EjemplarDAO();

    public List<Ejemplar> listarPorLibro(int idLibro, boolean incluirBaja) throws Exception {
        if (idLibro <= 0) {
            throw new IllegalArgumentException("Seleccione un libro.");
        }
        try {
            return ejemplarDAO.listarPorLibro(idLibro, incluirBaja);
        } catch (SQLException ex) {
            throw new Exception("Error al consultar ejemplares: " + ex.getMessage(), ex);
        }
    }

    public String registrar(int idLibro, String ubicacion, String conservacion) throws Exception {
        String ubi = validarUbicacion(ubicacion);
        String cons = validarConservacion(conservacion);
        if (idLibro <= 0) {
            throw new IllegalArgumentException("Seleccione un libro.");
        }
        try {
            String isbn = ejemplarDAO.isbnDeLibroActivo(idLibro);
            if (isbn == null) {
                throw new IllegalArgumentException("El libro no existe o esta dado de baja; no admite nuevos ejemplares.");
            }
            return ejemplarDAO.insertar(idLibro, isbn, ubi, cons);
        } catch (SQLException ex) {
            throw new Exception("No se pudo registrar el ejemplar: " + ex.getMessage(), ex);
        }
    }

    public void actualizar(int idEjemplar, String ubicacion, String conservacion) throws Exception {
        if (idEjemplar <= 0) {
            throw new IllegalArgumentException("Seleccione un ejemplar de la tabla.");
        }
        String ubi = validarUbicacion(ubicacion);
        String cons = validarConservacion(conservacion);
        try {
            if (!ejemplarDAO.actualizar(idEjemplar, ubi, cons)) {
                throw new IllegalArgumentException("No se puede modificar un ejemplar dado de baja.");
            }
        } catch (SQLException ex) {
            throw new Exception("No se pudo actualizar el ejemplar: " + ex.getMessage(), ex);
        }
    }

    public void darDeBaja(int idEjemplar) throws Exception {
        if (idEjemplar <= 0) {
            throw new IllegalArgumentException("Seleccione un ejemplar de la tabla.");
        }
        try {
            if (!ejemplarDAO.darDeBaja(idEjemplar)) {
                throw new IllegalArgumentException(
                        "Solo se puede dar de baja un ejemplar DISPONIBLE (no prestado, reservado ni ya dado de baja).");
            }
        } catch (SQLException ex) {
            throw new Exception("No se pudo dar de baja el ejemplar: " + ex.getMessage(), ex);
        }
    }

    public void reincorporar(int idEjemplar) throws Exception {
        if (idEjemplar <= 0) {
            throw new IllegalArgumentException("Seleccione un ejemplar de la tabla.");
        }
        try {
            if (!ejemplarDAO.reincorporar(idEjemplar)) {
                throw new IllegalArgumentException("Solo se puede reincorporar un ejemplar que esta de BAJA.");
            }
        } catch (SQLException ex) {
            throw new Exception("No se pudo reincorporar el ejemplar: " + ex.getMessage(), ex);
        }
    }

    private String validarUbicacion(String ubicacion) {
        String ubi = ubicacion == null ? "" : ubicacion.trim();
        if (ubi.isEmpty()) {
            throw new IllegalArgumentException("La ubicacion en estante es obligatoria.");
        }
        if (ubi.length() > 40) {
            throw new IllegalArgumentException("La ubicacion no puede exceder 40 caracteres.");
        }
        return ubi;
    }

    private String validarConservacion(String conservacion) {
        if (conservacion == null || !CONSERVACION.contains(conservacion)) {
            throw new IllegalArgumentException("Estado de conservacion no valido.");
        }
        return conservacion;
    }
}
