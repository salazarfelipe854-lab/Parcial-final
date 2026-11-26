package nominalibre.excepciones;

/** El salario base de planta o el valor del contrato es menor que el salario de referencia. */
public class SalarioInvalidoException extends NominaException {

    public SalarioInvalidoException(String mensaje) {
        super(mensaje);
    }
}
