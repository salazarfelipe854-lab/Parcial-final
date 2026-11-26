package nominalibre.modelo;

import java.time.LocalDate;
import nominalibre.excepciones.DocumentoInvalidoException;
import nominalibre.excepciones.FechaInvalidaException;
import nominalibre.excepciones.NombreInvalidoException;
import nominalibre.excepciones.SalarioInvalidoException;
import nominalibre.util.Formato;

/** Empleado de planta: salario base + auxilio de transporte. Es Bonificable. */
public class Planta extends Trabajador implements Bonificable {

    public static final double AUXILIO_TRANSPORTE = 200_000;
    /** Recibe auxilio si el salario base es menor o igual a 2 salarios de referencia. */
    public static final double TOPE_AUXILIO = 2 * SALARIO_REFERENCIA;

    private double salarioBase;

    public Planta(String documento, String nombre, LocalDate fechaIngreso, double salarioBase)
            throws DocumentoInvalidoException, NombreInvalidoException, FechaInvalidaException,
            SalarioInvalidoException {
        super(documento, nombre, fechaIngreso);
        setSalarioBase(salarioBase);
    }

    public double getSalarioBase() {
        return salarioBase;
    }

    public void setSalarioBase(double salarioBase) throws SalarioInvalidoException {
        if (!Double.isFinite(salarioBase) || salarioBase < SALARIO_REFERENCIA) {
            throw new SalarioInvalidoException("El salario base de planta no puede ser menor que el salario de referencia ("
                    + Formato.moneda(SALARIO_REFERENCIA) + "). Valor recibido: " + Formato.moneda(salarioBase) + ".");
        }
        this.salarioBase = salarioBase;
    }

    public boolean tieneAuxilioTransporte() {
        return salarioBase <= TOPE_AUXILIO;
    }

    @Override
    public TipoTrabajador getTipo() {
        return TipoTrabajador.PLANTA;
    }

    /** Salario base, más $200.000 de auxilio si el salario es ≤ 2 salarios de referencia. */
    @Override
    public double calcularPago() {
        return salarioBase + (tieneAuxilioTransporte() ? AUXILIO_TRANSPORTE : 0);
    }

    /** Planta es Bonificable: aplica el bono de antigüedad de la interface. */
    @Override
    public double calcularBono(LocalDate fechaLiquidacion) {
        return bonoAntiguedad(fechaLiquidacion);
    }

    @Override
    public String getDetalle() {
        return "Salario base " + Formato.moneda(salarioBase)
                + (tieneAuxilioTransporte() ? " + auxilio " + Formato.moneda(AUXILIO_TRANSPORTE) : " (sin auxilio)");
    }

    @Override
    public DatosTrabajador toDatos() {
        return new DatosTrabajador(getTipo(), getDocumento(), getNombre(), getFechaIngreso(),
                salarioBase, null, null, null);
    }
}
