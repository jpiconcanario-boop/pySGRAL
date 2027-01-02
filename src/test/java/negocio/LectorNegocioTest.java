package negocio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dao.LectorDAO;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import modelo.Lector;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class LectorNegocioTest {

    private FakeLectorDAO fakeDAO;
    private LectorNegocio negocio;

    @BeforeEach
    void setUp() {
        fakeDAO = new FakeLectorDAO();
        negocio = new LectorNegocio(fakeDAO);
    }

    @Test
    void constructorPorDefectoYValidacionNulo() {
        assertNotNull(new LectorNegocio());
        assertThrows(IllegalArgumentException.class, () -> new LectorNegocio(null));
    }

    @Test
    void registrarValidoGeneraCodigoHashYNormalizaOpcionales() throws Exception {
        int id = negocio.registrar(
                "01234567",
                "  Ana María  ",
                "  Gómez Ruiz ",
                "  Ana.Gomez@UNPRG.EDU.PE  ",
                "   ",
                "",
                "secreto1"
        );

        Lector guardado = fakeDAO.obtenerConHash(id);
        assertNotNull(guardado);
        assertEquals("LEC-001", guardado.getCodigoLector());
        assertEquals("01234567", guardado.getDni());
        assertEquals("Ana María", guardado.getNombres());
        assertEquals("Gómez Ruiz", guardado.getApellidos());
        assertEquals("ana.gomez@unprg.edu.pe", guardado.getCorreo());
        assertNull(guardado.getTelefono());
        assertNull(guardado.getDireccion());
        assertEquals("HABILITADO", guardado.getEstado());
        assertTrue(guardado.isActivo());

        String hashEsperado = AutenticacionNegocio.calcularSha256("secreto1");
        assertEquals(hashEsperado, guardado.getPasswordAcceso());
        assertFalse(guardado.toString().contains(hashEsperado));
        assertFalse(guardado.toString().contains("secreto1"));
    }

    @Test
    void autogeneraCodigoNumericoIncluyendoLectoresDadosDeBaja() throws Exception {
        fakeDAO.precargar(1, "LEC-002", "11111111", "Uno", "Uno", null, "HABILITADO", true);
        fakeDAO.precargar(2, "LEC-009", "22222222", "Nueve", "Nueve", null, "HABILITADO", false);

        int id10 = negocio.registrar("33333333", "Diez", "Diez", null, "999111222", "Chiclayo", "clave123");
        assertEquals("LEC-010", fakeDAO.obtenerConHash(id10).getCodigoLector());

        fakeDAO.darDeBaja(id10);
        int id11 = negocio.registrar("44444444", "Once", "Once", null, null, null, "clave123");
        assertEquals("LEC-011", fakeDAO.obtenerConHash(id11).getCodigoLector());

        fakeDAO.precargar(20, "LEC-099", "55555555", "Noventa", "Nueve", null, "SUSPENDIDO", false);
        int id100 = negocio.registrar("66666666", "Cien", "Cien", null, null, null, "clave123");
        assertEquals("LEC-100", fakeDAO.obtenerConHash(id100).getCodigoLector());
    }

    @Test
    void reintentaGeneracionSiOcurreColision23505EnCodigo() throws Exception {
        fakeDAO.precargar(1, "LEC-001", "11111111", "Primero", "Uno", null, "HABILITADO", true);
        fakeDAO.forzarColisionCodigoRestantes = 2;

        int id = negocio.registrar("22222222", "Segundo", "Dos", "dos@unprg.edu.pe", null, null, "clave123");

        Lector creado = fakeDAO.obtenerConHash(id);
        assertNotNull(creado);
        assertEquals("LEC-002", creado.getCodigoLector());
        assertEquals(3, fakeDAO.intentosInsertar);
    }

    @Test
    void fallaSiSeAgotanReintentosDeColision23505EnCodigo() {
        fakeDAO.forzarColisionCodigoRestantes = 10;

        Exception ex = assertThrows(Exception.class,
                () -> negocio.registrar("22222222", "Segundo", "Dos", null, null, null, "clave123"));

        assertTrue(ex.getMessage().toLowerCase(Locale.ROOT).contains("código"));
        assertEquals(5, fakeDAO.intentosInsertar);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   ", "1234567", "123456789", "1234567a", "12 34567", "abcdefgh"})
    void rechazaDniInvalido(String dniInvalido) {
        assertThrows(IllegalArgumentException.class,
                () -> negocio.registrar(dniInvalido, "Juan", "Pérez", null, null, null, "clave123"));
    }

    @Test
    void rechazaDniNulo() {
        assertThrows(IllegalArgumentException.class,
                () -> negocio.registrar(null, "Juan", "Pérez", null, null, null, "clave123"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"sin-arroba", "a@b", "a@.com", "@dominio.com", "a@dominio.", "a b@dominio.com", "a@dom..com"})
    void rechazaCorreoConFormatoInvalido(String correoInvalido) {
        assertThrows(IllegalArgumentException.class,
                () -> negocio.registrar("71234567", "Juan", "Pérez", correoInvalido, null, null, "clave123"));
    }

    @Test
    void permiteMultiplesLectoresSinCorreo() throws Exception {
        int id1 = negocio.registrar("71234567", "Juan", "Pérez", null, null, null, "clave123");
        int id2 = negocio.registrar("71234568", "María", "López", "   ", null, null, "clave123");

        assertNull(fakeDAO.obtenerConHash(id1).getCorreo());
        assertNull(fakeDAO.obtenerConHash(id2).getCorreo());
    }

    @Test
    void validaUnicidadDeDniYCorreoInsensibleAMayusculas() throws Exception {
        int id1 = negocio.registrar("71234567", "Earvin", "Perales", "eperales@unprg.edu.pe", null, null, "clave123");
        negocio.registrar("72345678", "Ana", "Torres", "ana@unprg.edu.pe", null, null, "clave123");

        // DNI duplicado al registrar
        IllegalArgumentException exDni = assertThrows(IllegalArgumentException.class,
                () -> negocio.registrar("71234567", "Otro", "Usuario", null, null, null, "clave123"));
        assertTrue(exDni.getMessage().contains("DNI"));

        // Correo duplicado con distintas mayúsculas al registrar
        IllegalArgumentException exCorreo = assertThrows(IllegalArgumentException.class,
                () -> negocio.registrar("73456789", "Otro", "Usuario", "EPERALES@UNPRG.EDU.PE", null, null, "clave123"));
        assertTrue(exCorreo.getMessage().toLowerCase(Locale.ROOT).contains("correo"));

        // Duplicado al editar otro lector
        assertThrows(IllegalArgumentException.class,
                () -> negocio.editar(id1, "72345678", "Earvin", "Perales", "eperales@unprg.edu.pe", null, null, null, "HABILITADO"));
        assertThrows(IllegalArgumentException.class,
                () -> negocio.editar(id1, "71234567", "Earvin", "Perales", "ANA@UNPRG.EDU.PE", null, null, null, "HABILITADO"));

        // Editar conservando su propio DNI y correo (incluso con mayúsculas) debe funcionar
        assertTrue(negocio.editar(id1, "71234567", "Earvin", "Perales", "EPERALES@UNPRG.EDU.PE", null, null, "", "HABILITADO"));
        assertEquals("eperales@unprg.edu.pe", fakeDAO.obtenerConHash(id1).getCorreo());
    }

    @Test
    void validaCamposObligatoriosLongitudesYEstados() throws Exception {
        String largo81 = "a".repeat(81);
        String largo101 = "a".repeat(91) + "@unprg.edu";
        String largo16 = "9".repeat(16);
        String largo151 = "d".repeat(151);

        assertThrows(IllegalArgumentException.class,
                () -> negocio.registrar("71234567", "  ", "Pérez", null, null, null, "clave123"));
        assertThrows(IllegalArgumentException.class,
                () -> negocio.registrar("71234567", largo81, "Pérez", null, null, null, "clave123"));
        assertThrows(IllegalArgumentException.class,
                () -> negocio.registrar("71234567", "Juan", "", null, null, null, "clave123"));
        assertThrows(IllegalArgumentException.class,
                () -> negocio.registrar("71234567", "Juan", largo81, null, null, null, "clave123"));
        assertThrows(IllegalArgumentException.class,
                () -> negocio.registrar("71234567", "Juan", "Pérez", largo101, null, null, "clave123"));
        assertThrows(IllegalArgumentException.class,
                () -> negocio.registrar("71234567", "Juan", "Pérez", null, largo16, null, "clave123"));
        assertThrows(IllegalArgumentException.class,
                () -> negocio.registrar("71234567", "Juan", "Pérez", null, null, largo151, "clave123"));

        int id = negocio.registrar("71234567", "Juan", "Pérez", null, null, null, "clave123");
        assertThrows(IllegalArgumentException.class,
                () -> negocio.editar(id, "71234567", "Juan", "Pérez", null, null, null, null, "BLOQUEADO"));
        assertTrue(negocio.editar(id, "71234567", "Juan", "Pérez", null, null, null, null, "MOROSO"));
        assertEquals("MOROSO", fakeDAO.obtenerConHash(id).getEstado());
        assertTrue(negocio.editar(id, "71234567", "Juan", "Pérez", null, null, null, null, "suspendido"));
        assertEquals("SUSPENDIDO", fakeDAO.obtenerConHash(id).getEstado());
    }

    @Test
    void validaPasswordYConservaAnteriorSiLlegaVaciaAlEditar() throws Exception {
        assertThrows(IllegalArgumentException.class,
                () -> negocio.registrar("71234567", "Juan", "Pérez", null, null, null, null));
        assertThrows(IllegalArgumentException.class,
                () -> negocio.registrar("71234567", "Juan", "Pérez", null, null, null, "   "));
        assertThrows(IllegalArgumentException.class,
                () -> negocio.registrar("71234567", "Juan", "Pérez", null, null, null, "12345"));

        int id = negocio.registrar("71234567", "Juan", "Pérez", null, null, null, "clave123");
        String hashOriginal = AutenticacionNegocio.calcularSha256("clave123");

        // Editar con contraseña vacía conserva la anterior
        assertTrue(negocio.editar(id, "71234567", "Juan Carlos", "Pérez", null, "999888777", "Lambayeque", "   ", "HABILITADO"));
        assertFalse(fakeDAO.ultimoActualizarPassword);
        assertEquals(hashOriginal, fakeDAO.obtenerConHash(id).getPasswordAcceso());
        assertEquals("LEC-001", fakeDAO.obtenerConHash(id).getCodigoLector());

        // Editar con contraseña corta falla
        assertThrows(IllegalArgumentException.class,
                () -> negocio.editar(id, "71234567", "Juan Carlos", "Pérez", null, null, null, "abc12", "HABILITADO"));

        // Editar con nueva contraseña válida actualiza hash
        assertTrue(negocio.editar(id, "71234567", "Juan Carlos", "Pérez", null, null, null, "nueva456", "HABILITADO"));
        assertTrue(fakeDAO.ultimoActualizarPassword);
        assertEquals(AutenticacionNegocio.calcularSha256("nueva456"), fakeDAO.obtenerConHash(id).getPasswordAcceso());
    }

    @Test
    void traduceErrores23505SinExponerHash() {
        String clave = "claveSecreta";
        String hash = AutenticacionNegocio.calcularSha256(clave);

        fakeDAO.errorInsertar = new SQLException(
                "duplicate key value violates unique constraint \"lector_dni_key\"", "23505");
        Exception exDni = assertThrows(Exception.class,
                () -> negocio.registrar("71234567", "Juan", "Pérez", null, null, null, clave));
        assertTrue(exDni.getMessage().contains("DNI"));
        assertFalse(exDni.getMessage().contains(hash));

        fakeDAO.errorInsertar = new SQLException(
                "duplicate key value violates unique constraint \"lector_correo_key\"", "23505");
        Exception exCorreo = assertThrows(Exception.class,
                () -> negocio.registrar("71234567", "Juan", "Pérez", "a@b.com", null, null, clave));
        assertTrue(exCorreo.getMessage().toLowerCase(Locale.ROOT).contains("correo"));
        assertFalse(exCorreo.getMessage().contains(hash));

        // Incluso ante un SQL inesperado cuyo mensaje incluya el hash, se oculta
        fakeDAO.errorInsertar = new SQLException("Fallo con valor " + hash, "XX000");
        Exception exOtro = assertThrows(Exception.class,
                () -> negocio.registrar("71234567", "Juan", "Pérez", null, null, null, clave));
        assertFalse(exOtro.getMessage().contains(hash));
    }

    @Test
    void bajaLogicaYReactivacionConservanEstadoYEditarNoCambiaActivo() throws Exception {
        int id = negocio.registrar("71234567", "Juan", "Pérez", null, null, null, "clave123");
        assertTrue(negocio.editar(id, "71234567", "Juan", "Pérez", null, null, null, null, "MOROSO"));

        assertTrue(negocio.darDeBaja(id));
        Lector inactivo = fakeDAO.obtenerConHash(id);
        assertFalse(inactivo.isActivo());
        assertEquals("MOROSO", inactivo.getEstado());

        // Editar estado no debe reactivar al lector
        assertTrue(negocio.editar(id, "71234567", "Juan", "Pérez", null, null, null, null, "SUSPENDIDO"));
        Lector editadoInactivo = fakeDAO.obtenerConHash(id);
        assertFalse(editadoInactivo.isActivo());
        assertEquals("SUSPENDIDO", editadoInactivo.getEstado());

        // Reactivar cambia solo activo y conserva estado
        assertTrue(negocio.reactivar(id));
        Lector reactivado = fakeDAO.obtenerConHash(id);
        assertTrue(reactivado.isActivo());
        assertEquals("SUSPENDIDO", reactivado.getEstado());

        assertThrows(IllegalArgumentException.class, () -> negocio.darDeBaja(0));
        assertThrows(IllegalArgumentException.class, () -> negocio.reactivar(-1));
        assertThrows(IllegalArgumentException.class,
                () -> negocio.editar(0, "71234567", "Juan", "Pérez", null, null, null, null, "HABILITADO"));
    }

    @Test
    void buscarFiltraPorCodigoDniOApellidosYActivo() throws Exception {
        int id1 = negocio.registrar("71234567", "Earvin", "Perales", null, null, null, "clave123");
        negocio.registrar("72345678", "Ana", "Mendoza", null, null, null, "clave123");
        negocio.darDeBaja(id1);

        assertEquals(1, negocio.listar(true).size());
        assertEquals(2, negocio.listar(false).size());
        assertEquals(1, negocio.buscar("LEC-002", true).size());
        assertEquals(0, negocio.buscar("71234567", true).size());
        assertEquals(1, negocio.buscar("71234567", false).size());
        assertEquals(1, negocio.buscar("pera", false).size());
    }

    private static class FakeLectorDAO extends LectorDAO {

        private static final Pattern PATRON_CODIGO_LEC = Pattern.compile("^LEC-(\\d+)$");

        private final Map<Integer, Lector> tabla = new LinkedHashMap<>();
        private int secuenciaId = 1;
        int forzarColisionCodigoRestantes = 0;
        int intentosInsertar = 0;
        boolean ultimoActualizarPassword = false;
        SQLException errorInsertar = null;

        void precargar(int id, String codigo, String dni, String nombres, String apellidos,
                String correo, String estado, boolean activo) {
            Lector l = new Lector(id, codigo, dni, nombres, apellidos, correo, null, null,
                    AutenticacionNegocio.calcularSha256("seed123"), estado, activo, LocalDate.now());
            tabla.put(id, l);
            if (id >= secuenciaId) {
                secuenciaId = id + 1;
            }
        }

        Lector obtenerConHash(int id) {
            return tabla.get(id);
        }

        private Lector copiaSinHash(Lector l) {
            return new Lector(l.getIdLector(), l.getCodigoLector(), l.getDni(), l.getNombres(),
                    l.getApellidos(), l.getCorreo(), l.getTelefono(), l.getDireccion(),
                    null, l.getEstado(), l.isActivo(), l.getFechaRegistro());
        }

        @Override
        public List<Lector> listar(boolean soloActivos) {
            List<Lector> res = new ArrayList<>();
            for (Lector l : tabla.values()) {
                if (!soloActivos || l.isActivo()) {
                    res.add(copiaSinHash(l));
                }
            }
            return res;
        }

        @Override
        public List<Lector> buscar(String criterio, boolean soloActivos) {
            String q = criterio == null ? "" : criterio.trim().toLowerCase(Locale.ROOT);
            if (q.isEmpty()) {
                return listar(soloActivos);
            }
            List<Lector> res = new ArrayList<>();
            for (Lector l : tabla.values()) {
                if (soloActivos && !l.isActivo()) {
                    continue;
                }
                boolean coincide = l.getCodigoLector().toLowerCase(Locale.ROOT).contains(q)
                        || l.getDni().toLowerCase(Locale.ROOT).contains(q)
                        || l.getApellidos().toLowerCase(Locale.ROOT).contains(q);
                if (coincide) {
                    res.add(copiaSinHash(l));
                }
            }
            return res;
        }

        @Override
        public int obtenerSiguienteNumeroCodigo() {
            int max = 0;
            for (Lector l : tabla.values()) {
                Matcher m = PATRON_CODIGO_LEC.matcher(l.getCodigoLector());
                if (m.matches()) {
                    int n = Integer.parseInt(m.group(1));
                    if (n > max) {
                        max = n;
                    }
                }
            }
            return max + 1;
        }

        @Override
        public int insertar(Lector l) throws SQLException {
            intentosInsertar++;
            if (errorInsertar != null) {
                throw errorInsertar;
            }
            if (forzarColisionCodigoRestantes > 0) {
                forzarColisionCodigoRestantes--;
                throw new SQLException(
                        "duplicate key value violates unique constraint \"lector_codigo_lector_key\"", "23505");
            }
            int id = secuenciaId++;
            Lector nuevo = new Lector(id, l.getCodigoLector(), l.getDni(), l.getNombres(),
                    l.getApellidos(), l.getCorreo(), l.getTelefono(), l.getDireccion(),
                    l.getPasswordAcceso(), l.getEstado(), true, LocalDate.now());
            tabla.put(id, nuevo);
            return id;
        }

        @Override
        public boolean actualizar(Lector l, boolean actualizarPassword) {
            ultimoActualizarPassword = actualizarPassword;
            Lector existente = tabla.get(l.getIdLector());
            if (existente == null) {
                return false;
            }
            existente.setDni(l.getDni());
            existente.setNombres(l.getNombres());
            existente.setApellidos(l.getApellidos());
            existente.setCorreo(l.getCorreo());
            existente.setTelefono(l.getTelefono());
            existente.setDireccion(l.getDireccion());
            existente.setEstado(l.getEstado());
            if (actualizarPassword) {
                existente.setPasswordAcceso(l.getPasswordAcceso());
            }
            return true;
        }

        @Override
        public boolean cambiarEstadoActivo(int idLector, boolean activo) {
            Lector existente = tabla.get(idLector);
            if (existente == null) {
                return false;
            }
            existente.setActivo(activo);
            return true;
        }

        @Override
        public boolean existeCodigo(String codigoLector, int idExcluir) {
            for (Lector l : tabla.values()) {
                if (l.getIdLector() != idExcluir && l.getCodigoLector().equals(codigoLector)) {
                    return true;
                }
            }
            return false;
        }

        @Override
        public boolean existeDni(String dni, int idExcluir) {
            for (Lector l : tabla.values()) {
                if (l.getIdLector() != idExcluir && l.getDni().equals(dni)) {
                    return true;
                }
            }
            return false;
        }

        @Override
        public boolean existeCorreo(String correo, int idExcluir) {
            for (Lector l : tabla.values()) {
                if (l.getIdLector() != idExcluir && l.getCorreo() != null
                        && l.getCorreo().equalsIgnoreCase(correo)) {
                    return true;
                }
            }
            return false;
        }
    }
}
