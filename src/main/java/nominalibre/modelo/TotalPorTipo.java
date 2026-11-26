package nominalibre.modelo;

/** Fila de la consulta a): total de la nómina de un mes para un tipo de trabajador. */
public record TotalPorTipo(TipoTrabajador tipo, int cantidadPagos, double totalPagos,
        double totalBonos, double total) {
}
