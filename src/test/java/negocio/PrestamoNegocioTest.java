package negocio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dao.PrestamoDAO;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import modelo.Multa;
import modelo.Prestamo;
import modelo.ResultadoDevolucion;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class PrestamoNegocioTest {

    private FakePrestamoDAO fakeDAO;
    private PrestamoNegocio negocio;

    @BeforeEach
    void setUp() {
        fakeDAO = new FakePrestamoDAO();
        negocio = new PrestamoNegocio(fakeDAO);
    }

    @Test
    void constructoresYValidacionDeNulos() {
        assertNotNull(new PrestamoNegocio());
        assertNotNull(new PrestamoNegocio(fakeDAO));
        assertThrows(IllegalArgumentException.class, () -> new PrestamoNegocio(null));
        assertThrows(IllegalArgumentException.class, () -> new PrestamoNegocio(fakeDAO, null));
    }

    @Test
    void rn06CalculaFechaLimiteConParametroPorDefectoYPersonalizado() throws Exception {
        fakeDAO.addLector(1, "HABILITADO", true);
        fakeDAO.addEjemplar(10, "DISPONIBLE", true, "BUENO");
        fakeDAO.addEjemplar(11, "DISPONIBLE", true, "BUENO");

        LocalDateTime fecha = LocalDateTime.of(2027, 1, 2, 10, 0);
        int idDefault = negocio.registrarPrestamo(1, 10, 1, fecha, "  entrega normal  ");
        Prestamo p1 = fakeDAO.buscarPorId(idDefault);
        assertEquals(fecha.toLocalDate().plusDays(14), p1.getFechaLimite());
        assertEquals("entrega normal", p1.getObservaciones());
        assertEquals("PRESTADO", fakeDAO.ejemplares.get(10).estadoCirculacion);

        fakeDAO.parametrosEnteros.put(PrestamoNegocio.CLAVE_DIAS_MAX_PRESTAMO, 7);
        int idCustom = negocio.registrarPrestamo(1, 11, 1, fecha, null);
        Prestamo p2 = fakeDAO.buscarPorId(idCustom);
        assertEquals(fecha.toLocalDate().plusDays(7), p2.getFechaLimite());
        assertNull(p2.getObservaciones());
    }

    @Test
    void rn02RechazaLectorMorosoSuspendidoInactivoOConMultaPendiente() {
        fakeDAO.addLector(1, "MOROSO", true);
        fakeDAO.addLector(2, "SUSPENDIDO", true);
        fakeDAO.addLector(3, "HABILITADO", false);
        fakeDAO.addLector(4, "HABILITADO", true);
        fakeDAO.addMultaPendiente(4, 99, new BigDecimal("1.50"), new BigDecimal("3.00"));
        fakeDAO.addEjemplar(10, "DISPONIBLE", true, "BUENO");

        LocalDateTime ahora = LocalDateTime.of(2027, 1, 2, 11, 0);
        assertThrows(IllegalArgumentException.class, () -> negocio.registrarPrestamo(1, 10, 1, ahora, null));
        assertThrows(IllegalArgumentException.class, () -> negocio.registrarPrestamo(2, 10, 1, ahora, null));
        assertThrows(IllegalArgumentException.class, () -> negocio.registrarPrestamo(3, 10, 1, ahora, null));
        IllegalArgumentException exMulta = assertThrows(IllegalArgumentException.class,
                () -> negocio.registrarPrestamo(4, 10, 1, ahora, null));
        assertTrue(exMulta.getMessage().toLowerCase(Locale.ROOT).contains("multa"));
    }

    @Test
    void rn03PermiteTerceraOperacionYRechazaCuarta() throws Exception {
        fakeDAO.addLector(1, "HABILITADO", true);
        fakeDAO.addEjemplar(10, "DISPONIBLE", true, "BUENO");
        fakeDAO.addEjemplar(11, "DISPONIBLE", true, "BUENO");
        fakeDAO.addEjemplar(12, "DISPONIBLE", true, "BUENO");
        fakeDAO.addEjemplar(13, "DISPONIBLE", true, "BUENO");

        LocalDateTime ahora = LocalDateTime.of(2027, 1, 2, 12, 0);
        assertTrue(negocio.registrarPrestamo(1, 10, 1, ahora, null) > 0);
        assertTrue(negocio.registrarPrestamo(1, 11, 1, ahora, null) > 0);
        assertTrue(negocio.registrarPrestamo(1, 12, 1, ahora, null) > 0);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> negocio.registrarPrestamo(1, 13, 1, ahora, null));
        assertTrue(ex.getMessage().contains("3"));
        assertEquals("DISPONIBLE", fakeDAO.ejemplares.get(13).estadoCirculacion);
    }

    @Test
    void rn03Yrn05PermiteConvertirReservaPropiaInclusoConTopeAlcanzado() throws Exception {
        fakeDAO.addLector(1, "HABILITADO", true);
        fakeDAO.addEjemplar(10, "DISPONIBLE", true, "BUENO");
        fakeDAO.addEjemplar(11, "DISPONIBLE", true, "BUENO");
        fakeDAO.addEjemplar(12, "RESERVADO", true, "BUENO");

        LocalDateTime ahora = LocalDateTime.of(2027, 1, 2, 12, 0);
        negocio.registrarPrestamo(1, 10, 1, ahora, null);
        negocio.registrarPrestamo(1, 11, 1, ahora, null);
        fakeDAO.addReserva(50, 1, 12, ahora.plusHours(24), "ACTIVA");

        int idPrestamo = negocio.registrarPrestamo(1, 12, 1, ahora, "Atiende reserva");
        Prestamo p = fakeDAO.buscarPorId(idPrestamo);
        assertEquals(Integer.valueOf(50), p.getIdReserva());
        assertEquals("ATENDIDA", fakeDAO.reservas.get(50).estado);
        assertEquals("PRESTADO", fakeDAO.ejemplares.get(12).estadoCirculacion);
    }

    @Test
    void rn05RechazaEjemplarReservadoPorOtroPrestadoBajaOLibroInactivo() {
        fakeDAO.addLector(1, "HABILITADO", true);
        fakeDAO.addLector(2, "HABILITADO", true);
        fakeDAO.addEjemplar(10, "RESERVADO", true, "BUENO");
        fakeDAO.addEjemplar(11, "PRESTADO", true, "BUENO");
        fakeDAO.addEjemplar(12, "BAJA", true, "DETERIORADO");
        fakeDAO.addEjemplar(13, "DISPONIBLE", false, "BUENO");

        LocalDateTime ahora = LocalDateTime.of(2027, 1, 2, 12, 0);
        fakeDAO.addReserva(60, 2, 10, ahora.plusHours(10), "ACTIVA");

        assertThrows(IllegalArgumentException.class, () -> negocio.registrarPrestamo(1, 10, 1, ahora, null));
        assertThrows(IllegalArgumentException.class, () -> negocio.registrarPrestamo(1, 11, 1, ahora, null));
        assertThrows(IllegalArgumentException.class, () -> negocio.registrarPrestamo(1, 12, 1, ahora, null));
        assertThrows(IllegalArgumentException.class, () -> negocio.registrarPrestamo(1, 13, 1, ahora, null));
    }

    @Test
    void rn04ExpiraReservaVencidaDentroDeLaTransaccionDePrestamo() throws Exception {
        fakeDAO.addLector(1, "HABILITADO", true);
        fakeDAO.addLector(2, "HABILITADO", true);
        fakeDAO.addEjemplar(10, "RESERVADO", true, "BUENO");

        LocalDateTime ahora = LocalDateTime.of(2027, 1, 5, 12, 0);
        fakeDAO.addReserva(70, 2, 10, ahora.minusHours(2), "ACTIVA");

        int idPrestamo = negocio.registrarPrestamo(1, 10, 1, ahora, "Reserva ya expirada");
        assertTrue(idPrestamo > 0);
        assertEquals("VENCIDA", fakeDAO.reservas.get(70).estado);
        assertEquals("PRESTADO", fakeDAO.ejemplares.get(10).estadoCirculacion);
    }

    @Test
    void rn07DevolucionATiempoNoGeneraMultaYLiberaEjemplar() throws Exception {
        fakeDAO.addLector(1, "HABILITADO", true);
        fakeDAO.addEjemplar(10, "DISPONIBLE", true, "NUEVO");

        LocalDateTime salida = LocalDateTime.of(2027, 1, 1, 9, 0);
        int idPrestamo = negocio.registrarPrestamo(1, 10, 1, salida, null);

        LocalDateTime retorno = salida.plusDays(14);
        ResultadoDevolucion res = negocio.registrarDevolucion(idPrestamo, 2, retorno, "BUENO", false, "Sin daños");

        assertFalse(res.isGeneroMulta());
        assertEquals(0, res.getDiasRetraso());
        assertNull(res.getMultaGenerada());
        assertEquals("DISPONIBLE", res.getEstadoFinalEjemplar());
        assertEquals("DEVUELTO", fakeDAO.buscarPorId(idPrestamo).getEstado());
        assertEquals("DISPONIBLE", fakeDAO.ejemplares.get(10).estadoCirculacion);
        assertEquals("BUENO", fakeDAO.ejemplares.get(10).estadoConservacion);
        assertEquals("HABILITADO", fakeDAO.lectores.get(1).estado);
        assertTrue(fakeDAO.multas.isEmpty());
    }

    @Test
    void rn07DevolucionConSeisDiasDeRetrasoGeneraMultaYMarcaMoroso() throws Exception {
        fakeDAO.addLector(1, "HABILITADO", true);
        fakeDAO.addEjemplar(10, "DISPONIBLE", true, "BUENO");

        LocalDateTime salida = LocalDateTime.of(2027, 1, 1, 9, 0);
        int idPrestamo = negocio.registrarPrestamo(1, 10, 1, salida, null);

        LocalDateTime retorno = salida.plusDays(20); // 14 límite + 6 retraso
        ResultadoDevolucion res = negocio.registrarDevolucion(idPrestamo, 2, retorno, "REGULAR", false, "Retraso");

        assertTrue(res.isGeneroMulta());
        assertEquals(6, res.getDiasRetraso());
        assertNotNull(res.getMultaGenerada());
        assertEquals(new BigDecimal("1.50"), res.getMultaGenerada().getTarifaAplicada());
        assertEquals(new BigDecimal("9.00"), res.getMultaGenerada().getMontoTotal());
        assertEquals("PENDIENTE", res.getMultaGenerada().getEstado());
        assertTrue(res.getMultaGenerada().getIdMulta() > 0);
        assertEquals("MOROSO", fakeDAO.lectores.get(1).estado);
        assertEquals("REGULAR", fakeDAO.ejemplares.get(10).estadoConservacion);
    }

    @Test
    void rn07DevolucionConBajaDeEjemplarPorDeterioro() throws Exception {
        fakeDAO.addLector(1, "HABILITADO", true);
        fakeDAO.addEjemplar(10, "DISPONIBLE", true, "BUENO");

        LocalDateTime salida = LocalDateTime.of(2027, 1, 1, 9, 0);
        int idPrestamo = negocio.registrarPrestamo(1, 10, 1, salida, null);

        ResultadoDevolucion res = negocio.registrarDevolucion(
                idPrestamo, 2, salida.plusDays(5), "DETERIORADO", true, "Hojas desprendidas");

        assertFalse(res.isGeneroMulta());
        assertEquals("BAJA", res.getEstadoFinalEjemplar());
        assertEquals("BAJA", fakeDAO.ejemplares.get(10).estadoCirculacion);
        assertEquals("DETERIORADO", fakeDAO.ejemplares.get(10).estadoConservacion);
    }

    @Test
    void rn12CambioDeTarifaNoAlteraMultasAnteriores() throws Exception {
        fakeDAO.addLector(1, "HABILITADO", true);
        fakeDAO.addLector(2, "HABILITADO", true);
        fakeDAO.addEjemplar(10, "DISPONIBLE", true, "BUENO");
        fakeDAO.addEjemplar(11, "DISPONIBLE", true, "BUENO");

        LocalDateTime salida = LocalDateTime.of(2027, 1, 1, 9, 0);
        int p1 = negocio.registrarPrestamo(1, 10, 1, salida, null);
        int p2 = negocio.registrarPrestamo(2, 11, 1, salida, null);

        ResultadoDevolucion r1 = negocio.registrarDevolucion(p1, 1, salida.plusDays(16), "BUENO", false, null);
        assertEquals(new BigDecimal("3.00"), r1.getMultaGenerada().getMontoTotal());

        // Cambia tarifa global: debe afectar solo devoluciones futuras
        fakeDAO.parametrosDecimales.put(PrestamoNegocio.CLAVE_TARIFA_DIARIA_MORA, new BigDecimal("2.50"));

        ResultadoDevolucion r2 = negocio.registrarDevolucion(p2, 1, salida.plusDays(16), "BUENO", false, null);
        assertEquals(new BigDecimal("5.00"), r2.getMultaGenerada().getMontoTotal());
        assertEquals(new BigDecimal("1.50"), fakeDAO.multas.get(r1.getMultaGenerada().getIdMulta()).getTarifaAplicada());
        assertEquals(new BigDecimal("3.00"), fakeDAO.multas.get(r1.getMultaGenerada().getIdMulta()).getMontoTotal());
    }

    @Test
    void soportaInyeccionDeEstrategiaDeMoraPersonalizada() throws Exception {
        CalculoMoraStrategy conTope = (dias, tarifa) ->
                tarifa.multiply(BigDecimal.valueOf(Math.min(dias, 3))).setScale(2, RoundingMode.HALF_UP);
        PrestamoNegocio negCustom = new PrestamoNegocio(fakeDAO, conTope);

        BigDecimal monto = negCustom.calcularMontoMulta(
                LocalDate.of(2027, 1, 1),
                LocalDateTime.of(2027, 1, 11, 10, 0),
                new BigDecimal("2.00")
        );
        assertEquals(new BigDecimal("6.00"), monto);
    }

    @ParameterizedTest
    @ValueSource(strings = {"INEXISTENTE", "PERDIDO", "MALO"})
    void rechazaEstadoConservacionInvalidoEnDevolucion(String conservacion) throws Exception {
        fakeDAO.addLector(1, "HABILITADO", true);
        fakeDAO.addEjemplar(10, "DISPONIBLE", true, "BUENO");
        LocalDateTime salida = LocalDateTime.of(2027, 1, 1, 9, 0);
        int id = negocio.registrarPrestamo(1, 10, 1, salida, null);

        assertThrows(IllegalArgumentException.class,
                () -> negocio.registrarDevolucion(id, 1, salida.plusDays(2), conservacion, false, null));
    }

    @Test
    void rechazaDobleDevolucionFechaAnteriorYValidaEntradas() throws Exception {
        fakeDAO.addLector(1, "HABILITADO", true);
        fakeDAO.addEjemplar(10, "DISPONIBLE", true, "BUENO");
        LocalDateTime salida = LocalDateTime.of(2027, 1, 10, 15, 0);
        int id = negocio.registrarPrestamo(1, 10, 1, salida, null);

        assertThrows(IllegalArgumentException.class,
                () -> negocio.registrarDevolucion(id, 1, salida.minusDays(1), "BUENO", false, null));

        negocio.registrarDevolucion(id, 1, salida.plusDays(1), "BUENO", false, null);
        assertThrows(IllegalArgumentException.class,
                () -> negocio.registrarDevolucion(id, 1, salida.plusDays(2), "BUENO", false, null));

        assertThrows(IllegalArgumentException.class, () -> negocio.listar(null, "CANCELADO"));
        assertThrows(IllegalArgumentException.class, () -> negocio.buscarPorId(0));
        assertThrows(IllegalArgumentException.class, () -> negocio.listarActivosPorLector(0));
        assertThrows(IllegalArgumentException.class, () -> negocio.actualizarPrestamosVencidos(null));
    }

    @Test
    void marcaPrestamosVencidosSegunFechaDeCorte() throws Exception {
        fakeDAO.addLector(1, "HABILITADO", true);
        fakeDAO.addEjemplar(10, "DISPONIBLE", true, "BUENO");
        fakeDAO.addEjemplar(11, "DISPONIBLE", true, "BUENO");

        LocalDateTime salida = LocalDateTime.of(2027, 1, 1, 9, 0);
        int p1 = negocio.registrarPrestamo(1, 10, 1, salida, null); // límite 2027-01-15
        int p2 = negocio.registrarPrestamo(1, 11, 1, salida.plusDays(10), null); // límite 2027-01-25

        int actualizados = negocio.actualizarPrestamosVencidos(LocalDate.of(2027, 1, 20));
        assertEquals(1, actualizados);
        assertEquals("VENCIDO", fakeDAO.buscarPorId(p1).getEstado());
        assertEquals("ACTIVO", fakeDAO.buscarPorId(p2).getEstado());
    }

    private static class FakeLector {
        String estado;
        boolean activo;

        FakeLector(String estado, boolean activo) {
            this.estado = estado;
            this.activo = activo;
        }
    }

    private static class FakeEjemplar {
        String estadoCirculacion;
        boolean libroActivo;
        String estadoConservacion;

        FakeEjemplar(String estadoCirculacion, boolean libroActivo, String estadoConservacion) {
            this.estadoCirculacion = estadoCirculacion;
            this.libroActivo = libroActivo;
            this.estadoConservacion = estadoConservacion;
        }
    }

    private static class FakeReserva {
        int idReserva;
        int idLector;
        int idEjemplar;
        LocalDateTime fechaVencimiento;
        String estado;

        FakeReserva(int idReserva, int idLector, int idEjemplar,
                LocalDateTime fechaVencimiento, String estado) {
            this.idReserva = idReserva;
            this.idLector = idLector;
            this.idEjemplar = idEjemplar;
            this.fechaVencimiento = fechaVencimiento;
            this.estado = estado;
        }
    }

    private static class FakePrestamoDAO extends PrestamoDAO {

        final Map<Integer, FakeLector> lectores = new LinkedHashMap<>();
        final Map<Integer, FakeEjemplar> ejemplares = new LinkedHashMap<>();
        final Map<Integer, FakeReserva> reservas = new LinkedHashMap<>();
        final Map<Integer, Prestamo> prestamos = new LinkedHashMap<>();
        final Map<Integer, Multa> multas = new LinkedHashMap<>();
        final Map<String, Integer> parametrosEnteros = new LinkedHashMap<>();
        final Map<String, BigDecimal> parametrosDecimales = new LinkedHashMap<>();
        private int seqPrestamo = 1;
        private int seqMulta = 1;

        void addLector(int id, String estado, boolean activo) {
            lectores.put(id, new FakeLector(estado, activo));
        }

        void addEjemplar(int id, String estadoCirc, boolean libroActivo, String conservacion) {
            ejemplares.put(id, new FakeEjemplar(estadoCirc, libroActivo, conservacion));
        }

        void addReserva(int id, int idLector, int idEjemplar, LocalDateTime vencimiento, String estado) {
            reservas.put(id, new FakeReserva(id, idLector, idEjemplar, vencimiento, estado));
        }

        void addMultaPendiente(int idLector, int idPrestamo, BigDecimal tarifa, BigDecimal monto) {
            int id = seqMulta++;
            Multa m = new Multa(id, idPrestamo, idLector, 2, tarifa, monto,
                    "PENDIENTE", LocalDateTime.now(), null, null, null);
            multas.put(id, m);
        }

        @Override
        public List<Prestamo> listar(String filtro, String estado) {
            List<Prestamo> res = new ArrayList<>();
            for (Prestamo p : prestamos.values()) {
                if (estado == null || estado.equals(p.getEstado())) {
                    res.add(p);
                }
            }
            return res;
        }

        @Override
        public Prestamo buscarPorId(int idPrestamo) {
            return prestamos.get(idPrestamo);
        }

        @Override
        public List<Prestamo> listarActivosPorLector(int idLector) {
            List<Prestamo> res = new ArrayList<>();
            for (Prestamo p : prestamos.values()) {
                if (p.getIdLector() == idLector
                        && ("ACTIVO".equals(p.getEstado()) || "VENCIDO".equals(p.getEstado()))) {
                    res.add(p);
                }
            }
            return res;
        }

        @Override
        public int obtenerParametroEntero(String clave, int valorPorDefecto) {
            return parametrosEnteros.getOrDefault(clave, valorPorDefecto);
        }

        @Override
        public BigDecimal obtenerParametroDecimal(String clave, BigDecimal valorPorDefecto) {
            return parametrosDecimales.getOrDefault(clave, valorPorDefecto);
        }

        @Override
        public String obtenerEstadoLectorActivo(int idLector) {
            FakeLector l = lectores.get(idLector);
            return (l != null && l.activo) ? l.estado : null;
        }

        @Override
        public int contarMultasPendientes(int idLector) {
            int count = 0;
            for (Multa m : multas.values()) {
                if (m.getIdLector() == idLector && "PENDIENTE".equals(m.getEstado())) {
                    count++;
                }
            }
            return count;
        }

        @Override
        public int contarOperacionesActivas(int idLector, Integer idReservaExcluir) {
            int count = 0;
            for (Prestamo p : prestamos.values()) {
                if (p.getIdLector() == idLector
                        && ("ACTIVO".equals(p.getEstado()) || "VENCIDO".equals(p.getEstado()))) {
                    count++;
                }
            }
            for (FakeReserva r : reservas.values()) {
                if (r.idLector == idLector && "ACTIVA".equals(r.estado)
                        && (idReservaExcluir == null || r.idReserva != idReservaExcluir)) {
                    count++;
                }
            }
            return count;
        }

        @Override
        public int[] buscarReservaActivaVigenteDeEjemplar(int idEjemplar, LocalDateTime ahora) {
            for (FakeReserva r : reservas.values()) {
                if (r.idEjemplar == idEjemplar && "ACTIVA".equals(r.estado)
                        && !r.fechaVencimiento.isBefore(ahora)) {
                    return new int[]{r.idReserva, r.idLector};
                }
            }
            return null;
        }

        @Override
        public int marcarPrestamosVencidos(LocalDate fechaCorte) {
            int n = 0;
            for (Prestamo p : prestamos.values()) {
                if ("ACTIVO".equals(p.getEstado()) && p.getFechaLimite().isBefore(fechaCorte)) {
                    p.setEstado("VENCIDO");
                    n++;
                }
            }
            return n;
        }

        @Override
        public int registrarPrestamoTransaccional(int idLector, int idEjemplar, int idUsuarioSalida,
                LocalDateTime fechaPrestamo, LocalDate fechaLimite, String observaciones,
                int maxOperacionesActivas) throws SQLException {
            FakeLector lec = lectores.get(idLector);
            if (lec == null || !lec.activo || !"HABILITADO".equals(lec.estado)) {
                throw new IllegalArgumentException("Lector no habilitado.");
            }
            if (contarMultasPendientes(idLector) > 0) {
                throw new IllegalArgumentException("Lector con multas pendientes.");
            }
            FakeEjemplar ej = ejemplares.get(idEjemplar);
            if (ej == null || !ej.libroActivo) {
                throw new IllegalArgumentException("Ejemplar o libro inválido.");
            }

            // Expira reservas vencidas del ejemplar
            for (FakeReserva r : reservas.values()) {
                if (r.idEjemplar == idEjemplar && "ACTIVA".equals(r.estado)
                        && r.fechaVencimiento.isBefore(fechaPrestamo)) {
                    r.estado = "VENCIDA";
                    if ("RESERVADO".equals(ej.estadoCirculacion)) {
                        ej.estadoCirculacion = "DISPONIBLE";
                    }
                }
            }

            Integer idReservaAtendida = null;
            if ("RESERVADO".equals(ej.estadoCirculacion)) {
                FakeReserva activa = null;
                for (FakeReserva r : reservas.values()) {
                    if (r.idEjemplar == idEjemplar && "ACTIVA".equals(r.estado)) {
                        activa = r;
                        break;
                    }
                }
                if (activa == null || activa.idLector != idLector) {
                    throw new IllegalArgumentException("El ejemplar está reservado por otro lector.");
                }
                idReservaAtendida = activa.idReserva;
                activa.estado = "ATENDIDA";
            } else if (!"DISPONIBLE".equals(ej.estadoCirculacion)) {
                throw new IllegalArgumentException("Ejemplar no disponible: " + ej.estadoCirculacion);
            }

            if (contarOperacionesActivas(idLector, idReservaAtendida) >= maxOperacionesActivas) {
                throw new IllegalArgumentException("Tope máximo alcanzado.");
            }

            int id = seqPrestamo++;
            Prestamo p = new Prestamo(id, idLector, idEjemplar, idReservaAtendida,
                    idUsuarioSalida, null, fechaPrestamo, fechaLimite, null, "ACTIVO", observaciones);
            prestamos.put(id, p);
            ej.estadoCirculacion = "PRESTADO";
            return id;
        }

        @Override
        public boolean registrarDevolucionAtomica(int idPrestamo, int idUsuarioRetorno,
                LocalDateTime fechaDevolucion, String estadoConservacionFinal,
                boolean marcarEjemplarBaja, String observaciones, Multa multaPendiente) {
            Prestamo p = prestamos.get(idPrestamo);
            if (p == null || "DEVUELTO".equals(p.getEstado())) {
                throw new IllegalArgumentException("Préstamo no válido para devolución.");
            }
            p.setEstado("DEVUELTO");
            p.setFechaDevolucion(fechaDevolucion);
            p.setIdUsuarioRetorno(idUsuarioRetorno);
            p.setObservaciones(observaciones);

            FakeEjemplar ej = ejemplares.get(p.getIdEjemplar());
            ej.estadoCirculacion = marcarEjemplarBaja ? "BAJA" : "DISPONIBLE";
            if (estadoConservacionFinal != null && !estadoConservacionFinal.isBlank()) {
                ej.estadoConservacion = estadoConservacionFinal;
            }

            if (multaPendiente != null) {
                int idMulta = seqMulta++;
                multaPendiente.setIdMulta(idMulta);
                multas.put(idMulta, multaPendiente);
                FakeLector lec = lectores.get(p.getIdLector());
                if (!"SUSPENDIDO".equals(lec.estado)) {
                    lec.estado = "MOROSO";
                }
            }
            return true;
        }
    }
}
