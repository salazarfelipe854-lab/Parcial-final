package nominalibre.excepciones;

/** El documento no tiene entre 6 y 10 dígitos o ya existe otro trabajador con ese documento. */
public class DocumentoInvalidoException extends NominaException {

    public DocumentoInvalidoException(String mensaje) {
        super(mensaje);
    }
}
