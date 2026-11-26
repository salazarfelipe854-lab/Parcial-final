package nominalibre.patron;

import java.util.function.Consumer;
import nominalibre.modelo.Pago;
import nominalibre.modelo.Trabajador;
import nominalibre.util.Formato;

/** Muestra una alerta cuando un pago supera $8.000.000. Se puede quitar y volver a agregar. */
public class AlertaObserver implements PagoObserver {

    public static final double LIMITE = 8_000_000;

    private final Consumer<String> salida;

    /** @param salida dónde se muestra la alerta (la ventana le pasa un cuadro de advertencia) */
    public AlertaObserver(Consumer<String> salida) {
        this.salida = salida;
    }

    @Override
    public void actualizar(Pago pago) {
        if (pago.getTotal() > LIMITE) {
            Trabajador t = pago.getTrabajador();
            salida.accept("ALERTA: el pago de " + t.getNombre() + " (" + t.getDocumento() + ", " + t.getTipo()
                    + ") de " + Formato.mes(pago.getPeriodo()) + " es " + Formato.moneda(pago.getTotal())
                    + " y supera " + Formato.moneda(LIMITE) + ".");
        }
    }
}
