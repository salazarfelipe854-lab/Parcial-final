package nominalibre.modelo;

import java.time.LocalDate;
import nominalibre.excepciones.DocumentoInvalidoException;
import nominalibre.excepciones.FechaInvalidaException;
import nominalibre.excepciones.HorasInvalidasException;
import nominalibre.excepciones.NombreInvalidoException;
import nominalibre.util.Formato;

/** Empleado por horas: horas × valor hora; las horas sobre 160 llevan 25 % de recargo. Es Bonificable. */
public class PorHoras extends Trabajador implements Bonificable {

    public static final int HORAS_MAXIMAS = 300;
    public static final int HORAS_ORDINARIAS = 160;
    public static final double RECARGO_EXTRA = 0.25;

    private double valorHora;
    private int horasMes;

    public PorHoras(String documento, String nombre, LocalDate fechaIngreso, double valorHora, int horasMes)
            throws DocumentoInvalidoException, NombreInvalidoException, FechaInvalidaException,
            HorasInvalidasException {
        super(documento, nombre, fechaIngreso);
        setValorHora(valorHora);
        setHorasMes(horasMes);
    }

    public double getValorHora() {
        return valorHora;
    }

    public void setValorHora(double valorHora) throws HorasInvalidasException {
        if (!Double.isFinite(valorHora) || valorHora <= 0) {
            throw new HorasInvalidasException("El valor de la hora debe ser mayor que 0. Valor recibido: "
                    + Formato.moneda(valorHora) + ".");
        }
        this.valorHora = valorHora;
    }

    public int getHorasMes() {
        return horasMes;
    }

    public void setHorasMes(int horasMes) throws HorasInvalidasException {
        if (horasMes < 0 || horasMes > HORAS_MAXIMAS) {
            throw new HorasInvalidasException("Las horas trabajadas en el mes deben estar entre 0 y "
                    + HORAS_MAXIMAS + ". Valor recibido: " + horasMes + ".");
        }
        this.horasMes = horasMes;
    }

    public int getHorasExtra() {
        return Math.max(0, horasMes - HORAS_ORDINARIAS);
    }

    public int getHorasOrdinarias() {
        return horasMes - getHorasExtra();
    }

    @Override
    public TipoTrabajador getTipo() {
        return TipoTrabajador.POR_HORAS;
    }

    /** Horas ordinarias × valor hora + horas sobre 160 × valor hora × 1,25. */
    @Override
    public double calcularPago() {
        double ordinarias = getHorasOrdinarias() * valorHora;
        double extra = getHorasExtra() * valorHora * (1 + RECARGO_EXTRA);
        return Math.round(ordinarias + extra);
    }

    /** Por horas es Bonificable: aplica el bono de antigüedad de la interface. */
    @Override
    public double calcularBono(LocalDate fechaLiquidacion) {
        return bonoAntiguedad(fechaLiquidacion);
    }

    @Override
    public String getDetalle() {
        return horasMes + " h × " + Formato.moneda(valorHora)
                + (getHorasExtra() > 0 ? " (" + getHorasExtra() + " h extra +25 %)" : "");
    }

    @Override
    public DatosTrabajador toDatos() {
        return new DatosTrabajador(getTipo(), getDocumento(), getNombre(), getFechaIngreso(),
                null, null, valorHora, horasMes);
    }
}
