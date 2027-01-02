package negocio;

import dao.PrestamoDAO;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import modelo.Multa;
import modelo.Prestamo;
import modelo.ResultadoDevolucion;

public class PrestamoNegocio {

    public static final String CLAVE_DIAS_MAX_PRESTAMO = "DIAS_MAX_PRESTAMO";
    public static final String CLAVE_TARIFA_DIARIA_MORA = "TARIFA_DIARIA_MORA";
    public static final String CLAVE_MAX_OPERACIONES = "MAX_OPERACIONES_ACTIVAS";

    public static final int DEFAULT_DIAS_MAX_PRESTAMO = 14;
    public static final int DEFAULT_MAX_OPERACIONES = 3;
    public static final BigDecimal DEFAULT_TARIFA_MORA = new BigDecimal("1.50");

    public static final String ESTADO_ACTIVO = "ACTIVO";
    public static final String ESTADO_DEVUELTO = "DEVUELTO";
    public static final String ESTADO_VENCIDO = "VENCIDO";

    private static final Set<String> ESTADOS_PRESTAMO = Set.of(
            ESTADO_ACTIVO, ESTADO_DEVUELTO, ESTADO_VENCIDO
    );
    private static final Set<String> ESTADOS_CONSERVACION = Set.of(
            "NUEVO", "BUENO", "REGULAR", "DETERIORADO"
    );

    private final PrestamoDAO prestamoDAO;
    private final CalculoMoraStrategy moraStrategy;

    public PrestamoNegocio() {
        this(new PrestamoDAO(), new MoraDiariaLinealStrategy());
    }

    public PrestamoNegocio(PrestamoDAO prestamoDAO) {
        this(prestamoDAO, new MoraDiariaLinealStrategy());
    }

    public PrestamoNegocio(PrestamoDAO prestamoDAO, CalculoMoraStrategy moraStrategy) {
        if (prestamoDAO == null) {
            throw new IllegalArgumentException("El DAO de préstamo no puede ser nulo.");
        }
        if (moraStrategy == null) {
            throw new IllegalArgumentException("La estrategia de cálculo de mora no puede ser nula.");
        }
        this.prestamoDAO = prestamoDAO;
        this.moraStrategy = moraStrategy;
    }

    public List<Prestamo> listar(String filtro, String estado) throws Exception {
        String estadoNorm = null;
        if (estado != null && !estado.isBlank()) {
            estadoNorm = estado.trim().toUpperCase(Locale.ROOT);
            if (!ESTADOS_PRESTAMO.contains(estadoNorm)) {
                throw new IllegalArgumentException("Estado de préstamo no válido.");
            }
        }
        try {
            return prestamoDAO.listar(filtro, estadoNorm);
        } catch (SQLException ex) {
            throw new Exception("Error al consultar préstamos: " + ex.getMessage(), ex);
        }
    }

    public Prestamo buscarPorId(int idPrestamo) throws Exception {
        if (idPrestamo <= 0) {
            throw new IllegalArgumentException("Identificador de préstamo inválido.");
        }
        try {
            return prestamoDAO.buscarPorId(idPrestamo);
        } catch (SQLException ex) {
            throw new Exception("Error al consultar el préstamo: " + ex.getMessage(), ex);
        }
    }

    public List<Prestamo> listarActivosPorLector(int idLector) throws Exception {
        if (idLector <= 0) {
            throw new IllegalArgumentException("Seleccione un lector válido.");
        }
        try {
            return prestamoDAO.listarActivosPorLector(idLector);
        } catch (SQLException ex) {
            throw new Exception("Error al consultar préstamos activos del lector: " + ex.getMessage(), ex);
        }
    }

    public int actualizarPrestamosVencidos() throws Exception {
        return actualizarPrestamosVencidos(LocalDate.now());
    }

    public int actualizarPrestamosVencidos(LocalDate fechaCorte) throws Exception {
        if (fechaCorte == null) {
            throw new IllegalArgumentException("La fecha de corte es obligatoria.");
        }
        try {
            return prestamoDAO.marcarPrestamosVencidos(fechaCorte);
        } catch (SQLException ex) {
            throw new Exception("Error al actualizar préstamos vencidos: " + ex.getMessage(), ex);
        }
    }

    public LocalDate calcularFechaLimite(LocalDateTime fechaPrestamo, int diasMaxPrestamo) {
        if (fechaPrestamo == null) {
            throw new IllegalArgumentException("La fecha de préstamo es obligatoria.");
        }
        if (diasMaxPrestamo <= 0) {
            throw new IllegalArgumentException("El plazo máximo de préstamo debe ser mayor que cero.");
        }
        return fechaPrestamo.toLocalDate().plusDays(diasMaxPrestamo);
    }

