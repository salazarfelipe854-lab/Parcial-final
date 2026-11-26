package nominalibre.excepciones;

/**
 * Error al leer o escribir en la base de datos. Envuelve la SQLException
 * para que la ventana la muestre como mensaje y la aplicación siga abierta.
 */
public class PersistenciaException extends NominaException {

    public PersistenciaException(String mensaje) {
        super(mensaje);
    }

    public PersistenciaException(String mensaje, Throwable causa) {
        super(mensaje + (causa != null && causa.getMessage() != null ? "\nDetalle: " + causa.getMessage() : ""), causa);
    }
}
