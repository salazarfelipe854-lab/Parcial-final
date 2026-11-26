package nominalibre.patron;

import nominalibre.modelo.Pago;

/** Observador del patrón Observer: recibe cada pago que liquida el {@link Liquidador}. */
public interface PagoObserver {

    void actualizar(Pago pago);

    /** Nombre para mostrar en la ventana. */
    default String getNombre() {
        return getClass().getSimpleName();
    }
}
