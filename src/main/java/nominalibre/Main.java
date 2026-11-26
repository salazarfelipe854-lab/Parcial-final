package nominalibre;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import nominalibre.excepciones.PersistenciaException;
import nominalibre.patron.Liquidador;
import nominalibre.persistencia.ConexionBD;
import nominalibre.persistencia.PagoDAO;
import nominalibre.persistencia.PagoDAOJdbc;
import nominalibre.persistencia.TrabajadorDAO;
import nominalibre.persistencia.TrabajadorDAOJdbc;
import nominalibre.servicio.NominaServicio;
import nominalibre.vista.VentanaPrincipal;

/** Punto de entrada: arma las capas y abre la ventana. */
public class Main {

    /** Archivo SQLite; se crea en la carpeta desde donde se ejecuta la aplicación. */
    private static final String ARCHIVO_BD = "nomina.db";

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            usarLookAndFeelNimbus();
            ConexionBD conexion = new ConexionBD(ARCHIVO_BD);
            String errorBD = null;
            try {
                conexion.crearTablas();
            } catch (PersistenciaException e) {
                errorBD = e.getMessage();   // la ventana se abre igual y muestra el error
            }
            TrabajadorDAO trabajadorDAO = new TrabajadorDAOJdbc(conexion);
            PagoDAO pagoDAO = new PagoDAOJdbc(conexion);
            NominaServicio servicio = new NominaServicio(trabajadorDAO, pagoDAO);
            Liquidador liquidador = new Liquidador(pagoDAO);

            VentanaPrincipal ventana = new VentanaPrincipal(servicio, liquidador);
            ventana.setVisible(true);
            if (errorBD != null) {
                javax.swing.JOptionPane.showMessageDialog(ventana, errorBD, "Base de datos",
                        javax.swing.JOptionPane.ERROR_MESSAGE);
            }
            ventana.cargarDatos();
        });
    }

    private static void usarLookAndFeelNimbus() {
        try {
            for (UIManager.LookAndFeelInfo info : UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    UIManager.setLookAndFeel(info.getClassName());
                    return;
                }
            }
        } catch (ReflectiveOperationException | javax.swing.UnsupportedLookAndFeelException e) {
            // Se queda con el aspecto por defecto
        }
    }
}