    public int calcularDiasRetraso(LocalDate fechaLimite, LocalDateTime fechaDevolucion) {
        if (fechaLimite == null || fechaDevolucion == null) {
            throw new IllegalArgumentException("Las fechas límite y de devolución son obligatorias.");
        }
        long dias = ChronoUnit.DAYS.between(fechaLimite, fechaDevolucion.toLocalDate());
        return (int) Math.max(0L, dias);
    }

    public BigDecimal calcularMontoMulta(LocalDate fechaLimite, LocalDateTime fechaDevolucion,
            BigDecimal tarifaDiaria) {
        if (tarifaDiaria == null || tarifaDiaria.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("La tarifa diaria de mora no es válida.");
        }
        int diasRetraso = calcularDiasRetraso(fechaLimite, fechaDevolucion);
        if (diasRetraso <= 0) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        return moraStrategy.calcular(diasRetraso, tarifaDiaria)
                .setScale(2, RoundingMode.HALF_UP);
    }

    public int registrarPrestamo(int idLector, int idEjemplar, int idUsuarioSalida,
            String observaciones) throws Exception {
        return registrarPrestamo(idLector, idEjemplar, idUsuarioSalida, LocalDateTime.now(), observaciones);
    }

    public int registrarPrestamo(int idLector, int idEjemplar, int idUsuarioSalida,
            LocalDateTime fechaPrestamo, String observaciones) throws Exception {
        if (idLector <= 0) {
            throw new IllegalArgumentException("Seleccione un lector válido.");
        }
        if (idEjemplar <= 0) {
            throw new IllegalArgumentException("Seleccione un ejemplar válido.");
        }
        if (idUsuarioSalida <= 0) {
            throw new IllegalArgumentException("Usuario operador inválido.");
        }
        if (fechaPrestamo == null) {
            throw new IllegalArgumentException("La fecha de préstamo es obligatoria.");
        }
        String obs = observaciones == null || observaciones.trim().isEmpty() ? null : observaciones.trim();

        try {
            // Validar estado y morosidad del lector
            String estadoLector = prestamoDAO.obtenerEstadoLectorActivo(idLector);
            if (estadoLector == null) {
                throw new IllegalArgumentException("El lector no existe o se encuentra inactivo.");
            }
            if (!"HABILITADO".equalsIgnoreCase(estadoLector)) {
                throw new IllegalArgumentException(
                        "El lector no está habilitado para préstamos (estado: " + estadoLector + ").");
            }
            if (prestamoDAO.contarMultasPendientes(idLector) > 0) {
                throw new IllegalArgumentException(
                        "El lector tiene multas pendientes de pago y no puede registrar nuevos préstamos.");
            }

            // Si el ejemplar tiene reserva activa vigente del mismo lector, no se cuenta dos veces en el tope
            Integer idReservaPropia = null;
            int[] reservaActiva = prestamoDAO.buscarReservaActivaVigenteDeEjemplar(idEjemplar, fechaPrestamo);
            if (reservaActiva != null) {
                if (reservaActiva[1] != idLector) {
                    throw new IllegalArgumentException("El ejemplar está reservado por otro lector.");
                }
                idReservaPropia = reservaActiva[0];
            }

            int maxOperaciones = prestamoDAO.obtenerParametroEntero(CLAVE_MAX_OPERACIONES, DEFAULT_MAX_OPERACIONES);
            if (maxOperaciones <= 0) {
                maxOperaciones = DEFAULT_MAX_OPERACIONES;
            }
            int activas = prestamoDAO.contarOperacionesActivas(idLector, idReservaPropia);
            if (activas >= maxOperaciones) {
                throw new IllegalArgumentException(
                        "El lector alcanzó el tope máximo de " + maxOperaciones + " operaciones activas.");
            }

            int diasMax = prestamoDAO.obtenerParametroEntero(CLAVE_DIAS_MAX_PRESTAMO, DEFAULT_DIAS_MAX_PRESTAMO);
            if (diasMax <= 0) {
                diasMax = DEFAULT_DIAS_MAX_PRESTAMO;
            }
            LocalDate fechaLimite = calcularFechaLimite(fechaPrestamo, diasMax);

            return prestamoDAO.registrarPrestamoTransaccional(
                    idLector, idEjemplar, idUsuarioSalida,
                    fechaPrestamo, fechaLimite, obs, maxOperaciones
            );
        } catch (IllegalArgumentException ex) {
            throw ex;
        } catch (SQLException ex) {
            throw new Exception("No se pudo registrar el préstamo: " + traducirErrorSql(ex), ex);
        }
    }

