package nominalibre.excepciones;

/** El trabajador ya tiene un pago liquidado en ese mes. */
public class LiquidacionDuplicadaException extends NominaException {

    public LiquidacionDuplicadaException(String mensaje) {
        super(mensaje);
    }
}
