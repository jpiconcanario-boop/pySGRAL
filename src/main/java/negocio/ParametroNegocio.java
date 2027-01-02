package negocio;

import dao.ParametroDAO;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.SQLException;
import java.util.List;
import java.util.Locale;
import modelo.ParametroSistema;
import modelo.SesionUsuario;

public class ParametroNegocio {

    public static final String CLAVE_DIAS_MAX_PRESTAMO = "DIAS_MAX_PRESTAMO";
    public static final String CLAVE_HORAS_VIGENCIA_RESERVA = "HORAS_VIGENCIA_RESERVA";
    public static final String CLAVE_TARIFA_DIARIA_MORA = "TARIFA_DIARIA_MORA";
    public static final String CLAVE_MAX_OPERACIONES_ACTIVAS = "MAX_OPERACIONES_ACTIVAS";

    private final ParametroDAO parametroDAO;

    public ParametroNegocio() {
        this(new ParametroDAO());
    }

    public ParametroNegocio(ParametroDAO parametroDAO) {
        if (parametroDAO == null) {
            throw new IllegalArgumentException("El DAO de parámetros no puede ser nulo.");
        }
        this.parametroDAO = parametroDAO;
    }

    public List<ParametroSistema> listar() throws Exception {
        try {
            return parametroDAO.listar();
        } catch (SQLException ex) {
            throw new Exception("Error al consultar parámetros del sistema: " + ex.getMessage(), ex);
        }
    }

    public ParametroSistema buscarPorClave(String clave) throws Exception {
        String claveNorm = normalizarClave(clave);
        try {
            return parametroDAO.buscarPorClave(claveNorm);
        } catch (SQLException ex) {
            throw new Exception("Error al consultar el parámetro " + claveNorm + ": " + ex.getMessage(), ex);
        }
    }

    public int obtenerEntero(String clave, int porDefecto) throws Exception {
        ParametroSistema p = buscarPorClave(clave);
        if (p == null || p.getValor() == null) {
            return porDefecto;
        }
        try {
            return Integer.parseInt(p.getValor().trim());
        } catch (NumberFormatException ex) {
            return porDefecto;
        }
    }

    public BigDecimal obtenerDecimal(String clave, BigDecimal porDefecto) throws Exception {
        ParametroSistema p = buscarPorClave(clave);
        if (p == null || p.getValor() == null) {
            return porDefecto;
        }
        try {
            return new BigDecimal(p.getValor().trim());
        } catch (NumberFormatException ex) {
            return porDefecto;
        }
    }

    public boolean actualizarValor(SesionUsuario sesion, String clave, String nuevoValor) throws Exception {
        if (sesion == null || !sesion.esAdmin()) {
            throw new IllegalArgumentException("Solo un administrador puede modificar los parámetros del sistema.");
        }
        String claveNorm = normalizarClave(clave);
        String valorLimpio = nuevoValor == null ? "" : nuevoValor.trim();
        if (valorLimpio.isEmpty()) {
            throw new IllegalArgumentException("El valor del parámetro no puede estar vacío.");
        }
        if (valorLimpio.length() > 100) {
            throw new IllegalArgumentException("El valor del parámetro no puede exceder los 100 caracteres.");
        }

        try {
            ParametroSistema actual = parametroDAO.buscarPorClave(claveNorm);
            if (actual == null) {
                throw new IllegalArgumentException("El parámetro '" + claveNorm + "' no existe.");
            }
            String valorValidado = validarYFormatearValor(claveNorm, actual.getTipoDato(), valorLimpio);
            return parametroDAO.actualizarValor(claveNorm, valorValidado);
        } catch (SQLException ex) {
            throw new Exception("No se pudo actualizar el parámetro: " + ex.getMessage(), ex);
        }
    }

    private String normalizarClave(String clave) {
        String c = clave == null ? "" : clave.trim().toUpperCase(Locale.ROOT);
        if (c.isEmpty()) {
            throw new IllegalArgumentException("La clave del parámetro es obligatoria.");
        }
        return c;
    }

    private String validarYFormatearValor(String clave, String tipoDato, String valor) {
        String tipo = tipoDato == null ? "STRING" : tipoDato.trim().toUpperCase(Locale.ROOT);
        return switch (tipo) {
            case "INTEGER" -> validarEntero(clave, valor);
            case "NUMERIC" -> validarDecimal(clave, valor);
            case "BOOLEAN" -> validarBooleano(valor);
            default -> valor;
        };
    }

    private String validarEntero(String clave, String valor) {
        int numero;
        try {
            numero = Integer.parseInt(valor);
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("El parámetro '" + clave + "' requiere un número entero.");
        }
        if (CLAVE_DIAS_MAX_PRESTAMO.equals(clave) && (numero < 1 || numero > 365)) {
            throw new IllegalArgumentException("DIAS_MAX_PRESTAMO debe estar entre 1 y 365 días.");
        }
        if (CLAVE_HORAS_VIGENCIA_RESERVA.equals(clave) && (numero < 1 || numero > 720)) {
            throw new IllegalArgumentException("HORAS_VIGENCIA_RESERVA debe estar entre 1 y 720 horas.");
        }
        if (CLAVE_MAX_OPERACIONES_ACTIVAS.equals(clave) && (numero < 1 || numero > 20)) {
            throw new IllegalArgumentException("MAX_OPERACIONES_ACTIVAS debe estar entre 1 y 20.");
        }
        if (numero < 0) {
            throw new IllegalArgumentException("El parámetro '" + clave + "' no puede ser negativo.");
        }
        return String.valueOf(numero);
    }

    private String validarDecimal(String clave, String valor) {
        BigDecimal numero;
        try {
            numero = new BigDecimal(valor);
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("El parámetro '" + clave + "' requiere un valor decimal válido.");
        }
        if (CLAVE_TARIFA_DIARIA_MORA.equals(clave) && numero.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("TARIFA_DIARIA_MORA debe ser mayor que 0.00.");
        }
        if (numero.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("El parámetro '" + clave + "' no puede ser negativo.");
        }
        return numero.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }

    private String validarBooleano(String valor) {
        String lower = valor.toLowerCase(Locale.ROOT);
        if (!"true".equals(lower) && !"false".equals(lower)) {
            throw new IllegalArgumentException("El parámetro requiere 'true' o 'false'.");
        }
        return lower;
    }
}
