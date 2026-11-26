package nominalibre.modelo;

import java.time.LocalDate;
import nominalibre.excepciones.NominaException;

/**
 * Datos planos de un trabajador (como una fila de la tabla trabajador).
 * Los campos que no aplican al tipo van en null.
 */
public record DatosTrabajador(
        TipoTrabajador tipo,
        String documento,
        String nombre,
        LocalDate fechaIngreso,
        Double salarioBase,     // solo planta
        Double valorContrato,   // solo contratista
        Double valorHora,       // solo por horas
        Integer horasMes) {     // solo por horas

    /** Crea el objeto de su tipo correcto (Planta, Contratista o PorHoras). */
    public Trabajador crearTrabajador() throws NominaException {
        return tipo.crear(this);
    }
}
