package nominalibre.persistencia;

import java.time.YearMonth;
import java.util.List;
import nominalibre.excepciones.PersistenciaException;
import nominalibre.modelo.Trabajador;

/** Acceso a datos de los trabajadores. */
public interface TrabajadorDAO {

    void insertar(Trabajador trabajador) throws PersistenciaException;

    void actualizar(Trabajador trabajador) throws PersistenciaException;

    void eliminar(String documento) throws PersistenciaException;

    boolean existe(String documento) throws PersistenciaException;

    /** Todos los trabajadores, cada uno reconstruido con su tipo correcto. */
    List<Trabajador> listar() throws PersistenciaException;

    /** Consulta b): trabajadores vinculados en ese mes que no tienen pago liquidado en él. */
    List<Trabajador> listarSinPago(YearMonth periodo) throws PersistenciaException;
}
