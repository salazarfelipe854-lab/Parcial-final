package nominalibre.persistencia;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import nominalibre.excepciones.PersistenciaException;

/**
 * Clase de conexión a SQLite. Cada operación pide una conexión nueva y la cierra
 * con try-con-recursos. Al iniciar crea las tablas con el script database/nomina.sql.
 */
public class ConexionBD {

    private static final String SCRIPT = "/nomina.sql";

    private final String url;

    /** @param archivoBD ruta del archivo SQLite, por ejemplo "nomina.db" */
    public ConexionBD(String archivoBD) {
        this.url = "jdbc:sqlite:" + archivoBD;
    }

    /** Abre una conexión con las llaves foráneas activadas. Quien la pide la cierra. */
    public Connection abrir() throws SQLException {
        Connection conexion = DriverManager.getConnection(url);
        try (PreparedStatement ps = conexion.prepareStatement("PRAGMA foreign_keys = ON")) {
            ps.execute();
        } catch (SQLException e) {
            conexion.close();
            throw e;
        }
        return conexion;
    }

    /** Ejecuta el script de creación (CREATE ... IF NOT EXISTS: no borra datos). */
    public void crearTablas() throws PersistenciaException {
        String script = leerScript();
        try (Connection conexion = abrir()) {
            for (String sentencia : separarSentencias(script)) {
                try (PreparedStatement ps = conexion.prepareStatement(sentencia)) {
                    ps.execute();
                }
            }
        } catch (SQLException e) {
            throw new PersistenciaException("No se pudo crear o abrir la base de datos.", e);
        }
    }

    private String leerScript() throws PersistenciaException {
        try (InputStream entrada = ConexionBD.class.getResourceAsStream(SCRIPT)) {
            if (entrada == null) {
                throw new PersistenciaException("No se encontró el script " + SCRIPT + " en el proyecto.");
            }
            return new String(entrada.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new PersistenciaException("No se pudo leer el script de la base de datos.", e);
        }
    }

    /** Quita los comentarios -- y separa el script por ';'. */
    static List<String> separarSentencias(String script) {
        String sinComentarios = script.replaceAll("--[^\\n]*", "");
        List<String> sentencias = new ArrayList<>();
        for (String sentencia : sinComentarios.split(";")) {
            if (!sentencia.isBlank()) {
                sentencias.add(sentencia.trim());
            }
        }
        return sentencias;
    }
}
