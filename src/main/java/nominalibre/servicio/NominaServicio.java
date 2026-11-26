package nominalibre.servicio;

import java.time.YearMonth;
import java.util.List;
import nominalibre.excepciones.DocumentoInvalidoException;
import nominalibre.excepciones.NominaException;
import nominalibre.modelo.DatosTrabajador;
import nominalibre.modelo.Pago;
import nominalibre.modelo.TotalPorTipo;
import nominalibre.modelo.Trabajador;
import nominalibre.persistencia.PagoDAO;
import nominalibre.persistencia.TrabajadorDAO;

/**
 * Reglas que necesitan la base de datos (documento repetido) y puente entre la ventana
 * y los DAO. La ventana nunca crea objetos del modelo ni escribe SQL.
 */
public class NominaServicio {

    private final TrabajadorDAO trabajadorDAO;
    private final PagoDAO pagoDAO;

    public NominaServicio(TrabajadorDAO trabajadorDAO, PagoDAO pagoDAO) {
        this.trabajadorDAO = trabajadorDAO;
        this.pagoDAO = pagoDAO;
    }

    /** Crea el trabajador de su tipo (valida en el modelo), revisa que el documento no exista y lo guarda. */
    public Trabajador registrar(DatosTrabajador datos) throws NominaException {
        Trabajador trabajador = datos.crearTrabajador();
        if (trabajadorDAO.existe(trabajador.getDocumento())) {
            throw new DocumentoInvalidoException("Ya existe un trabajador con el documento "
                    + trabajador.getDocumento() + ". El documento no se puede repetir.");
        }
        trabajadorDAO.insertar(trabajador);
        return trabajador;
    }

    public Trabajador actualizar(DatosTrabajador datos) throws NominaException {
        Trabajador trabajador = datos.crearTrabajador();
        trabajadorDAO.actualizar(trabajador);
        return trabajador;
    }

    /** Elimina el trabajador y, en cascada, sus pagos. */
    public void eliminar(String documento) throws NominaException {
        trabajadorDAO.eliminar(documento);
    }

    public List<Trabajador> listarTrabajadores() throws NominaException {
        return trabajadorDAO.listar();
    }

    public List<Pago> listarPagos() throws NominaException {
        return pagoDAO.listar();
    }

    public void eliminarPago(int id) throws NominaException {
        pagoDAO.eliminar(id);
    }

    /** Consulta a): total de la nómina de un mes, por tipo de trabajador. */
    public List<TotalPorTipo> totalNominaPorTipo(YearMonth periodo) throws NominaException {
        return pagoDAO.totalPorTipo(periodo);
    }

    /** Consulta b): trabajadores que no tienen pago liquidado en el mes. */
    public List<Trabajador> trabajadoresSinPago(YearMonth periodo) throws NominaException {
        return trabajadorDAO.listarSinPago(periodo);
    }
}
