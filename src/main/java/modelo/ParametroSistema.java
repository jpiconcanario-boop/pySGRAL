package modelo;

import java.time.LocalDateTime;

public class ParametroSistema {

    private int idParametro;
    private String clave;
    private String valor;
    private String tipoDato;
    private String descripcion;
    private LocalDateTime fechaActualizacion;

    public ParametroSistema() {
    }

    public ParametroSistema(int idParametro, String clave, String valor, String tipoDato,
            String descripcion, LocalDateTime fechaActualizacion) {
        this.idParametro = idParametro;
        this.clave = clave;
        this.valor = valor;
        this.tipoDato = tipoDato;
        this.descripcion = descripcion;
        this.fechaActualizacion = fechaActualizacion;
    }

    public int getIdParametro() {
        return idParametro;
    }

    public void setIdParametro(int idParametro) {
        this.idParametro = idParametro;
    }

    public String getClave() {
        return clave;
    }

    public void setClave(String clave) {
        this.clave = clave;
    }

    public String getValor() {
        return valor;
    }

    public void setValor(String valor) {
        this.valor = valor;
    }

    public String getTipoDato() {
        return tipoDato;
    }

    public void setTipoDato(String tipoDato) {
        this.tipoDato = tipoDato;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    public LocalDateTime getFechaActualizacion() {
        return fechaActualizacion;
    }

    public void setFechaActualizacion(LocalDateTime fechaActualizacion) {
        this.fechaActualizacion = fechaActualizacion;
    }

    @Override
    public String toString() {
        return clave + " = " + valor;
    }
}
