package modelo;

import java.time.LocalDate;

public class Lector {

    private int idLector;
    private String codigoLector;
    private String dni;
    private String nombres;
    private String apellidos;
    private String correo;
    private String telefono;
    private String direccion;
    private String passwordAcceso;
    private String estado;
    private boolean activo;
    private LocalDate fechaRegistro;

    public Lector() {
        this.estado = "HABILITADO";
        this.activo = true;
    }

    public Lector(int idLector, String codigoLector, String dni, String nombres, String apellidos,
            String correo, String telefono, String direccion, String passwordAcceso,
            String estado, boolean activo, LocalDate fechaRegistro) {
        this.idLector = idLector;
        this.codigoLector = codigoLector;
        this.dni = dni;
        this.nombres = nombres;
        this.apellidos = apellidos;
        this.correo = correo;
        this.telefono = telefono;
        this.direccion = direccion;
        this.passwordAcceso = passwordAcceso;
        this.estado = estado;
        this.activo = activo;
        this.fechaRegistro = fechaRegistro;
    }

    public int getIdLector() {
        return idLector;
    }

    public void setIdLector(int idLector) {
        this.idLector = idLector;
    }

    public String getCodigoLector() {
        return codigoLector;
    }

    public void setCodigoLector(String codigoLector) {
        this.codigoLector = codigoLector;
    }

    public String getDni() {
        return dni;
    }

    public void setDni(String dni) {
        this.dni = dni;
    }

    public String getNombres() {
        return nombres;
    }

    public void setNombres(String nombres) {
        this.nombres = nombres;
    }

    public String getApellidos() {
        return apellidos;
    }

    public void setApellidos(String apellidos) {
        this.apellidos = apellidos;
    }

    public String getCorreo() {
        return correo;
    }

    public void setCorreo(String correo) {
        this.correo = correo;
    }

    public String getTelefono() {
        return telefono;
    }

    public void setTelefono(String telefono) {
        this.telefono = telefono;
    }

    public String getDireccion() {
        return direccion;
    }

    public void setDireccion(String direccion) {
        this.direccion = direccion;
    }

    public String getPasswordAcceso() {
        return passwordAcceso;
    }

    public void setPasswordAcceso(String passwordAcceso) {
        this.passwordAcceso = passwordAcceso;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }

    public boolean isActivo() {
        return activo;
    }

    public void setActivo(boolean activo) {
        this.activo = activo;
    }

    public LocalDate getFechaRegistro() {
        return fechaRegistro;
    }

    public void setFechaRegistro(LocalDate fechaRegistro) {
        this.fechaRegistro = fechaRegistro;
    }

    @Override
    public String toString() {
        String cod = codigoLector != null ? codigoLector.trim() : "";
        String ape = apellidos != null ? apellidos.trim() : "";
        String nom = nombres != null ? nombres.trim() : "";
        String nombreCompleto;
        if (!ape.isEmpty() && !nom.isEmpty()) {
            nombreCompleto = ape + ", " + nom;
        } else {
            nombreCompleto = !ape.isEmpty() ? ape : nom;
        }
        if (!cod.isEmpty() && !nombreCompleto.isEmpty()) {
            return cod + " - " + nombreCompleto;
        }
        return !cod.isEmpty() ? cod : nombreCompleto;
    }
}
