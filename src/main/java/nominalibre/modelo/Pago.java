package nominalibre.modelo;

import java.time.LocalDate;
import java.time.YearMonth;
import nominalibre.excepciones.FechaInvalidaException;
import nominalibre.util.Formato;

/** Pago liquidado de un trabajador en un mes. Queda guardado tal como se liquidó. */
public class Pago {

    private int id;                              // lo asigna la base de datos
    private final Trabajador trabajador;         // objeto de su tipo correcto
    private final LocalDate fechaLiquidacion;
    private final Integer horas;                 // horas liquidadas (solo por horas)
    private final double valorPago;
    private final double bono;
    private final double total;

    /** Liquida el pago: los valores los calcula el trabajador con polimorfismo. */
    public Pago(Trabajador trabajador, LocalDate fechaLiquidacion) throws FechaInvalidaException {
        if (fechaLiquidacion == null) {
            throw new FechaInvalidaException("Seleccione la fecha de liquidación.");
        }
        if (fechaLiquidacion.isBefore(trabajador.getFechaIngreso())) {
            throw new FechaInvalidaException("La fecha de liquidación (" + fechaLiquidacion
                    + ") no puede ser anterior a la fecha de ingreso de " + trabajador.getNombre()
                    + " (" + trabajador.getFechaIngreso() + ").");
        }
        this.trabajador = trabajador;
        this.fechaLiquidacion = fechaLiquidacion;
        this.horas = trabajador.toDatos().horasMes();
        this.valorPago = trabajador.calcularPago();
        this.bono = trabajador.calcularBono(fechaLiquidacion);
        this.total = trabajador.calcularTotal(fechaLiquidacion);
    }

    /** Reconstruye un pago leído de la base de datos. */
    public Pago(int id, Trabajador trabajador, LocalDate fechaLiquidacion, Integer horas,
            double valorPago, double bono, double total) {
        this.id = id;
        this.trabajador = trabajador;
        this.fechaLiquidacion = fechaLiquidacion;
        this.horas = horas;
        this.valorPago = valorPago;
        this.bono = bono;
        this.total = total;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public Trabajador getTrabajador() {
        return trabajador;
    }

    /** Mes liquidado: el de la fecha de liquidación. */
    public YearMonth getPeriodo() {
        return YearMonth.from(fechaLiquidacion);
    }

    public LocalDate getFechaLiquidacion() {
        return fechaLiquidacion;
    }

    public Integer getHoras() {
        return horas;
    }

    public double getValorPago() {
        return valorPago;
    }

    public double getBono() {
        return bono;
    }

    public double getTotal() {
        return total;
    }

    @Override
    public String toString() {
        return trabajador.getDocumento() + " " + Formato.mes(getPeriodo()) + ": pago " + Formato.moneda(valorPago)
                + " + bono " + Formato.moneda(bono) + " = " + Formato.moneda(total);
    }
}
