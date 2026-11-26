package nominalibre.modelo;

import java.time.LocalDate;
import java.time.Period;

/**
 * Interface de la variante. La implementan SOLO Planta y PorHoras (el contratista no).
 * Bono de antigüedad: 1 % del pago por cada año completo trabajado a la fecha de
 * liquidación, con un máximo del 10 %.
 */
public interface Bonificable {

    int PORCENTAJE_POR_ANIO = 1;
    int PORCENTAJE_MAXIMO = 10;

    LocalDate getFechaIngreso();

    double calcularPago();

    /** Años completos trabajados a la fecha de liquidación. */
    default int aniosCompletos(LocalDate fechaLiquidacion) {
        return Math.max(0, Period.between(getFechaIngreso(), fechaLiquidacion).getYears());
    }

    /** Porcentaje de bono: 1 % por año completo, sin pasar del 10 %. */
    default int porcentajeBono(LocalDate fechaLiquidacion) {
        return Math.min(aniosCompletos(fechaLiquidacion) * PORCENTAJE_POR_ANIO, PORCENTAJE_MAXIMO);
    }

    /** Valor del bono redondeado al peso. */
    default double bonoAntiguedad(LocalDate fechaLiquidacion) {
        return Math.round(calcularPago() * porcentajeBono(fechaLiquidacion) / 100.0);
    }
}
