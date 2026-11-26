package nominalibre.modelo;

import nominalibre.excepciones.NominaException;

/**
 * Tipos de trabajador. Cada constante sabe crear el objeto de SU subclase, así que
 * reconstruir desde la base de datos o desde el formulario no necesita switch ni if.
 */
public enum TipoTrabajador {

    PLANTA("Planta") {
        @Override
        public Trabajador crear(DatosTrabajador d) throws NominaException {
            return new Planta(d.documento(), d.nombre(), d.fechaIngreso(), d.salarioBase());
        }
    },
    CONTRATISTA("Contratista") {
        @Override
        public Trabajador crear(DatosTrabajador d) throws NominaException {
            return new Contratista(d.documento(), d.nombre(), d.fechaIngreso(), d.valorContrato());
        }
    },
    POR_HORAS("Por horas") {
        @Override
        public Trabajador crear(DatosTrabajador d) throws NominaException {
            return new PorHoras(d.documento(), d.nombre(), d.fechaIngreso(), d.valorHora(), d.horasMes());
        }
    };

    private final String nombre;

    TipoTrabajador(String nombre) {
        this.nombre = nombre;
    }

    /** Crea el trabajador de la subclase correcta; las validaciones las hacen los setters. */
    public abstract Trabajador crear(DatosTrabajador datos) throws NominaException;

    @Override
    public String toString() {
        return nombre;
    }
}
