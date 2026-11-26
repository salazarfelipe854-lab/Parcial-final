package nominalibre.vista;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import javax.swing.table.AbstractTableModel;
import nominalibre.modelo.Pago;
import nominalibre.util.Formato;

/** Modelo de la tabla de pagos liquidados: pago, bono y total de cada uno. */
public class TablaPagos extends AbstractTableModel {

    private static final String[] COLUMNAS = {"ID", "Mes", "Fecha liquidación", "Documento", "Nombre",
        "Tipo", "Horas", "Pago", "Bono", "Total"};
    private static final List<Function<Pago, Object>> VALORES = List.of(
            Pago::getId,
            p -> Formato.mes(p.getPeriodo()),
            p -> Formato.fecha(p.getFechaLiquidacion()),
            p -> p.getTrabajador().getDocumento(),
            p -> p.getTrabajador().getNombre(),
            p -> p.getTrabajador().getTipo(),
            p -> p.getHoras() == null ? "-" : p.getHoras(),
            p -> Formato.moneda(p.getValorPago()),
            p -> Formato.moneda(p.getBono()),
            p -> Formato.moneda(p.getTotal()));

    private List<Pago> pagos = new ArrayList<>();

    public void setPagos(List<Pago> lista) {
        pagos = new ArrayList<>(lista);
        fireTableDataChanged();
    }

    public Pago getPago(int fila) {
        return pagos.get(fila);
    }

    @Override
    public int getRowCount() {
        return pagos.size();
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
        return VALORES.get(columna).apply(pagos.get(fila));
    }
}
