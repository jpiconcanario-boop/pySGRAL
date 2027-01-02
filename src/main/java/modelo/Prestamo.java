package modelo;

import java.time.LocalDate;
import java.time.LocalDateTime;

public class Prestamo {

    private int idPrestamo;
    private int idLector;
    private int idEjemplar;
    private Integer idReserva;
    private int idUsuarioSalida;
    private Integer idUsuarioRetorno;
    private LocalDateTime fechaPrestamo;
    private LocalDate fechaLimite;
    private LocalDateTime fechaDevolucion;
    private String estado;
    private String observaciones;

    private String codigoLector;
    private String nombreLector;
    private String codigoInventario;
    private String tituloLibro;
    private String usuarioSalidaNombre;
    private String usuarioRetornoNombre;

    public Prestamo() {
        this.estado = "ACTIVO";
    }

    public Prestamo(int idPrestamo, int idLector, int idEjemplar, Integer idReserva,
            int idUsuarioSalida, Integer idUsuarioRetorno, LocalDateTime fechaPrestamo,
            LocalDate fechaLimite, LocalDateTime fechaDevolucion, String estado,
            String observaciones) {
        this.idPrestamo = idPrestamo;
        this.idLector = idLector;
        this.idEjemplar = idEjemplar;
        this.idReserva = idReserva;
        this.idUsuarioSalida = idUsuarioSalida;
        this.idUsuarioRetorno = idUsuarioRetorno;
        this.fechaPrestamo = fechaPrestamo;
        this.fechaLimite = fechaLimite;
        this.fechaDevolucion = fechaDevolucion;
        this.estado = estado;
        this.observaciones = observaciones;
    }

    public int getIdPrestamo() {
        return idPrestamo;
    }

    public void setIdPrestamo(int idPrestamo) {
        this.idPrestamo = idPrestamo;
    }

    public int getIdLector() {
        return idLector;
    }

    public void setIdLector(int idLector) {
        this.idLector = idLector;
    }

    public int getIdEjemplar() {
        return idEjemplar;
    }

    public void setIdEjemplar(int idEjemplar) {
        this.idEjemplar = idEjemplar;
    }

    public Integer getIdReserva() {
        return idReserva;
    }

    public void setIdReserva(Integer idReserva) {
        this.idReserva = idReserva;
    }

    public int getIdUsuarioSalida() {
        return idUsuarioSalida;
    }

    public void setIdUsuarioSalida(int idUsuarioSalida) {
        this.idUsuarioSalida = idUsuarioSalida;
    }

    public Integer getIdUsuarioRetorno() {
        return idUsuarioRetorno;
    }

    public void setIdUsuarioRetorno(Integer idUsuarioRetorno) {
        this.idUsuarioRetorno = idUsuarioRetorno;
    }

    public LocalDateTime getFechaPrestamo() {
        return fechaPrestamo;
    }

    public void setFechaPrestamo(LocalDateTime fechaPrestamo) {
        this.fechaPrestamo = fechaPrestamo;
    }

    public LocalDate getFechaLimite() {
        return fechaLimite;
    }

    public void setFechaLimite(LocalDate fechaLimite) {
        this.fechaLimite = fechaLimite;
    }

    public LocalDateTime getFechaDevolucion() {
        return fechaDevolucion;
    }

    public void setFechaDevolucion(LocalDateTime fechaDevolucion) {
        this.fechaDevolucion = fechaDevolucion;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }

    public String getObservaciones() {
        return observaciones;
    }

    public void setObservaciones(String observaciones) {
        this.observaciones = observaciones;
    }

    public String getCodigoLector() {
        return codigoLector;
    }

    public void setCodigoLector(String codigoLector) {
        this.codigoLector = codigoLector;
    }

    public String getNombreLector() {
        return nombreLector;
    }

    public void setNombreLector(String nombreLector) {
        this.nombreLector = nombreLector;
    }

    public String getCodigoInventario() {
        return codigoInventario;
    }

    public void setCodigoInventario(String codigoInventario) {
        this.codigoInventario = codigoInventario;
    }

    public String getTituloLibro() {
        return tituloLibro;
    }

    public void setTituloLibro(String tituloLibro) {
        this.tituloLibro = tituloLibro;
    }

    public String getUsuarioSalidaNombre() {
        return usuarioSalidaNombre;
    }

    public void setUsuarioSalidaNombre(String usuarioSalidaNombre) {
        this.usuarioSalidaNombre = usuarioSalidaNombre;
    }

    public String getUsuarioRetornoNombre() {
        return usuarioRetornoNombre;
    }

    public void setUsuarioRetornoNombre(String usuarioRetornoNombre) {
        this.usuarioRetornoNombre = usuarioRetornoNombre;
    }

    @Override
    public String toString() {
        return "Préstamo #" + idPrestamo + " (" + estado + ")";
    }
}
