package nominalibre.excepciones;

/**
 * Excepción base de la aplicación. Todas las excepciones propias heredan de ella,
 * así la ventana puede capturarlas en un solo lugar y mostrar su mensaje sin cerrarse.
 */
public class NominaException extends Exception {

    public NominaException(String mensaje) {
        super(mensaje);
    }

    public NominaException(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }
}
