package modelo;

public class ItemLoteLibro {

    private final int filaOrigen;
    private final String isbn;
    private final String titulo;
    private final int anioPublicacion;
    private final String edicion;
    private final int idCategoria;
    private final int idEditorial;
    private final int idAutorPrincipal;
    private final int cantidadEjemplares;
    private final String ubicacionEstante;

    public ItemLoteLibro(int filaOrigen, String isbn, String titulo, int anioPublicacion,
                         String edicion, int idCategoria, int idEditorial,
                         int idAutorPrincipal, int cantidadEjemplares, String ubicacionEstante) {
        this.filaOrigen = filaOrigen;
        this.isbn = isbn;
        this.titulo = titulo;
        this.anioPublicacion = anioPublicacion;
        this.edicion = edicion;
        this.idCategoria = idCategoria;
        this.idEditorial = idEditorial;
        this.idAutorPrincipal = idAutorPrincipal;
        this.cantidadEjemplares = cantidadEjemplares;
        this.ubicacionEstante = ubicacionEstante;
    }

    public int getFilaOrigen() {
        return filaOrigen;
    }

    public String getIsbn() {
        return isbn;
    }

    public String getTitulo() {
        return titulo;
    }

    public int getAnioPublicacion() {
        return anioPublicacion;
    }

    public String getEdicion() {
        return edicion;
    }

    public int getIdCategoria() {
        return idCategoria;
    }

    public int getIdEditorial() {
        return idEditorial;
    }

    public int getIdAutorPrincipal() {
        return idAutorPrincipal;
    }

    public int getCantidadEjemplares() {
        return cantidadEjemplares;
    }

    public String getUbicacionEstante() {
        return ubicacionEstante;
    }
}
