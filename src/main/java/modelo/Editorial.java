package modelo;

public class Editorial {

    private int idEditorial;
    private String nombre;
    private String pais;
    private boolean activo;

    public Editorial() {
        this.activo = true;
    }

    public Editorial(int idEditorial, String nombre, String pais, boolean activo) {
        this.idEditorial = idEditorial;
        this.nombre = nombre;
        this.pais = pais;
        this.activo = activo;
    }

    public int getIdEditorial() {
        return idEditorial;
    }

    public void setIdEditorial(int idEditorial) {
        this.idEditorial = idEditorial;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getPais() {
        return pais;
    }

    public void setPais(String pais) {
        this.pais = pais;
    }

    public boolean isActivo() {
        return activo;
    }

    public void setActivo(boolean activo) {
        this.activo = activo;
    }

    @Override
    public String toString() {
        return nombre != null ? nombre : "";
    }
}