    public ResultadoDevolucion registrarDevolucion(int idPrestamo, int idUsuarioRetorno,
            String estadoConservacionFinal, boolean marcarEjemplarBaja,
            String observaciones) throws Exception {
        return registrarDevolucion(idPrestamo, idUsuarioRetorno, LocalDateTime.now(),
                estadoConservacionFinal, marcarEjemplarBaja, observaciones);
    }

    public ResultadoDevolucion registrarDevolucion(int idPrestamo, int idUsuarioRetorno,
            LocalDateTime fechaDevolucion, String estadoConservacionFinal,
            boolean marcarEjemplarBaja, String observaciones) throws Exception {
        if (idPrestamo <= 0) {
            throw new IllegalArgumentException("Seleccione un préstamo válido.");
        }
        if (idUsuarioRetorno <= 0) {
            throw new IllegalArgumentException("Usuario operador inválido.");
        }
        if (fechaDevolucion == null) {
            throw new IllegalArgumentException("La fecha de devolución es obligatoria.");
        }

        String conservacionNorm = null;
        if (estadoConservacionFinal != null && !estadoConservacionFinal.isBlank()) {
            conservacionNorm = estadoConservacionFinal.trim().toUpperCase(Locale.ROOT);
            if (!ESTADOS_CONSERVACION.contains(conservacionNorm)) {
                throw new IllegalArgumentException(
                        "Estado de conservación no válido. Valores permitidos: NUEVO, BUENO, REGULAR, DETERIORADO.");
            }
        }
        String obs = observaciones == null || observaciones.trim().isEmpty() ? null : observaciones.trim();

        try {
            Prestamo prestamo = prestamoDAO.buscarPorId(idPrestamo);
            if (prestamo == null) {
                throw new IllegalArgumentException("El préstamo seleccionado no existe.");
            }
            if (ESTADO_DEVUELTO.equalsIgnoreCase(prestamo.getEstado())) {
                throw new IllegalArgumentException("El préstamo ya fue devuelto anteriormente.");
            }
            if (prestamo.getFechaPrestamo() != null && fechaDevolucion.isBefore(prestamo.getFechaPrestamo())) {
                throw new IllegalArgumentException(
                        "La fecha de devolución no puede ser anterior a la fecha de préstamo.");
            }

            int diasRetraso = calcularDiasRetraso(prestamo.getFechaLimite(), fechaDevolucion);
            Multa multaGenerada = null;
            if (diasRetraso > 0) {
                BigDecimal tarifa = prestamoDAO.obtenerParametroDecimal(
                        CLAVE_TARIFA_DIARIA_MORA, DEFAULT_TARIFA_MORA);
                if (tarifa == null || tarifa.compareTo(BigDecimal.ZERO) < 0) {
                    tarifa = DEFAULT_TARIFA_MORA;
                }
                BigDecimal monto = calcularMontoMulta(prestamo.getFechaLimite(), fechaDevolucion, tarifa);
                if (monto.compareTo(BigDecimal.ZERO) > 0) {
                    multaGenerada = new Multa();
                    multaGenerada.setIdPrestamo(idPrestamo);
                    multaGenerada.setIdLector(prestamo.getIdLector());
                    multaGenerada.setDiasRetraso(diasRetraso);
                    multaGenerada.setTarifaAplicada(tarifa.setScale(2, RoundingMode.HALF_UP));
                    multaGenerada.setMontoTotal(monto);
                    multaGenerada.setEstado("PENDIENTE");
                    multaGenerada.setFechaGeneracion(fechaDevolucion);
                }
            }

            prestamoDAO.registrarDevolucionAtomica(
                    idPrestamo, idUsuarioRetorno, fechaDevolucion,
                    conservacionNorm, marcarEjemplarBaja, obs, multaGenerada
            );

            String estadoFinalEjemplar = marcarEjemplarBaja ? "BAJA" : "DISPONIBLE";
            return new ResultadoDevolucion(
                    idPrestamo,
                    fechaDevolucion,
                    diasRetraso,
                    multaGenerada != null,
                    multaGenerada,
                    estadoFinalEjemplar
            );
        } catch (IllegalArgumentException ex) {
            throw ex;
        } catch (SQLException ex) {
            throw new Exception("No se pudo registrar la devolución: " + traducirErrorSql(ex), ex);
        }
    }

    private String traducirErrorSql(SQLException ex) {
        if ("23505".equals(ex.getSQLState())) {
            return "El ejemplar ya tiene una operación activa o ya existe una multa para este préstamo.";
        }
        return ex.getMessage();
    }
}
