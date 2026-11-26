package nominalibre.excepciones;

/** Un dato escrito en la ventana no tiene el formato esperado (por ejemplo, letras en un valor en pesos). */
public class EntradaInvalidaException extends NominaException {

    public EntradaInvalidaException(String mensaje) {
        super(mensaje);
    }
}
