package modelo;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class Multa {

    private int idMulta;
    private int idPrestamo;
    private int idLector;
    private int diasRetraso;
    private BigDecimal tarifaAplicada;
    private BigDecimal montoTotal;
    private String estado;
    private LocalDateTime fechaGeneracion;
    private LocalDateTime fechaResolucion;
    private Integer idUsuarioResolucion;
    private String motivoExoneracion;

    private String codigoLector;
    private String nombreLector;
    private String codigoInventario;
    private String tituloLibro;

    public Multa() {
        this.estado = "PENDIENTE";
    }

    public Multa(int idMulta, int idPrestamo, int idLector, int diasRetraso,
            BigDecimal tarifaAplicada, BigDecimal montoTotal, String estado,
            LocalDateTime fechaGeneracion, LocalDateTime fechaResolucion,
            Integer idUsuarioResolucion, String motivoExoneracion) {
        this.idMulta = idMulta;
        this.idPrestamo = idPrestamo;
        this.idLector = idLector;
        this.diasRetraso = diasRetraso;
        this.tarifaAplicada = tarifaAplicada;
        this.montoTotal = montoTotal;
        this.estado = estado;
        this.fechaGeneracion = fechaGeneracion;
        this.fechaResolucion = fechaResolucion;
        this.idUsuarioResolucion = idUsuarioResolucion;
        this.motivoExoneracion = motivoExoneracion;
    }

    public int getIdMulta() {
        return idMulta;
    }

    public void setIdMulta(int idMulta) {
        this.idMulta = idMulta;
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

    public int getDiasRetraso() {
        return diasRetraso;
    }

    public void setDiasRetraso(int diasRetraso) {
        this.diasRetraso = diasRetraso;
    }

    public BigDecimal getTarifaAplicada() {
        return tarifaAplicada;
    }

    public void setTarifaAplicada(BigDecimal tarifaAplicada) {
        this.tarifaAplicada = tarifaAplicada;
    }

    public BigDecimal getMontoTotal() {
        return montoTotal;
    }

    public void setMontoTotal(BigDecimal montoTotal) {
        this.montoTotal = montoTotal;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }

    public LocalDateTime getFechaGeneracion() {
        return fechaGeneracion;
    }

    public void setFechaGeneracion(LocalDateTime fechaGeneracion) {
        this.fechaGeneracion = fechaGeneracion;
    }

    public LocalDateTime getFechaResolucion() {
        return fechaResolucion;
    }

    public void setFechaResolucion(LocalDateTime fechaResolucion) {
        this.fechaResolucion = fechaResolucion;
    }

    public Integer getIdUsuarioResolucion() {
        return idUsuarioResolucion;
    }

    public void setIdUsuarioResolucion(Integer idUsuarioResolucion) {
        this.idUsuarioResolucion = idUsuarioResolucion;
    }

    public String getMotivoExoneracion() {
        return motivoExoneracion;
    }

    public void setMotivoExoneracion(String motivoExoneracion) {
        this.motivoExoneracion = motivoExoneracion;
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

    @Override
    public String toString() {
        return "Multa #" + idMulta + " - S/ " + montoTotal + " (" + estado + ")";
    }
}
