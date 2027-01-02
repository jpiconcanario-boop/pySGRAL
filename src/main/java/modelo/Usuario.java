package modelo;

import java.time.LocalDateTime;

public class Usuario {

    private int idUsuario;
    private String username;
    private String passwordHash;
    private String nombres;
    private String apellidos;
    private String rol;
    private boolean activo;
    private LocalDateTime fechaCreacion;

    public Usuario() {
        this.rol = "BIBLIOTECARIO";
        this.activo = true;
    }

    public Usuario(int idUsuario, String username, String passwordHash, String nombres,
            String apellidos, String rol, boolean activo, LocalDateTime fechaCreacion) {
        this.idUsuario = idUsuario;
        this.username = username;
        this.passwordHash = passwordHash;
        this.nombres = nombres;
        this.apellidos = apellidos;
        this.rol = rol;
        this.activo = activo;
        this.fechaCreacion = fechaCreacion;
    }

    public int getIdUsuario() {
        return idUsuario;
    }

    public void setIdUsuario(int idUsuario) {
        this.idUsuario = idUsuario;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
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

    public String getRol() {
        return rol;
    }

    public void setRol(String rol) {
        this.rol = rol;
    }

    public boolean isActivo() {
        return activo;
    }

    public void setActivo(boolean activo) {
        this.activo = activo;
    }

    public LocalDateTime getFechaCreacion() {
        return fechaCreacion;
    }

    public void setFechaCreacion(LocalDateTime fechaCreacion) {
        this.fechaCreacion = fechaCreacion;
    }

    public String getNombreCompleto() {
        String nom = nombres != null ? nombres.trim() : "";
        String ape = apellidos != null ? apellidos.trim() : "";
        return (nom + " " + ape).trim();
    }

    @Override
    public String toString() {
        String user = username != null ? username.trim() : "";
        String full = getNombreCompleto();
        if (!user.isEmpty() && !full.isEmpty()) {
            return user + " - " + full + " (" + rol + ")";
        }
        return !user.isEmpty() ? user : full;
    }
}
