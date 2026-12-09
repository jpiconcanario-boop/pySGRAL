import java.io.File;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import modelo.ResultadoLoteLibro;
import modelo.SesionUsuario;
import negocio.AutenticacionNegocio;
import negocio.CalculoMoraStrategy;
import negocio.LibroNegocio;
import negocio.MoraDiariaLinealStrategy;

public class TestSGRAL {

    public static void main(String[] args) throws Exception {
        LibroNegocio libroNegocio = new LibroNegocio();

        // Lectura del JSON de ejemplo
        File jsonEjemplo = new File("D:\\PROGRAMACION APLICACIONES DE ESCRITORIO\\pySGRAL\\db\\lote_libros_ejemplo.json");
        if (!jsonEjemplo.exists()) {
            jsonEjemplo = new File("D:\\PROGRAMACION APLICACIONES DE ESCRITORIO\\PA\\lote_libros_ejemplo.json");
        }
        ResultadoLoteLibro resOk = libroNegocio.auditarArchivoJson(jsonEjemplo);
        verificar(resOk.getTotalLeidos() == 8, "Esperado totalLeidos=8");
        verificar(resOk.getValidos().size() == 8, "Esperado validos=8");
        verificar(resOk.getErrores().isEmpty(), "No deben existir errores en el lote de ejemplo");
        verificar(resOk.esLoteAptoParaImportar(), "El lote de ejemplo debe ser apto");

        // Rechazo de lote invalido
        File tmpInvalido = Files.createTempFile("lote_invalido_", ".json").toFile();
        tmpInvalido.deleteOnExit();
        String jsonBad = "["
                + "{\"isbn\":\"978-1-259-87297-6\",\"titulo\":\"Libro A\",\"anio_publicacion\":2020,\"edicion\":\"1ra\",\"id_categoria\":1,\"id_editorial\":1,\"id_autor_principal\":1,\"cantidad_ejemplares\":2,\"ubicacion_estante\":\"EST-A1\"},"
                + "{\"isbn\":\"978-1-259-87297-6\",\"titulo\":\"Libro B\",\"anio_publicacion\":1400,\"edicion\":\"1ra\",\"id_categoria\":1,\"id_editorial\":1,\"id_autor_principal\":1,\"cantidad_ejemplares\":0,\"ubicacion_estante\":\"\"}"
                + "]";
        Files.writeString(tmpInvalido.toPath(), jsonBad, StandardCharsets.UTF_8);

        ResultadoLoteLibro resBad = libroNegocio.auditarArchivoJson(tmpInvalido);
        verificar(!resBad.esLoteAptoParaImportar(), "Lote invalido debe quedar bloqueado");
        verificar(!resBad.getErrores().isEmpty(), "Lote invalido debe reportar errores");

        boolean rechazoConfirmacion = false;
        try {
            libroNegocio.confirmarImportacionAtomica(resBad);
        } catch (IllegalArgumentException ex) {
            rechazoConfirmacion = true;
        }
        verificar(rechazoConfirmacion, "confirmarImportacionAtomica debe rechazar lote con errores");

        // Calculo de mora
        CalculoMoraStrategy strategy = new MoraDiariaLinealStrategy();
        BigDecimal moraCero = strategy.calcular(0, new BigDecimal("1.50"));
        BigDecimal moraSeis = strategy.calcular(6, new BigDecimal("1.50"));
        verificar(new BigDecimal("0.00").compareTo(moraCero) == 0, "Mora de 0 dias debe ser 0.00");
        verificar(new BigDecimal("9.00").compareTo(moraSeis) == 0, "Mora de 6 dias debe ser 9.00");

        // Acceso por roles en bdsgral
        AutenticacionNegocio auth = new AutenticacionNegocio();
        SesionUsuario sAdmin = auth.iniciarSesion(false, "admin", "admin123");
        verificar(sAdmin.esAdmin(), "admin debe tener rol ADMIN");

        SesionUsuario sBiblio = auth.iniciarSesion(false, "biblio", "biblio123");
        verificar(sBiblio.esBibliotecario(), "biblio debe tener rol BIBLIOTECARIO");

        SesionUsuario sLectorCod = auth.iniciarSesion(true, "LEC-001", "lector123");
        verificar(sLectorCod.esLector(), "LEC-001 debe tener rol LECTOR");

        SesionUsuario sLectorDni = auth.iniciarSesion(true, "71234567", "lector123");
        verificar(sLectorDni.esLector() && "LEC-001".equals(sLectorDni.getIdentificador()),
                "DNI 71234567 debe autenticar a LEC-001");

        boolean rechazoClave = false;
        try {
            auth.iniciarSesion(false, "admin", "incorrecta");
        } catch (IllegalArgumentException ex) {
            rechazoClave = true;
        }
        verificar(rechazoClave, "Clave invalida debe ser rechazada");

        System.out.println("PRUEBAS_OK");
    }

    private static void verificar(boolean cond, String msg) {
        if (!cond) {
            throw new AssertionError(msg);
        }
    }
}
