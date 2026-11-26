package nominalibre.excepciones;

/** Las horas del mes están fuera de 0 a 300 o el valor de la hora no es mayor que 0. */
public class HorasInvalidasException extends NominaException {

    public HorasInvalidasException(String mensaje) {
        super(mensaje);
    }
}
