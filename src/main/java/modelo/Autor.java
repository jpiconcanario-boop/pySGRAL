package modelo;

public class Autor {

    private int idAutor;
    private String nombres;
    private String apellidos;
    private String nacionalidad;
    private boolean activo;

    public Autor() {
        this.activo = true;
    }

    public Autor(int idAutor, String nombres, String apellidos, String nacionalidad, boolean activo) {
        this.idAutor = idAutor;
        this.nombres = nombres;
        this.apellidos = apellidos;
        this.nacionalidad = nacionalidad;
        this.activo = activo;
    }

    public int getIdAutor() {
        return idAutor;
    }

    public void setIdAutor(int idAutor) {
        this.idAutor = idAutor;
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

    public String getNacionalidad() {
        return nacionalidad;
    }

    public void setNacionalidad(String nacionalidad) {
        this.nacionalidad = nacionalidad;
    }

    public boolean isActivo() {
        return activo;
    }

    public void setActivo(boolean activo) {
        this.activo = activo;
    }

    @Override
    public String toString() {
        String ape = apellidos != null ? apellidos.trim() : "";
        String nom = nombres != null ? nombres.trim() : "";
        if (!ape.isEmpty() && !nom.isEmpty()) {
            return ape + ", " + nom;
        }
        return !ape.isEmpty() ? ape : nom;
    }
}
