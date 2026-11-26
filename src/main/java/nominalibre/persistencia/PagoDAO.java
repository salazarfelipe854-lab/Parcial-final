package nominalibre.persistencia;

import java.time.YearMonth;
import java.util.List;
import nominalibre.excepciones.PersistenciaException;
import nominalibre.modelo.Pago;
import nominalibre.modelo.TotalPorTipo;

/** Acceso a datos de los pagos liquidados. */
public interface PagoDAO {

    /** Guarda el pago y le asigna el id generado. */
    void insertar(Pago pago) throws PersistenciaException;

    void eliminar(int id) throws PersistenciaException;

    boolean existe(String documento, YearMonth periodo) throws PersistenciaException;

    /** Todos los pagos, con su trabajador reconstruido con el tipo correcto. */
    List<Pago> listar() throws PersistenciaException;

    /** Consulta a): total de la nómina de un mes por tipo de trabajador (los 3 tipos, aunque den 0). */
    List<TotalPorTipo> totalPorTipo(YearMonth periodo) throws PersistenciaException;
}
