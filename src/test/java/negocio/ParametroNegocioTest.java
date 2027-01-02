package negocio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dao.ParametroDAO;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import modelo.ParametroSistema;
import modelo.SesionUsuario;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ParametroNegocioTest {

    private FakeParametroDAO fakeDAO;
    private ParametroNegocio negocio;
    private SesionUsuario adminSesion;
    private SesionUsuario biblioSesion;

    @BeforeEach
    void setUp() {
        fakeDAO = new FakeParametroDAO();
        negocio = new ParametroNegocio(fakeDAO);
        adminSesion = new SesionUsuario(1, "admin", "José Picón", "ADMIN", null);
        biblioSesion = new SesionUsuario(2, "biblio", "Oswaldo Heredia", "BIBLIOTECARIO", null);

        fakeDAO.precargar(1, "DIAS_MAX_PRESTAMO", "14", "INTEGER", "Plazo máximo");
        fakeDAO.precargar(2, "HORAS_VIGENCIA_RESERVA", "48", "INTEGER", "Vigencia reserva");
        fakeDAO.precargar(3, "TARIFA_DIARIA_MORA", "1.50", "NUMERIC", "Tarifa mora");
        fakeDAO.precargar(4, "MAX_OPERACIONES_ACTIVAS", "3", "INTEGER", "Tope operaciones");
        fakeDAO.precargar(5, "MODO_MANTENIMIENTO", "false", "BOOLEAN", "Bandera");
        fakeDAO.precargar(6, "NOMBRE_BIBLIOTECA", "UNPRG", "STRING", "Nombre");
    }

    @Test
    void constructoresYValidacionNulo() {
        assertNotNull(new ParametroNegocio());
        assertThrows(IllegalArgumentException.class, () -> new ParametroNegocio(null));
    }

    @Test
    void consultaYConversionesTipadas() throws Exception {
        assertEquals(6, negocio.listar().size());
        assertEquals(14, negocio.obtenerEntero("dias_max_prestamo", 7));
        assertEquals(7, negocio.obtenerEntero("NO_EXISTE", 7));
        assertEquals(new BigDecimal("1.50"), negocio.obtenerDecimal("TARIFA_DIARIA_MORA", BigDecimal.ONE));
        assertEquals(BigDecimal.TEN, negocio.obtenerDecimal("NO_EXISTE", BigDecimal.TEN));
    }

    @Test
    void soloAdminPuedeModificarParametros() {
        assertThrows(IllegalArgumentException.class,
                () -> negocio.actualizarValor(null, "DIAS_MAX_PRESTAMO", "10"));
        assertThrows(IllegalArgumentException.class,
                () -> negocio.actualizarValor(biblioSesion, "DIAS_MAX_PRESTAMO", "10"));
    }

    @Test
    void actualizaTiposValidosYNormalizaEscalaDecimal() throws Exception {
        assertTrue(negocio.actualizarValor(adminSesion, "dias_max_prestamo", "21"));
        assertEquals("21", fakeDAO.buscarPorClave("DIAS_MAX_PRESTAMO").getValor());

        assertTrue(negocio.actualizarValor(adminSesion, "HORAS_VIGENCIA_RESERVA", "72"));
        assertEquals("72", fakeDAO.buscarPorClave("HORAS_VIGENCIA_RESERVA").getValor());

        assertTrue(negocio.actualizarValor(adminSesion, "MAX_OPERACIONES_ACTIVAS", "5"));
        assertEquals("5", fakeDAO.buscarPorClave("MAX_OPERACIONES_ACTIVAS").getValor());

        assertTrue(negocio.actualizarValor(adminSesion, "TARIFA_DIARIA_MORA", "2.5"));
        assertEquals("2.50", fakeDAO.buscarPorClave("TARIFA_DIARIA_MORA").getValor());

        assertTrue(negocio.actualizarValor(adminSesion, "MODO_MANTENIMIENTO", "TRUE"));
        assertEquals("true", fakeDAO.buscarPorClave("MODO_MANTENIMIENTO").getValor());

        assertTrue(negocio.actualizarValor(adminSesion, "NOMBRE_BIBLIOTECA", "  Biblioteca Central  "));
        assertEquals("Biblioteca Central", fakeDAO.buscarPorClave("NOMBRE_BIBLIOTECA").getValor());
    }

    @Test
    void rechazaValoresFueraDeRangoOFormatoInvalido() {
        assertThrows(IllegalArgumentException.class,
                () -> negocio.actualizarValor(adminSesion, "INEXISTENTE", "10"));
        assertThrows(IllegalArgumentException.class,
                () -> negocio.actualizarValor(adminSesion, "DIAS_MAX_PRESTAMO", "  "));
        assertThrows(IllegalArgumentException.class,
                () -> negocio.actualizarValor(adminSesion, "DIAS_MAX_PRESTAMO", "abc"));
        assertThrows(IllegalArgumentException.class,
                () -> negocio.actualizarValor(adminSesion, "DIAS_MAX_PRESTAMO", "0"));
        assertThrows(IllegalArgumentException.class,
                () -> negocio.actualizarValor(adminSesion, "DIAS_MAX_PRESTAMO", "400"));
        assertThrows(IllegalArgumentException.class,
                () -> negocio.actualizarValor(adminSesion, "HORAS_VIGENCIA_RESERVA", "0"));
        assertThrows(IllegalArgumentException.class,
                () -> negocio.actualizarValor(adminSesion, "HORAS_VIGENCIA_RESERVA", "900"));
        assertThrows(IllegalArgumentException.class,
                () -> negocio.actualizarValor(adminSesion, "MAX_OPERACIONES_ACTIVAS", "0"));
        assertThrows(IllegalArgumentException.class,
                () -> negocio.actualizarValor(adminSesion, "MAX_OPERACIONES_ACTIVAS", "25"));
        assertThrows(IllegalArgumentException.class,
                () -> negocio.actualizarValor(adminSesion, "TARIFA_DIARIA_MORA", "0"));
        assertThrows(IllegalArgumentException.class,
                () -> negocio.actualizarValor(adminSesion, "TARIFA_DIARIA_MORA", "-1.00"));
        assertThrows(IllegalArgumentException.class,
                () -> negocio.actualizarValor(adminSesion, "TARIFA_DIARIA_MORA", "caro"));
        assertThrows(IllegalArgumentException.class,
                () -> negocio.actualizarValor(adminSesion, "MODO_MANTENIMIENTO", "si"));
    }

    private static class FakeParametroDAO extends ParametroDAO {

        private final Map<String, ParametroSistema> tabla = new LinkedHashMap<>();

        void precargar(int id, String clave, String valor, String tipoDato, String descripcion) {
            tabla.put(clave, new ParametroSistema(id, clave, valor, tipoDato, descripcion, LocalDateTime.now()));
        }

        @Override
        public List<ParametroSistema> listar() {
            return new ArrayList<>(tabla.values());
        }

        @Override
        public ParametroSistema buscarPorClave(String clave) {
            return tabla.get(clave);
        }

        @Override
        public boolean actualizarValor(String clave, String nuevoValor) {
            ParametroSistema p = tabla.get(clave);
            if (p == null) {
                return false;
            }
            p.setValor(nuevoValor);
            p.setFechaActualizacion(LocalDateTime.now());
            return true;
        }
    }
}
