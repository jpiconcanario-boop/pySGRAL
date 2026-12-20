package modelo;

public class Ejemplar {

    private int idEjemplar;
    private String codigoInventario;
    private int idLibro;
    private String ubicacionEstante;
    private String estadoConservacion;
    private String estadoCirculacion;

    public Ejemplar() {
        this.estadoConservacion = "BUENO";
        this.estadoCirculacion = "DISPONIBLE";
    }

    public int getIdEjemplar() {
        return idEjemplar;
    }

    public void setIdEjemplar(int idEjemplar) {
        this.idEjemplar = idEjemplar;
    }

    public String getCodigoInventario() {
        return codigoInventario;
    }

    public void setCodigoInventario(String codigoInventario) {
        this.codigoInventario = codigoInventario;
    }

    public int getIdLibro() {
        return idLibro;
    }

    public void setIdLibro(int idLibro) {
        this.idLibro = idLibro;
    }

    public String getUbicacionEstante() {
        return ubicacionEstante;
    }

    public void setUbicacionEstante(String ubicacionEstante) {
        this.ubicacionEstante = ubicacionEstante;
    }

    public String getEstadoConservacion() {
        return estadoConservacion;
    }

    public void setEstadoConservacion(String estadoConservacion) {
        this.estadoConservacion = estadoConservacion;
    }

    public String getEstadoCirculacion() {
        return estadoCirculacion;
    }

    public void setEstadoCirculacion(String estadoCirculacion) {
        this.estadoCirculacion = estadoCirculacion;
    }
}
