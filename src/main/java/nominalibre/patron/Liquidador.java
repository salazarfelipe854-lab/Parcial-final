package nominalibre.patron;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import nominalibre.excepciones.FechaInvalidaException;
import nominalibre.excepciones.LiquidacionDuplicadaException;
import nominalibre.excepciones.NominaException;
import nominalibre.modelo.Pago;
import nominalibre.modelo.Trabajador;
import nominalibre.persistencia.PagoDAO;
import nominalibre.util.Formato;

/**
 * Sujeto del patrón Observer. Cada vez que liquida (y guarda) un pago notifica a sus
 * observadores. Solo conoce la interface {@link PagoObserver}, no las clases concretas.
 */
public class Liquidador {

    private final List<PagoObserver> observadores = new ArrayList<>();
    private final PagoDAO pagoDAO;

    public Liquidador(PagoDAO pagoDAO) {
        this.pagoDAO = pagoDAO;
    }

    public void agregarObservador(PagoObserver observador) {
        if (observador != null && !observadores.contains(observador)) {
            observadores.add(observador);
        }
    }

    public void quitarObservador(PagoObserver observador) {
        observadores.remove(observador);
    }

    public List<String> getNombresObservadores() {
        List<String> nombres = new ArrayList<>();
        for (PagoObserver observador : observadores) {
            nombres.add(observador.getNombre());
        }
        return nombres;
    }

    /** Liquida el mes de la fecha indicada, guarda el pago y notifica a los observadores. */
    public Pago liquidar(Trabajador trabajador, LocalDate fechaLiquidacion) throws NominaException {
        if (fechaLiquidacion == null) {
            throw new FechaInvalidaException("Seleccione la fecha de liquidación.");
        }
        YearMonth periodo = YearMonth.from(fechaLiquidacion);
        if (pagoDAO.existe(trabajador.getDocumento(), periodo)) {
            throw new LiquidacionDuplicadaException(trabajador.getNombre() + " (" + trabajador.getDocumento()
                    + ") ya tiene un pago liquidado en " + Formato.mes(periodo) + ".");
        }
        Pago pago = new Pago(trabajador, fechaLiquidacion);   // el cálculo es polimórfico
        pagoDAO.insertar(pago);
        notificarObservadores(pago);
        return pago;
    }

    /** Liquida varios trabajadores; si alguno falla, sigue con los demás y reporta el error. */
    public ResumenLiquidacion liquidarTodos(List<Trabajador> trabajadores, LocalDate fechaLiquidacion) {
        List<Pago> pagos = new ArrayList<>();
        List<String> errores = new ArrayList<>();
        for (Trabajador trabajador : trabajadores) {
            try {
                pagos.add(liquidar(trabajador, fechaLiquidacion));
            } catch (NominaException e) {
                errores.add(trabajador.getDocumento() + ": " + e.getMessage());
            }
        }
        return new ResumenLiquidacion(pagos, errores);
    }

    private void notificarObservadores(Pago pago) {
        for (PagoObserver observador : new ArrayList<>(observadores)) {
            observador.actualizar(pago);
        }
    }
}
