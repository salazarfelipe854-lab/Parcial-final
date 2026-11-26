package nominalibre.vista;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import javax.swing.table.AbstractTableModel;
import nominalibre.modelo.Trabajador;
import nominalibre.util.Formato;

/** Modelo de la tabla de trabajadores: tipo y pago del mes calculado (R5). */
public class TablaTrabajadores extends AbstractTableModel {

    private static final String[] COLUMNAS = {"Documento", "Nombre", "Tipo", "Fecha de ingreso",
        "Datos del tipo", "Pago del mes"};
    private static final List<Function<Trabajador, Object>> VALORES = List.of(
            Trabajador::getDocumento,
            Trabajador::getNombre,
            Trabajador::getTipo,
            t -> Formato.fecha(t.getFechaIngreso()),
            Trabajador::getDetalle,
            t -> Formato.moneda(t.calcularPago()));   // polimorfismo

    private List<Trabajador> trabajadores = new ArrayList<>();

    public void setTrabajadores(List<Trabajador> lista) {
        trabajadores = new ArrayList<>(lista);
        fireTableDataChanged();
    }

    public Trabajador getTrabajador(int fila) {
        return trabajadores.get(fila);
    }

    @Override
    public int getRowCount() {
        return trabajadores.size();
    }

    @Override
    public int getColumnCount() {
        return COLUMNAS.length;
    }

    @Override
    public String getColumnName(int columna) {
        return COLUMNAS[columna];
    }

    @Override
    public Object getValueAt(int fila, int columna) {
        return VALORES.get(columna).apply(trabajadores.get(fila));
    }
}
