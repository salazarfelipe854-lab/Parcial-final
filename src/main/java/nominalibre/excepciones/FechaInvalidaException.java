package nominalibre.excepciones;

/** Falta una fecha o la fecha de liquidación es anterior a la fecha de ingreso. */
public class FechaInvalidaException extends NominaException {

    public FechaInvalidaException(String mensaje) {
        super(mensaje);
    }
}
