package conexion;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

// Conexion singleton a PostgreSQL
public final class ConexionPostgres {

    private static ConexionPostgres instancia;
    private Connection conexion;

    private final String url = System.getProperty("sgral.db.url",
            System.getenv().getOrDefault("SGRAL_DB_URL", "jdbc:postgresql://localhost:5432/bdsgral"));
    private final String user = System.getProperty("sgral.db.user",
            System.getenv().getOrDefault("SGRAL_DB_USER", "postgres"));
    private final String password = System.getProperty("sgral.db.password",
            System.getenv().getOrDefault("SGRAL_DB_PASSWORD", "123"));

    private ConexionPostgres() {
    }

    public static synchronized ConexionPostgres getInstancia() {
        if (instancia == null) {
            instancia = new ConexionPostgres();
        }
        return instancia;
    }

    public synchronized Connection getConexion() throws SQLException {
        if (conexion == null || conexion.isClosed() || !conexion.isValid(2)) {
            conexion = DriverManager.getConnection(url, user, password);
        }
        return conexion;
    }

    public String getUrlDestino() {
        return url;
    }
}
