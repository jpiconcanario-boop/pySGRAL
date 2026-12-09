package modelo;

public class SesionUsuario {

    private final int id;
    private final String identificador;
    private final String nombreCompleto;
    private final String rol;
    private final String estadoLector;

    public SesionUsuario(int id, String identificador, String nombreCompleto, String rol, String estadoLector) {
        this.id = id;
        this.identificador = identificador;
        this.nombreCompleto = nombreCompleto;
        this.rol = rol;
        this.estadoLector = estadoLector;
    }

    public int getId() {
        return id;
    }

    public String getIdentificador() {
        return identificador;
    }

    public String getNombreCompleto() {
        return nombreCompleto;
    }

    public String getRol() {
        return rol;
    }

    public String getEstadoLector() {
        return estadoLector;
    }

    public boolean esAdmin() {
        return "ADMIN".equals(rol);
    }

    public boolean esBibliotecario() {
        return "BIBLIOTECARIO".equals(rol);
    }

    public boolean esLector() {
        return "LECTOR".equals(rol);
    }
}
