package modelo;

import java.time.LocalDateTime;

public class ResultadoDevolucion {

    private int idPrestamo;
    private LocalDateTime fechaDevolucion;
    private int diasRetraso;
    private boolean generoMulta;
    private Multa multaGenerada;
    private String estadoFinalEjemplar;

    public ResultadoDevolucion() {
    }

    public ResultadoDevolucion(int idPrestamo, LocalDateTime fechaDevolucion, int diasRetraso,
            boolean generoMulta, Multa multaGenerada, String estadoFinalEjemplar) {
        this.idPrestamo = idPrestamo;
        this.fechaDevolucion = fechaDevolucion;
        this.diasRetraso = diasRetraso;
        this.generoMulta = generoMulta;
        this.multaGenerada = multaGenerada;
        this.estadoFinalEjemplar = estadoFinalEjemplar;
    }

    public int getIdPrestamo() {
        return idPrestamo;
    }

    public void setIdPrestamo(int idPrestamo) {
        this.idPrestamo = idPrestamo;
    }

    public LocalDateTime getFechaDevolucion() {
        return fechaDevolucion;
    }

    public void setFechaDevolucion(LocalDateTime fechaDevolucion) {
        this.fechaDevolucion = fechaDevolucion;
    }

    public int getDiasRetraso() {
        return diasRetraso;
    }

    public void setDiasRetraso(int diasRetraso) {
        this.diasRetraso = diasRetraso;
    }

    public boolean isGeneroMulta() {
        return generoMulta;
    }

    public void setGeneroMulta(boolean generoMulta) {
        this.generoMulta = generoMulta;
    }

    public Multa getMultaGenerada() {
        return multaGenerada;
    }

    public void setMultaGenerada(Multa multaGenerada) {
        this.multaGenerada = multaGenerada;
    }

    public String getEstadoFinalEjemplar() {
        return estadoFinalEjemplar;
    }

    public void setEstadoFinalEjemplar(String estadoFinalEjemplar) {
        this.estadoFinalEjemplar = estadoFinalEjemplar;
    }
}
