package nominalibre.modelo;

import java.time.LocalDate;
import nominalibre.excepciones.DocumentoInvalidoException;
import nominalibre.excepciones.FechaInvalidaException;
import nominalibre.excepciones.NombreInvalidoException;

/**
 * Clase abstracta de la jerarquía: Planta, Contratista y PorHoras heredan de ella.
 * Los atributos son privados y solo cambian por setters que validan ANTES de modificar el objeto.
 * Cada subclase resuelve su propio cálculo (polimorfismo): nadie pregunta por el tipo.
 */
public abstract class Trabajador {

    /** Salario de referencia del enunciado. */
    public static final double SALARIO_REFERENCIA = 1_400_000;

    private String documento;
    private String nombre;
    private LocalDate fechaIngreso;

    protected Trabajador(String documento, String nombre, LocalDate fechaIngreso)
            throws DocumentoInvalidoException, NombreInvalidoException, FechaInvalidaException {
        setDocumento(documento);
        setNombre(nombre);
        setFechaIngreso(fechaIngreso);
    }

    // ================= Comportamiento polimórfico =================

    /** Tipo del trabajador (cada subclase devuelve el suyo). */
    public abstract TipoTrabajador getTipo();

    /** Pago del mes según las reglas de cada tipo. */
    public abstract double calcularPago();

    /**
     * Bono del mes a la fecha de liquidación. Un trabajador, en general, no recibe bono;
     * los tipos que implementan {@link Bonificable} (planta y por horas) sobrescriben este método.
     */
    public double calcularBono(LocalDate fechaLiquidacion) {
        return 0;
    }

    /** Total a pagar = pago + bono. Sirve para todos los tipos sin preguntar cuál es. */
    public final double calcularTotal(LocalDate fechaLiquidacion) {
        return calcularPago() + calcularBono(fechaLiquidacion);
    }

    /** Resumen de los datos propios del tipo, para mostrar en la tabla. */
    public abstract String getDetalle();

    /** Copia plana de los datos: la usan el formulario y la base de datos. */
    public abstract DatosTrabajador toDatos();

    // ================= Encapsulamiento =================

    public String getDocumento() {
        return documento;
    }

    public void setDocumento(String documento) throws DocumentoInvalidoException {
        String valor = documento == null ? "" : documento.trim();
        if (!valor.matches("\\d{6,10}")) {
            throw new DocumentoInvalidoException("El documento debe tener entre 6 y 10 dígitos, sin puntos ni letras. "
                    + "Valor recibido: \"" + valor + "\".");
        }
        this.documento = valor;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) throws NombreInvalidoException {
        String valor = nombre == null ? "" : nombre.trim();
        if (valor.isEmpty()) {
            throw new NombreInvalidoException("El nombre del trabajador es obligatorio.");
        }
        this.nombre = valor;
    }

    public LocalDate getFechaIngreso() {
        return fechaIngreso;
    }

    public void setFechaIngreso(LocalDate fechaIngreso) throws FechaInvalidaException {
        if (fechaIngreso == null) {
            throw new FechaInvalidaException("La fecha de ingreso es obligatoria.");
        }
        this.fechaIngreso = fechaIngreso;
    }

    @Override
    public String toString() {
        return documento + " - " + nombre + " (" + getTipo() + ")";
    }
}
