package dao;

import conexion.ConexionPostgres;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import modelo.Multa;
import modelo.Prestamo;

public class PrestamoDAO {

    private static final String SELECT_BASE =
            "SELECT p.id_prestamo, p.id_lector, p.id_ejemplar, p.id_reserva, "
            + "p.id_usuario_salida, p.id_usuario_retorno, p.fecha_prestamo, "
            + "p.fecha_limite, p.fecha_devolucion, p.estado, p.observaciones, "
            + "lec.codigo_lector, (lec.apellidos || ', ' || lec.nombres) AS nombre_lector, "
            + "e.codigo_inventario, l.titulo AS titulo_libro, "
            + "(us.nombres || ' ' || us.apellidos) AS usuario_salida_nombre, "
            + "CASE WHEN ur.id_usuario IS NOT NULL THEN (ur.nombres || ' ' || ur.apellidos) END AS usuario_retorno_nombre "
            + "FROM prestamo p "
            + "INNER JOIN lector lec ON lec.id_lector = p.id_lector "
            + "INNER JOIN ejemplar e ON e.id_ejemplar = p.id_ejemplar "
            + "INNER JOIN libro l ON l.id_libro = e.id_libro "
            + "INNER JOIN usuario us ON us.id_usuario = p.id_usuario_salida "
            + "LEFT JOIN usuario ur ON ur.id_usuario = p.id_usuario_retorno ";

