package nominalibre.patron;

import java.util.function.Consumer;
import nominalibre.modelo.Pago;
import nominalibre.util.Formato;

/** Acumula el total liquidado en la sesión y lo muestra al terminar (al cerrar la aplicación). */
public class ContabilidadObserver implements PagoObserver {

    private final Consumer<String> salida;
    private double totalSesion;
    private int pagosSesion;

    /** @param salida dónde se muestra el total (la ventana le pasa un cuadro de mensaje) */
    public ContabilidadObserver(Consumer<String> salida) {
        this.salida = salida;
    }

    @Override
    public void actualizar(Pago pago) {
        totalSesion += pago.getTotal();
        pagosSesion++;
    }

    public double getTotalSesion() {
        return totalSesion;
    }

    public int getPagosSesion() {
        return pagosSesion;
    }

    public String getResumen() {
        return pagosSesion + " pago(s) liquidado(s) en la sesión por " + Formato.moneda(totalSesion);
    }

    /** Se llama al terminar la sesión. */
    public void mostrarTotal() {
        salida.accept("Total liquidado en la sesión: " + Formato.moneda(totalSesion)
                + "\nPagos liquidados en la sesión: " + pagosSesion);
    }
}
