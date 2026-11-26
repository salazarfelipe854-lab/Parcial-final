package nominalibre.excepciones;

/** El nombre del trabajador está vacío. */
public class NombreInvalidoException extends NominaException {

    public NombreInvalidoException(String mensaje) {
        super(mensaje);
    }
}
