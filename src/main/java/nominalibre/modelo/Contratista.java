package nominalibre.modelo;

import java.time.LocalDate;
import nominalibre.excepciones.DocumentoInvalidoException;
import nominalibre.excepciones.FechaInvalidaException;
import nominalibre.excepciones.NombreInvalidoException;
import nominalibre.excepciones.SalarioInvalidoException;
import nominalibre.util.Formato;

/** Contratista: valor mensual del contrato menos 11 % de retención. NO es Bonificable. */
public class Contratista extends Trabajador {

    public static final double RETENCION = 0.11;

    private double valorContrato;

    public Contratista(String documento, String nombre, LocalDate fechaIngreso, double valorContrato)
            throws DocumentoInvalidoException, NombreInvalidoException, FechaInvalidaException,
            SalarioInvalidoException {
        super(documento, nombre, fechaIngreso);
        setValorContrato(valorContrato);
    }

    public double getValorContrato() {
        return valorContrato;
    }

    public void setValorContrato(double valorContrato) throws SalarioInvalidoException {
        if (!Double.isFinite(valorContrato) || valorContrato < SALARIO_REFERENCIA) {
            throw new SalarioInvalidoException("El valor mensual del contrato no puede ser menor que el salario de referencia ("
                    + Formato.moneda(SALARIO_REFERENCIA) + "). Valor recibido: " + Formato.moneda(valorContrato) + ".");
        }
        this.valorContrato = valorContrato;
    }

    public double calcularRetencion() {
        return Math.round(valorContrato * RETENCION);
    }

    @Override
    public TipoTrabajador getTipo() {
        return TipoTrabajador.CONTRATISTA;
    }

    /** Valor del contrato menos la retención del 11 %. */
    @Override
    public double calcularPago() {
        return valorContrato - calcularRetencion();
    }

    @Override
    public String getDetalle() {
        return "Contrato " + Formato.moneda(valorContrato) + " - retención 11 % (" + Formato.moneda(calcularRetencion()) + ")";
    }

    @Override
    public DatosTrabajador toDatos() {
        return new DatosTrabajador(getTipo(), getDocumento(), getNombre(), getFechaIngreso(),
                null, valorContrato, null, null);
    }
}
