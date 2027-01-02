package negocio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dao.UsuarioDAO;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import modelo.SesionUsuario;
import modelo.Usuario;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class UsuarioNegocioTest {

    private FakeUsuarioDAO fakeDAO;
    private UsuarioNegocio negocio;
    private SesionUsuario adminSesion;
    private SesionUsuario biblioSesion;
    private SesionUsuario lectorSesion;

    @BeforeEach
    void setUp() {
        fakeDAO = new FakeUsuarioDAO();
        negocio = new UsuarioNegocio(fakeDAO);
        adminSesion = new SesionUsuario(1, "admin", "José Picón", "ADMIN", null);
        biblioSesion = new SesionUsuario(2, "biblio", "Oswaldo Heredia", "BIBLIOTECARIO", null);
        lectorSesion = new SesionUsuario(10, "LEC-001", "Earvin Perales", "LECTOR", "HABILITADO");

        fakeDAO.precargar(1, "admin", "José", "Picón", "ADMIN", true, "admin123");
        fakeDAO.precargar(2, "biblio", "Oswaldo", "Heredia", "BIBLIOTECARIO", true, "biblio123");
    }

    @Test
    void constructoresYValidacionNulo() {
        assertNotNull(new UsuarioNegocio());
        assertThrows(IllegalArgumentException.class, () -> new UsuarioNegocio(null));
    }

    @Test
    void bloqueaOperacionesParaNoAdministradores() {
        assertThrows(IllegalArgumentException.class, () -> negocio.listar(null, true, null, null));
        assertThrows(IllegalArgumentException.class, () -> negocio.listar(biblioSesion, true, null, null));
        assertThrows(IllegalArgumentException.class, () -> negocio.listar(lectorSesion, true, null, null));
        assertThrows(IllegalArgumentException.class, () -> negocio.buscarPorId(biblioSesion, 1));
        assertThrows(IllegalArgumentException.class,
                () -> negocio.registrar(biblioSesion, "nuevo", "Nom", "Ape", "BIBLIOTECARIO", "clave123"));
        assertThrows(IllegalArgumentException.class,
                () -> negocio.actualizar(biblioSesion, 2, "biblio", "Nom", "Ape", "BIBLIOTECARIO", null));
        assertThrows(IllegalArgumentException.class,
                () -> negocio.cambiarEstadoActivo(biblioSesion, 2, false));
    }

    @Test
    void registrarValidoHasheaPasswordYNoExponeHashEnToString() throws Exception {
        int id = negocio.registrar(adminSesion, "  jperez  ", "  Juan  ", "  Pérez  ", "bibliotecario", "claveSegura1");
        Usuario guardado = fakeDAO.obtenerConHash(id);

        assertNotNull(guardado);
        assertEquals("jperez", guardado.getUsername());
        assertEquals("Juan", guardado.getNombres());
        assertEquals("Pérez", guardado.getApellidos());
        assertEquals("BIBLIOTECARIO", guardado.getRol());
        assertTrue(guardado.isActivo());

        String hashEsperado = AutenticacionNegocio.calcularSha256("claveSegura1");
        assertEquals(hashEsperado, guardado.getPasswordHash());
        assertFalse(guardado.toString().contains(hashEsperado));
        assertFalse(guardado.toString().contains("claveSegura1"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   ", "ab", "con espacio", "usuario@mail", "invalid/char"})
    void rechazaUsernameInvalido(String usernameInvalido) {
        assertThrows(IllegalArgumentException.class,
                () -> negocio.registrar(adminSesion, usernameInvalido, "Juan", "Pérez", "BIBLIOTECARIO", "clave123"));
    }

    @Test
    void rechazaCamposInvalidosYDuplicadoInsensibleAMayusculas() {
        assertThrows(IllegalArgumentException.class,
                () -> negocio.registrar(adminSesion, "ADMIN", "Otro", "Admin", "ADMIN", "clave123"));
        assertThrows(IllegalArgumentException.class,
                () -> negocio.registrar(adminSesion, "nuevo1", "  ", "Ape", "BIBLIOTECARIO", "clave123"));
        assertThrows(IllegalArgumentException.class,
                () -> negocio.registrar(adminSesion, "nuevo1", "Nom", "", "BIBLIOTECARIO", "clave123"));
        assertThrows(IllegalArgumentException.class,
                () -> negocio.registrar(adminSesion, "nuevo1", "Nom", "Ape", "LECTOR", "clave123"));
        assertThrows(IllegalArgumentException.class,
                () -> negocio.registrar(adminSesion, "nuevo1", "Nom", "Ape", "BIBLIOTECARIO", "12345"));
        assertThrows(IllegalArgumentException.class,
                () -> negocio.registrar(adminSesion, "nuevo1", "Nom", "Ape", "BIBLIOTECARIO", "   "));
    }

    @Test
    void actualizarConservaPasswordSiQuedaVaciaYActualizaSiTieneNueva() throws Exception {
        String hashOriginal = AutenticacionNegocio.calcularSha256("biblio123");

        assertTrue(negocio.actualizar(adminSesion, 2, "biblio", "Oswaldo", "Heredia N.", "BIBLIOTECARIO", "   "));
        assertFalse(fakeDAO.ultimoActualizarPassword);
        assertEquals(hashOriginal, fakeDAO.obtenerConHash(2).getPasswordHash());
        assertEquals("Heredia N.", fakeDAO.obtenerConHash(2).getApellidos());

        assertThrows(IllegalArgumentException.class,
                () -> negocio.actualizar(adminSesion, 2, "biblio", "Oswaldo", "Heredia", "BIBLIOTECARIO", "123"));

        assertTrue(negocio.actualizar(adminSesion, 2, "biblio", "Oswaldo", "Heredia", "BIBLIOTECARIO", "nuevaClave9"));
        assertTrue(fakeDAO.ultimoActualizarPassword);
        assertEquals(AutenticacionNegocio.calcularSha256("nuevaClave9"), fakeDAO.obtenerConHash(2).getPasswordHash());
    }

    @Test
    void protegeUltimoAdminYAutoBaja() throws Exception {
        // No puede darse de baja a sí mismo
        IllegalArgumentException exSelf = assertThrows(IllegalArgumentException.class,
                () -> negocio.cambiarEstadoActivo(adminSesion, 1, false));
        assertTrue(exSelf.getMessage().toLowerCase(Locale.ROOT).contains("propia"));

        // No puede degradar al único ADMIN activo
        IllegalArgumentException exDemote = assertThrows(IllegalArgumentException.class,
                () -> negocio.actualizar(adminSesion, 1, "admin", "José", "Picón", "BIBLIOTECARIO", null));
        assertTrue(exDemote.getMessage().toLowerCase(Locale.ROOT).contains("último administrador"));

        // Con un segundo ADMIN activo, otro ADMIN puede dar de baja o degradar al primero
        int idAdmin2 = negocio.registrar(adminSesion, "admin2", "Ana", "López", "ADMIN", "admin456");
        SesionUsuario admin2Sesion = new SesionUsuario(idAdmin2, "admin2", "Ana López", "ADMIN", null);

        assertTrue(negocio.cambiarEstadoActivo(admin2Sesion, 1, false));
        assertFalse(fakeDAO.obtenerConHash(1).isActivo());
        assertTrue(negocio.cambiarEstadoActivo(admin2Sesion, 1, true));
        assertTrue(negocio.actualizar(admin2Sesion, 1, "admin", "José", "Picón", "BIBLIOTECARIO", null));
        assertEquals("BIBLIOTECARIO", fakeDAO.obtenerConHash(1).getRol());
    }

    @Test
    void sanitizaHashEnErroresSqlYTraduceDuplicado() {
        String clave = "superPassword";
        String hash = AutenticacionNegocio.calcularSha256(clave);

        fakeDAO.errorInsertar = new SQLException("duplicate key \"usuario_username_key\"", "23505");
        Exception exDup = assertThrows(Exception.class,
                () -> negocio.registrar(adminSesion, "userx", "Nom", "Ape", "BIBLIOTECARIO", clave));
        assertTrue(exDup.getMessage().toLowerCase(Locale.ROOT).contains("usuario"));
        assertFalse(exDup.getMessage().contains(hash));

        fakeDAO.errorInsertar = new SQLException("Fallo con " + hash, "XX000");
        Exception exOtro = assertThrows(Exception.class,
                () -> negocio.registrar(adminSesion, "userx", "Nom", "Ape", "BIBLIOTECARIO", clave));
        assertFalse(exOtro.getMessage().contains(hash));
    }

    @Test
    void filtraPorRolTextoYEstadoActivo() throws Exception {
        negocio.cambiarEstadoActivo(adminSesion, 2, false);
        assertEquals(1, negocio.listar(adminSesion, true, null, null).size());
        assertEquals(2, negocio.listar(adminSesion, false, null, null).size());
        assertEquals(1, negocio.listar(adminSesion, false, "here", "BIBLIOTECARIO").size());
        assertEquals(0, negocio.listar(adminSesion, true, null, "BIBLIOTECARIO").size());
        assertThrows(IllegalArgumentException.class,
                () -> negocio.listar(adminSesion, true, null, "INVENTADO"));
    }

    private static class FakeUsuarioDAO extends UsuarioDAO {

        private final Map<Integer, Usuario> tabla = new LinkedHashMap<>();
        private int seqId = 1;
        boolean ultimoActualizarPassword = false;
        SQLException errorInsertar = null;

        void precargar(int id, String username, String nombres, String apellidos,
                String rol, boolean activo, String password) {
            Usuario u = new Usuario(id, username, AutenticacionNegocio.calcularSha256(password),
                    nombres, apellidos, rol, activo, LocalDateTime.now());
            tabla.put(id, u);
            if (id >= seqId) {
                seqId = id + 1;
            }
        }

        Usuario obtenerConHash(int id) {
            return tabla.get(id);
        }

        private Usuario copiaSinHash(Usuario u) {
            return new Usuario(u.getIdUsuario(), u.getUsername(), null, u.getNombres(),
                    u.getApellidos(), u.getRol(), u.isActivo(), u.getFechaCreacion());
        }

        @Override
        public List<Usuario> listar(boolean soloActivos, String filtro, String rol) {
            String f = filtro == null ? "" : filtro.trim().toLowerCase(Locale.ROOT);
            List<Usuario> res = new ArrayList<>();
            for (Usuario u : tabla.values()) {
                if (soloActivos && !u.isActivo()) {
                    continue;
                }
                if (rol != null && !rol.isBlank() && !rol.equalsIgnoreCase(u.getRol())) {
                    continue;
                }
                if (!f.isEmpty()) {
                    boolean match = u.getUsername().toLowerCase(Locale.ROOT).contains(f)
                            || u.getNombres().toLowerCase(Locale.ROOT).contains(f)
                            || u.getApellidos().toLowerCase(Locale.ROOT).contains(f);
                    if (!match) {
                        continue;
                    }
                }
                res.add(copiaSinHash(u));
            }
            return res;
        }

        @Override
        public Usuario buscarPorId(int idUsuario) {
            Usuario u = tabla.get(idUsuario);
            return u != null ? copiaSinHash(u) : null;
        }

        @Override
        public boolean existeUsername(String username, int idExcluir) {
            for (Usuario u : tabla.values()) {
                if (u.getIdUsuario() != idExcluir && u.getUsername().equalsIgnoreCase(username)) {
                    return true;
                }
            }
            return false;
        }

        @Override
        public int contarAdminsActivos(int idExcluir) {
            int count = 0;
            for (Usuario u : tabla.values()) {
                if (u.getIdUsuario() != idExcluir && u.isActivo() && "ADMIN".equals(u.getRol())) {
                    count++;
                }
            }
            return count;
        }

        @Override
        public int insertar(Usuario u) throws SQLException {
            if (errorInsertar != null) {
                throw errorInsertar;
            }
            int id = seqId++;
            Usuario nuevo = new Usuario(id, u.getUsername(), u.getPasswordHash(),
                    u.getNombres(), u.getApellidos(), u.getRol(), true, LocalDateTime.now());
            tabla.put(id, nuevo);
            return id;
        }

        @Override
        public boolean actualizar(Usuario u, boolean actualizarPassword) {
            ultimoActualizarPassword = actualizarPassword;
            Usuario existente = tabla.get(u.getIdUsuario());
            if (existente == null) {
                return false;
            }
            existente.setUsername(u.getUsername());
            existente.setNombres(u.getNombres());
            existente.setApellidos(u.getApellidos());
            existente.setRol(u.getRol());
            if (actualizarPassword) {
                existente.setPasswordHash(u.getPasswordHash());
            }
            return true;
        }

        @Override
        public boolean cambiarEstadoActivo(int idUsuario, boolean activo) {
            Usuario existente = tabla.get(idUsuario);
            if (existente == null) {
                return false;
            }
            existente.setActivo(activo);
            return true;
        }
    }
}
