package modelo;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class ResultadoLoteLibro {

    private int totalLeidos;
    private final List<ItemLoteLibro> validos = new ArrayList<>();
    private final List<String> errores = new ArrayList<>();
    private int librosInsertados;
    private int ejemplaresInsertados;

    public int getTotalLeidos() {
        return totalLeidos;
    }

    public void setTotalLeidos(int totalLeidos) {
        this.totalLeidos = totalLeidos;
    }

    public List<ItemLoteLibro> getValidos() {
        return validos;
    }

    public List<String> getErrores() {
        return Collections.unmodifiableList(errores);
    }

    public void agregarValido(ItemLoteLibro item) {
        validos.add(item);
    }

    public void agregarError(String detalle) {
        errores.add(detalle);
    }

    public boolean esLoteAptoParaImportar() {
        return !validos.isEmpty() && errores.isEmpty();
    }

    public int getLibrosInsertados() {
        return librosInsertados;
    }

    public void setLibrosInsertados(int librosInsertados) {
        this.librosInsertados = librosInsertados;
    }

    public int getEjemplaresInsertados() {
        return ejemplaresInsertados;
    }

    public void setEjemplaresInsertados(int ejemplaresInsertados) {
        this.ejemplaresInsertados = ejemplaresInsertados;
    }
}