    public List<Prestamo> listar(String filtro, String estado) throws SQLException {
        StringBuilder sql = new StringBuilder(SELECT_BASE).append("WHERE 1=1");
        List<Object> params = new ArrayList<>();

        if (filtro != null && !filtro.trim().isEmpty()) {
            sql.append(" AND (lec.codigo_lector ILIKE ? OR lec.dni ILIKE ? "
                    + "OR lec.apellidos ILIKE ? OR lec.nombres ILIKE ? "
                    + "OR e.codigo_inventario ILIKE ? OR l.titulo ILIKE ?)");
            String patron = "%" + filtro.trim() + "%";
            for (int i = 0; i < 6; i++) {
                params.add(patron);
            }
        }
        if (estado != null && !estado.trim().isEmpty()) {
            sql.append(" AND p.estado = ?");
            params.add(estado.trim().toUpperCase());
        }
        sql.append(" ORDER BY p.fecha_prestamo DESC, p.id_prestamo DESC");

        List<Prestamo> lista = new ArrayList<>();
        Connection con = ConexionPostgres.getInstancia().getConexion();
        try (PreparedStatement ps = con.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(mapear(rs));
                }
            }
        }
        return lista;
    }

    public Prestamo buscarPorId(int idPrestamo) throws SQLException {
        String sql = SELECT_BASE + "WHERE p.id_prestamo = ?";
        Connection con = ConexionPostgres.getInstancia().getConexion();
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, idPrestamo);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapear(rs);
                }
            }
        }
        return null;
    }

    public List<Prestamo> listarActivosPorLector(int idLector) throws SQLException {
        String sql = SELECT_BASE
                + "WHERE p.id_lector = ? AND p.estado IN ('ACTIVO', 'VENCIDO') "
                + "ORDER BY p.fecha_limite ASC, p.id_prestamo ASC";
        List<Prestamo> lista = new ArrayList<>();
        Connection con = ConexionPostgres.getInstancia().getConexion();
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, idLector);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(mapear(rs));
                }
            }
        }
        return lista;
    }

    public int obtenerParametroEntero(String clave, int valorPorDefecto) throws SQLException {
        String valor = leerParametro(clave);
        if (valor == null) {
            return valorPorDefecto;
        }
        try {
            return Integer.parseInt(valor.trim());
        } catch (NumberFormatException ex) {
            return valorPorDefecto;
        }
    }

    public BigDecimal obtenerParametroDecimal(String clave, BigDecimal valorPorDefecto) throws SQLException {
        String valor = leerParametro(clave);
        if (valor == null) {
            return valorPorDefecto;
        }
        try {
            return new BigDecimal(valor.trim());
        } catch (NumberFormatException ex) {
            return valorPorDefecto;
        }
    }

    public String obtenerEstadoLectorActivo(int idLector) throws SQLException {
        String sql = "SELECT estado FROM lector WHERE id_lector = ? AND activo = TRUE";
        Connection con = ConexionPostgres.getInstancia().getConexion();
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, idLector);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getString("estado") : null;
            }
        }
    }

    public int contarMultasPendientes(int idLector) throws SQLException {
        Connection con = ConexionPostgres.getInstancia().getConexion();
        return contarMultasPendientes(con, idLector);
    }

    public int contarOperacionesActivas(int idLector, Integer idReservaExcluir) throws SQLException {
        Connection con = ConexionPostgres.getInstancia().getConexion();
        return contarOperacionesActivas(con, idLector, idReservaExcluir, LocalDateTime.now());
    }

    public int[] buscarReservaActivaVigenteDeEjemplar(int idEjemplar, LocalDateTime ahora) throws SQLException {
        String sql = "SELECT id_reserva, id_lector FROM reserva "
                + "WHERE id_ejemplar = ? AND estado = 'ACTIVA' AND fecha_vencimiento >= ? LIMIT 1";
        Connection con = ConexionPostgres.getInstancia().getConexion();
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, idEjemplar);
            ps.setTimestamp(2, Timestamp.valueOf(ahora));
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return new int[]{rs.getInt("id_reserva"), rs.getInt("id_lector")};
                }
            }
        }
        return null;
    }

    public int marcarPrestamosVencidos(LocalDate fechaCorte) throws SQLException {
        String sql = "UPDATE prestamo SET estado = 'VENCIDO' "
                + "WHERE estado = 'ACTIVO' AND fecha_limite < ?";
        Connection con = ConexionPostgres.getInstancia().getConexion();
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(fechaCorte));
            return ps.executeUpdate();
        }
    }

    public int registrarPrestamoTransaccional(int idLector, int idEjemplar, int idUsuarioSalida,
            LocalDateTime fechaPrestamo, LocalDate fechaLimite, String observaciones,
            int maxOperacionesActivas) throws SQLException {
        Connection con = ConexionPostgres.getInstancia().getConexion();
        boolean autoCommitOriginal = con.getAutoCommit();
        try {
            con.setAutoCommit(false);

            // 1. Bloquear lector y verificar habilitación y ausencia de multas pendientes
            try (PreparedStatement ps = con.prepareStatement(
                    "SELECT estado, activo FROM lector WHERE id_lector = ? FOR UPDATE")) {
                ps.setInt(1, idLector);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next() || !rs.getBoolean("activo")) {
                        throw new IllegalArgumentException("El lector no existe o se encuentra inactivo.");
                    }
                    String estadoLector = rs.getString("estado");
                    if (!"HABILITADO".equals(estadoLector)) {
                        throw new IllegalArgumentException(
                                "El lector no está habilitado para préstamos (estado: " + estadoLector + ").");
                    }
                }
            }
            if (contarMultasPendientes(con, idLector) > 0) {
                throw new IllegalArgumentException(
                        "El lector tiene multas pendientes de pago y no puede registrar nuevos préstamos.");
            }

            // 2. Bloquear ejemplar y verificar que su libro siga activo
            String estadoCirculacion;
            try (PreparedStatement ps = con.prepareStatement(
                    "SELECT e.estado_circulacion, l.activo AS libro_activo "
                    + "FROM ejemplar e INNER JOIN libro l ON l.id_libro = e.id_libro "
                    + "WHERE e.id_ejemplar = ? FOR UPDATE")) {
                ps.setInt(1, idEjemplar);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        throw new IllegalArgumentException("Ejemplar no encontrado.");
                    }
                    if (!rs.getBoolean("libro_activo")) {
                        throw new IllegalArgumentException("El libro asociado al ejemplar está inactivo.");
                    }
                    estadoCirculacion = rs.getString("estado_circulacion");
                }
            }

            // 3. Expirar reservas vencidas sobre este ejemplar dentro de la misma transacción
            int reservasExpiradas;
            try (PreparedStatement ps = con.prepareStatement(
                    "UPDATE reserva SET estado = 'VENCIDA' "
                    + "WHERE id_ejemplar = ? AND estado = 'ACTIVA' AND fecha_vencimiento < ?")) {
                ps.setInt(1, idEjemplar);
                ps.setTimestamp(2, Timestamp.valueOf(fechaPrestamo));
                reservasExpiradas = ps.executeUpdate();
            }
            if (reservasExpiradas > 0 && "RESERVADO".equals(estadoCirculacion)) {
                estadoCirculacion = "DISPONIBLE";
            }

            // 4. Validar exclusividad y atender reserva si pertenece al mismo lector
            Integer idReservaAtendida = null;
            if ("DISPONIBLE".equals(estadoCirculacion)) {
                // Préstamo directo permitido
            } else if ("RESERVADO".equals(estadoCirculacion)) {
                int idLectorReserva;
                try (PreparedStatement ps = con.prepareStatement(
                        "SELECT id_reserva, id_lector FROM reserva "
                        + "WHERE id_ejemplar = ? AND estado = 'ACTIVA' FOR UPDATE")) {
                    ps.setInt(1, idEjemplar);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            throw new IllegalArgumentException(
                                    "El ejemplar figura como reservado, pero no tiene una reserva activa.");
                        }
                        idReservaAtendida = rs.getInt("id_reserva");
                        idLectorReserva = rs.getInt("id_lector");
                    }
                }
                if (idLectorReserva != idLector) {
                    throw new IllegalArgumentException("El ejemplar está reservado por otro lector.");
                }
                try (PreparedStatement ps = con.prepareStatement(
                        "UPDATE reserva SET estado = 'ATENDIDA' WHERE id_reserva = ?")) {
                    ps.setInt(1, idReservaAtendida);
                    ps.executeUpdate();
                }
            } else {
                throw new IllegalArgumentException(
                        "El ejemplar no está disponible para préstamo (estado: " + estadoCirculacion + ").");
            }

            // 5. Verificar tope de operaciones activas dentro del bloqueo
            int activas = contarOperacionesActivas(con, idLector, idReservaAtendida, fechaPrestamo);
            if (activas >= maxOperacionesActivas) {
                throw new IllegalArgumentException(
                        "El lector alcanzó el tope máximo de " + maxOperacionesActivas + " operaciones activas.");
            }

            // 6. Insertar préstamo y actualizar estado del ejemplar
            int idPrestamoGenerado;
            String sqlIns = "INSERT INTO prestamo "
                    + "(id_lector, id_ejemplar, id_reserva, id_usuario_salida, "
                    + "fecha_prestamo, fecha_limite, estado, observaciones) "
                    + "VALUES (?, ?, ?, ?, ?, ?, 'ACTIVO', ?) RETURNING id_prestamo";
            try (PreparedStatement ps = con.prepareStatement(sqlIns)) {
                ps.setInt(1, idLector);
                ps.setInt(2, idEjemplar);
                if (idReservaAtendida == null) {
                    ps.setNull(3, Types.INTEGER);
                } else {
                    ps.setInt(3, idReservaAtendida);
                }
                ps.setInt(4, idUsuarioSalida);
                ps.setTimestamp(5, Timestamp.valueOf(fechaPrestamo));
                ps.setDate(6, Date.valueOf(fechaLimite));
                if (observaciones == null || observaciones.isBlank()) {
                    ps.setNull(7, Types.VARCHAR);
                } else {
                    ps.setString(7, observaciones.trim());
                }
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        throw new SQLException("No se obtuvo id_prestamo generado.");
                    }
                    idPrestamoGenerado = rs.getInt(1);
                }
            }

            try (PreparedStatement ps = con.prepareStatement(
                    "UPDATE ejemplar SET estado_circulacion = 'PRESTADO' WHERE id_ejemplar = ?")) {
                ps.setInt(1, idEjemplar);
                ps.executeUpdate();
            }

            con.commit();
            return idPrestamoGenerado;
        } catch (SQLException ex) {
            revertir(con, ex);
            throw ex;
        } catch (RuntimeException ex) {
            revertirSilencioso(con, ex);
            throw ex;
        } finally {
            restaurarAutoCommit(con, autoCommitOriginal);
        }
    }

    public boolean registrarDevolucionAtomica(int idPrestamo, int idUsuarioRetorno,
            LocalDateTime fechaDevolucion, String estadoConservacionFinal,
            boolean marcarEjemplarBaja, String observaciones, Multa multaPendiente) throws SQLException {
        Connection con = ConexionPostgres.getInstancia().getConexion();
        boolean autoCommitOriginal = con.getAutoCommit();
        try {
            con.setAutoCommit(false);

            // 1. Bloquear préstamo y validar que siga abierto
            int idLector;
            int idEjemplar;
            LocalDateTime fechaPrestamo;
            try (PreparedStatement ps = con.prepareStatement(
                    "SELECT id_lector, id_ejemplar, fecha_prestamo, estado FROM prestamo "
                    + "WHERE id_prestamo = ? FOR UPDATE")) {
                ps.setInt(1, idPrestamo);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        throw new IllegalArgumentException("Préstamo no encontrado.");
                    }
                    String estadoActual = rs.getString("estado");
                    if ("DEVUELTO".equals(estadoActual)) {
                        throw new IllegalArgumentException("El préstamo ya fue devuelto anteriormente.");
                    }
                    idLector = rs.getInt("id_lector");
                    idEjemplar = rs.getInt("id_ejemplar");
                    fechaPrestamo = rs.getTimestamp("fecha_prestamo").toLocalDateTime();
                }
            }
            if (fechaDevolucion.isBefore(fechaPrestamo)) {
                throw new IllegalArgumentException(
                        "La fecha de devolución no puede ser anterior a la fecha de préstamo.");
            }

            // 2. Bloquear ejemplar
            try (PreparedStatement ps = con.prepareStatement(
                    "SELECT estado_circulacion FROM ejemplar WHERE id_ejemplar = ? FOR UPDATE")) {
                ps.setInt(1, idEjemplar);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        throw new IllegalArgumentException("Ejemplar asociado no encontrado.");
                    }
                }
            }

            // 3. Marcar préstamo como DEVUELTO
            String sqlUpdPrestamo = "UPDATE prestamo SET estado = 'DEVUELTO', "
                    + "fecha_devolucion = ?, id_usuario_retorno = ?, observaciones = ? "
                    + "WHERE id_prestamo = ?";
            try (PreparedStatement ps = con.prepareStatement(sqlUpdPrestamo)) {
                ps.setTimestamp(1, Timestamp.valueOf(fechaDevolucion));
                ps.setInt(2, idUsuarioRetorno);
                if (observaciones == null || observaciones.isBlank()) {
                    ps.setNull(3, Types.VARCHAR);
                } else {
                    ps.setString(3, observaciones.trim());
                }
                ps.setInt(4, idPrestamo);
                ps.executeUpdate();
            }

            // 4. Liberar ejemplar o darlo de baja por deterioro/pérdida
            String nuevoEstadoEjemplar = marcarEjemplarBaja ? "BAJA" : "DISPONIBLE";
            if (estadoConservacionFinal != null && !estadoConservacionFinal.isBlank()) {
                try (PreparedStatement ps = con.prepareStatement(
                        "UPDATE ejemplar SET estado_circulacion = ?, estado_conservacion = ? "
                        + "WHERE id_ejemplar = ?")) {
                    ps.setString(1, nuevoEstadoEjemplar);
                    ps.setString(2, estadoConservacionFinal.trim().toUpperCase());
                    ps.setInt(3, idEjemplar);
                    ps.executeUpdate();
                }
            } else {
                try (PreparedStatement ps = con.prepareStatement(
                        "UPDATE ejemplar SET estado_circulacion = ? WHERE id_ejemplar = ?")) {
                    ps.setString(1, nuevoEstadoEjemplar);
                    ps.setInt(2, idEjemplar);
                    ps.executeUpdate();
                }
            }

            // 5. Generar multa pendiente y marcar lector como MOROSO en la misma transacción
            if (multaPendiente != null) {
                String sqlMulta = "INSERT INTO multa "
                        + "(id_prestamo, id_lector, dias_retraso, tarifa_aplicada, monto_total, estado, fecha_generacion) "
                        + "VALUES (?, ?, ?, ?, ?, 'PENDIENTE', ?) RETURNING id_multa";
                try (PreparedStatement ps = con.prepareStatement(sqlMulta)) {
                    ps.setInt(1, idPrestamo);
                    ps.setInt(2, idLector);
                    ps.setInt(3, multaPendiente.getDiasRetraso());
                    ps.setBigDecimal(4, multaPendiente.getTarifaAplicada());
                    ps.setBigDecimal(5, multaPendiente.getMontoTotal());
                    LocalDateTime fechaGen = multaPendiente.getFechaGeneracion() != null
                            ? multaPendiente.getFechaGeneracion()
                            : fechaDevolucion;
                    ps.setTimestamp(6, Timestamp.valueOf(fechaGen));
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            throw new SQLException("No se obtuvo id_multa generado.");
                        }
                        multaPendiente.setIdMulta(rs.getInt(1));
                        multaPendiente.setIdPrestamo(idPrestamo);
                        multaPendiente.setIdLector(idLector);
                    }
                }

                try (PreparedStatement ps = con.prepareStatement(
                        "UPDATE lector SET estado = 'MOROSO' WHERE id_lector = ? AND estado <> 'SUSPENDIDO'")) {
                    ps.setInt(1, idLector);
                    ps.executeUpdate();
                }
            }

            con.commit();
            return true;
        } catch (SQLException ex) {
            revertir(con, ex);
            throw ex;
        } catch (RuntimeException ex) {
            revertirSilencioso(con, ex);
            throw ex;
        } finally {
            restaurarAutoCommit(con, autoCommitOriginal);
        }
    }

    private String leerParametro(String clave) throws SQLException {
        String sql = "SELECT valor FROM parametro_sistema WHERE clave = ?";
        Connection con = ConexionPostgres.getInstancia().getConexion();
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, clave);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getString("valor") : null;
            }
        }
    }

    private int contarMultasPendientes(Connection con, int idLector) throws SQLException {
        String sql = "SELECT COUNT(*) FROM multa WHERE id_lector = ? AND estado = 'PENDIENTE'";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, idLector);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    private int contarOperacionesActivas(Connection con, int idLector,
            Integer idReservaExcluir, LocalDateTime ahora) throws SQLException {
        int prestamosActivos = 0;
        try (PreparedStatement ps = con.prepareStatement(
                "SELECT COUNT(*) FROM prestamo WHERE id_lector = ? AND estado IN ('ACTIVO', 'VENCIDO')")) {
            ps.setInt(1, idLector);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    prestamosActivos = rs.getInt(1);
                }
            }
        }

        int reservasActivas = 0;
        String sqlReservas = idReservaExcluir == null
                ? "SELECT COUNT(*) FROM reserva WHERE id_lector = ? AND estado = 'ACTIVA' AND fecha_vencimiento >= ?"
                : "SELECT COUNT(*) FROM reserva WHERE id_lector = ? AND estado = 'ACTIVA' AND fecha_vencimiento >= ? AND id_reserva <> ?";
        try (PreparedStatement ps = con.prepareStatement(sqlReservas)) {
            ps.setInt(1, idLector);
            ps.setTimestamp(2, Timestamp.valueOf(ahora));
            if (idReservaExcluir != null) {
                ps.setInt(3, idReservaExcluir);
            }
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    reservasActivas = rs.getInt(1);
                }
            }
        }
        return prestamosActivos + reservasActivas;
    }

    private Prestamo mapear(ResultSet rs) throws SQLException {
        Prestamo p = new Prestamo();
        p.setIdPrestamo(rs.getInt("id_prestamo"));
        p.setIdLector(rs.getInt("id_lector"));
        p.setIdEjemplar(rs.getInt("id_ejemplar"));
        int idRes = rs.getInt("id_reserva");
        p.setIdReserva(rs.wasNull() ? null : idRes);
        p.setIdUsuarioSalida(rs.getInt("id_usuario_salida"));
        int idUsrRet = rs.getInt("id_usuario_retorno");
        p.setIdUsuarioRetorno(rs.wasNull() ? null : idUsrRet);
        Timestamp tsPrestamo = rs.getTimestamp("fecha_prestamo");
        p.setFechaPrestamo(tsPrestamo != null ? tsPrestamo.toLocalDateTime() : null);
        Date dLimite = rs.getDate("fecha_limite");
        p.setFechaLimite(dLimite != null ? dLimite.toLocalDate() : null);
        Timestamp tsDevolucion = rs.getTimestamp("fecha_devolucion");
        p.setFechaDevolucion(tsDevolucion != null ? tsDevolucion.toLocalDateTime() : null);
        p.setEstado(rs.getString("estado"));
        p.setObservaciones(rs.getString("observaciones"));
        p.setCodigoLector(rs.getString("codigo_lector"));
        p.setNombreLector(rs.getString("nombre_lector"));
        p.setCodigoInventario(rs.getString("codigo_inventario"));
        p.setTituloLibro(rs.getString("titulo_libro"));
        p.setUsuarioSalidaNombre(rs.getString("usuario_salida_nombre"));
        p.setUsuarioRetornoNombre(rs.getString("usuario_retorno_nombre"));
        return p;
    }

    private void revertir(Connection con, SQLException causa) {
        try {
            con.rollback();
        } catch (SQLException rbEx) {
            causa.addSuppressed(rbEx);
        }
    }

    private void revertirSilencioso(Connection con, RuntimeException causa) {
        try {
            con.rollback();
        } catch (SQLException rbEx) {
            causa.addSuppressed(rbEx);
        }
    }

    private void restaurarAutoCommit(Connection con, boolean valor) {
        try {
            con.setAutoCommit(valor);
        } catch (SQLException ignored) {
        }
    }
}
