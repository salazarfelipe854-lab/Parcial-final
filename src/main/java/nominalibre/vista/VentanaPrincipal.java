package nominalibre.vista;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.text.ParseException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.Month;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.format.TextStyle;
import java.time.temporal.TemporalAdjusters;
import java.util.Calendar;
import java.util.Date;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSeparator;
import javax.swing.JSpinner;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SpinnerDateModel;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import nominalibre.excepciones.EntradaInvalidaException;
import nominalibre.excepciones.NominaException;
import nominalibre.modelo.DatosTrabajador;
import nominalibre.modelo.Pago;
import nominalibre.modelo.TipoTrabajador;
import nominalibre.modelo.TotalPorTipo;
import nominalibre.modelo.Trabajador;
import nominalibre.patron.AlertaObserver;
import nominalibre.patron.ContabilidadObserver;
import nominalibre.patron.Liquidador;
import nominalibre.patron.ResumenLiquidacion;
import nominalibre.servicio.NominaServicio;
import nominalibre.util.Formato;

/**
 * Ventana principal. Solo muestra y captura datos: no tiene reglas de negocio ni SQL.
 * Usa NominaServicio (trabajadores y consultas) y Liquidador (sujeto del patrón Observer).
 * Toda acción pasa por {@link #ejecutar}: si hay una excepción se muestra el mensaje y la ventana sigue abierta.
 */
public class VentanaPrincipal extends JFrame {

    private final NominaServicio servicio;
    private final Liquidador liquidador;
    private final ContabilidadObserver contabilidad;
    private final AlertaObserver alerta;

    // ---------- Pestaña Trabajadores ----------
    private final JComboBox<TipoTrabajador> cbTipo = new JComboBox<>(TipoTrabajador.values());
    private final JTextField txtDocumento = new JTextField(16);
    private final JTextField txtNombre = new JTextField(16);
    private final JSpinner spFechaIngreso = crearSelectorFecha(LocalDate.now());
    private final JTextField txtSalarioBase = new JTextField(16);
    private final JTextField txtValorContrato = new JTextField(16);
    private final JTextField txtValorHora = new JTextField(16);
    private final JTextField txtHorasMes = new JTextField(16);
    /** Campos que solo aplican a cada tipo (se habilitan según el tipo elegido, R6). */
    private final Map<TipoTrabajador, List<JTextField>> camposPorTipo = new EnumMap<>(TipoTrabajador.class);
    private final JButton btnNuevo = new JButton("Nuevo");
    private final JButton btnGuardar = new JButton("Guardar");
    private final JButton btnGuardarCambios = new JButton("Guardar cambios");
    private final JButton btnEliminar = new JButton("Eliminar");
    private final TablaTrabajadores modeloTrabajadores = new TablaTrabajadores();
    private final JTable tablaTrabajadores = new JTable(modeloTrabajadores);

    // ---------- Pestaña Liquidación ----------
    private final JSpinner spFechaLiquidacion =
            crearSelectorFecha(LocalDate.now().with(TemporalAdjusters.lastDayOfMonth()));
    private final JLabel lblMesLiquidado = new JLabel();
    private final JComboBox<Trabajador> cbTrabajadorLiquidar = new JComboBox<>();
    private final JCheckBox chkAlerta = new JCheckBox("Alerta de pagos mayores a $8.000.000 (AlertaObserver)", true);
    private final JLabel lblObservadores = new JLabel();
    private final JLabel lblContabilidad = new JLabel();
    private final TablaPagos modeloPagos = new TablaPagos();
    private final JTable tablaPagos = new JTable(modeloPagos);
    private final JTextArea txtNotificaciones = new JTextArea(5, 40);

    // ---------- Pestaña Consultas ----------
    private final JComboBox<String> cbMesConsulta = new JComboBox<>(nombresMeses());
    private final JSpinner spAnioConsulta = new JSpinner(new SpinnerNumberModel(LocalDate.now().getYear(), 2000, 2100, 1));
    private final DefaultTableModel modeloConsulta = new DefaultTableModel() {
        @Override
        public boolean isCellEditable(int fila, int columna) {
            return false;
        }
    };
    private final JLabel lblResultadoConsulta = new JLabel(" ");

    private final JLabel lblEstado = new JLabel(" ");

    public VentanaPrincipal(NominaServicio servicio, Liquidador liquidador) {
        super("NóminaLibre - Liquidación de nómina (Variante 3)");
        this.servicio = servicio;
        this.liquidador = liquidador;

        // Patrón Observer: la ventana solo decide DÓNDE se muestran los mensajes de cada observador.
        this.contabilidad = new ContabilidadObserver(mensaje -> JOptionPane.showMessageDialog(this, mensaje,
                "ContabilidadObserver - fin de la sesión", JOptionPane.INFORMATION_MESSAGE));
        this.alerta = new AlertaObserver(mensaje -> {
            notificar(mensaje);
            JOptionPane.showMessageDialog(this, mensaje, "AlertaObserver", JOptionPane.WARNING_MESSAGE);
        });
        liquidador.agregarObservador(contabilidad);
        liquidador.agregarObservador(alerta);

        camposPorTipo.put(TipoTrabajador.PLANTA, List.of(txtSalarioBase));
        camposPorTipo.put(TipoTrabajador.CONTRATISTA, List.of(txtValorContrato));
        camposPorTipo.put(TipoTrabajador.POR_HORAS, List.of(txtValorHora, txtHorasMes));

        JTabbedPane pestanas = new JTabbedPane();
        pestanas.addTab("Trabajadores", crearPestanaTrabajadores());
        pestanas.addTab("Liquidación y pagos", crearPestanaLiquidacion());
        pestanas.addTab("Consultas", crearPestanaConsultas());

        lblEstado.setBorder(BorderFactory.createEmptyBorder(4, 8, 4, 8));
        add(pestanas, BorderLayout.CENTER);
        add(lblEstado, BorderLayout.SOUTH);

        configurarEventos();
        modoNuevo();
        actualizarMesLiquidado();
        actualizarEtiquetasObservador();

        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                contabilidad.mostrarTotal();   // ContabilidadObserver muestra el total al terminar
                dispose();
                System.exit(0);
            }
        });
        setMinimumSize(new Dimension(1100, 650));
        setSize(1250, 720);
        setLocationRelativeTo(null);
    }

    /** Carga los datos guardados en la base de datos (al abrir la aplicación). */
    public void cargarDatos() {
        ejecutar("No se pudieron cargar los datos", () -> {
            recargarTrabajadores();
            recargarPagos();
            informar("Datos cargados: " + modeloTrabajadores.getRowCount() + " trabajador(es) y "
                    + modeloPagos.getRowCount() + " pago(s) guardados.");
        });
    }

    // =====================================================================
    //  Construcción de las pestañas
    // =====================================================================

    private JPanel crearPestanaTrabajadores() {
        JPanel formulario = new JPanel(new GridBagLayout());
        formulario.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createTitledBorder("Datos del trabajador"),
                BorderFactory.createEmptyBorder(4, 6, 6, 6)));
        int fila = 0;
        fila = agregarCampo(formulario, fila, "Tipo de trabajador:", cbTipo);
        fila = agregarCampo(formulario, fila, "Documento (6 a 10 dígitos):", txtDocumento);
        fila = agregarCampo(formulario, fila, "Nombre:", txtNombre);
        fila = agregarCampo(formulario, fila, "Fecha de ingreso (AAAA-MM-DD):", spFechaIngreso);
        fila = agregarSeparador(formulario, fila, "Datos que dependen del tipo");
        fila = agregarCampo(formulario, fila, "Salario base (planta):", txtSalarioBase);
        fila = agregarCampo(formulario, fila, "Valor mensual del contrato (contratista):", txtValorContrato);
        fila = agregarCampo(formulario, fila, "Valor de la hora (por horas):", txtValorHora);
        fila = agregarCampo(formulario, fila, "Horas trabajadas en el mes, 0 a 300 (por horas):", txtHorasMes);

        JPanel botones = new JPanel(new FlowLayout(FlowLayout.CENTER, 6, 0));
        botones.add(btnNuevo);
        botones.add(btnGuardar);
        botones.add(btnGuardarCambios);
        botones.add(btnEliminar);
        GridBagConstraints c = restricciones(0, fila++);
        c.gridwidth = 2;
        c.insets = new Insets(12, 0, 4, 0);
        formulario.add(botones, c);

        JLabel ayuda = new JLabel("<html><i>Valores en pesos sin decimales (2700000 o 2.700.000).<br>"
                + "Seleccione una fila de la tabla para editar o eliminar.<br>"
                + "En edición el documento y el tipo no se cambian.</i></html>");
        c = restricciones(0, fila++);
        c.gridwidth = 2;
        formulario.add(ayuda, c);
        c = restricciones(0, fila);
        c.weighty = 1;
        formulario.add(Box.createVerticalGlue(), c);

        configurarTabla(tablaTrabajadores);
        tablaTrabajadores.getColumnModel().getColumn(1).setPreferredWidth(150);
        tablaTrabajadores.getColumnModel().getColumn(4).setPreferredWidth(300);
        JScrollPane scroll = new JScrollPane(tablaTrabajadores);
        scroll.setBorder(BorderFactory.createTitledBorder("Trabajadores registrados"));

        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        panel.add(formulario, BorderLayout.WEST);
        panel.add(scroll, BorderLayout.CENTER);
        return panel;
    }

    private JPanel crearPestanaLiquidacion() {
        JButton btnLiquidar = new JButton("Liquidar trabajador");
        JButton btnLiquidarTodos = new JButton("Liquidar todos los pendientes");
        btnLiquidar.addActionListener(e -> liquidarTrabajador());
        btnLiquidarTodos.addActionListener(e -> liquidarPendientes());
        // El combo muestra Trabajador.toString(): "documento - nombre (tipo)"
        cbTrabajadorLiquidar.setPreferredSize(new Dimension(360, cbTrabajadorLiquidar.getPreferredSize().height));
        lblMesLiquidado.setFont(lblMesLiquidado.getFont().deriveFont(Font.BOLD));

        JPanel controles = new JPanel(new GridBagLayout());
        controles.setBorder(BorderFactory.createTitledBorder("Liquidar mes"));
        controles.add(new JLabel("Fecha de liquidación:"), restricciones(0, 0));
        controles.add(spFechaLiquidacion, restricciones(1, 0));
        controles.add(lblMesLiquidado, restricciones(2, 0));
        controles.add(new JLabel("Trabajador:"), restricciones(0, 1));
        controles.add(cbTrabajadorLiquidar, restricciones(1, 1));
        controles.add(btnLiquidar, restricciones(2, 1));
        controles.add(btnLiquidarTodos, restricciones(3, 1));
        GridBagConstraints c = restricciones(0, 2);
        c.gridwidth = 4;
        controles.add(new JLabel("<html><i>Los trabajadores por horas se liquidan con las horas del mes "
                + "registradas en su ficha (pestaña Trabajadores).</i></html>"), c);

        JPanel observadores = new JPanel(new GridBagLayout());
        observadores.setBorder(BorderFactory.createTitledBorder("Observadores del liquidador (patrón Observer)"));
        observadores.add(chkAlerta, restricciones(0, 0));
        observadores.add(lblObservadores, restricciones(0, 1));
        observadores.add(lblContabilidad, restricciones(0, 2));

        JPanel norte = new JPanel(new BorderLayout(8, 0));
        norte.add(controles, BorderLayout.CENTER);
        norte.add(observadores, BorderLayout.EAST);

        configurarTabla(tablaPagos);
        tablaPagos.getColumnModel().getColumn(0).setPreferredWidth(40);
        tablaPagos.getColumnModel().getColumn(6).setPreferredWidth(50);
        JScrollPane scrollPagos = new JScrollPane(tablaPagos);
        scrollPagos.setBorder(BorderFactory.createTitledBorder("Pagos liquidados (guardados en la base de datos)"));

        JButton btnEliminarPago = new JButton("Eliminar pago seleccionado");
        btnEliminarPago.addActionListener(e -> eliminarPago());
        txtNotificaciones.setEditable(false);
        txtNotificaciones.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        JScrollPane scrollNotificaciones = new JScrollPane(txtNotificaciones);
        scrollNotificaciones.setBorder(BorderFactory.createTitledBorder("Notificaciones de la sesión"));
        JPanel sur = new JPanel(new BorderLayout(8, 4));
        JPanel panelBoton = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        panelBoton.add(btnEliminarPago);
        sur.add(panelBoton, BorderLayout.NORTH);
        sur.add(scrollNotificaciones, BorderLayout.CENTER);

        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        panel.add(norte, BorderLayout.NORTH);
        panel.add(scrollPagos, BorderLayout.CENTER);
        panel.add(sur, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel crearPestanaConsultas() {
        cbMesConsulta.setSelectedIndex(LocalDate.now().getMonthValue() - 1);
        spAnioConsulta.setEditor(new JSpinner.NumberEditor(spAnioConsulta, "#"));
        JButton btnTotalPorTipo = new JButton("a) Total de la nómina del mes por tipo");
        JButton btnSinPago = new JButton("b) Trabajadores sin pago liquidado en el mes");
        btnTotalPorTipo.addActionListener(e -> consultarTotalPorTipo());
        btnSinPago.addActionListener(e -> consultarSinPago());

        JPanel filtros = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        filtros.setBorder(BorderFactory.createTitledBorder("Mes a consultar"));
        filtros.add(new JLabel("Mes:"));
        filtros.add(cbMesConsulta);
        filtros.add(new JLabel("Año:"));
        filtros.add(spAnioConsulta);
        filtros.add(btnTotalPorTipo);
        filtros.add(btnSinPago);

        JTable tablaConsulta = new JTable(modeloConsulta);
        configurarTabla(tablaConsulta);
        lblResultadoConsulta.setFont(lblResultadoConsulta.getFont().deriveFont(Font.BOLD, 14f));

        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        panel.add(filtros, BorderLayout.NORTH);
        panel.add(new JScrollPane(tablaConsulta), BorderLayout.CENTER);
        panel.add(lblResultadoConsulta, BorderLayout.SOUTH);
        return panel;
    }

    private void configurarEventos() {
        cbTipo.addActionListener(e -> habilitarCamposDelTipo());
        btnNuevo.addActionListener(e -> modoNuevo());
        btnGuardar.addActionListener(e -> guardarNuevo());
        btnGuardarCambios.addActionListener(e -> guardarCambios());
        btnEliminar.addActionListener(e -> eliminarTrabajador());
        tablaTrabajadores.getSelectionModel().addListSelectionListener(e -> {
            int fila = tablaTrabajadores.getSelectedRow();
            if (!e.getValueIsAdjusting() && fila >= 0) {
                cargarEnFormulario(modeloTrabajadores.getTrabajador(tablaTrabajadores.convertRowIndexToModel(fila)));
            }
        });
        spFechaLiquidacion.addChangeListener(e -> actualizarMesLiquidado());
        chkAlerta.addActionListener(e -> cambiarAlerta());
    }

    // =====================================================================
    //  Acciones: trabajadores (R6 guardar, R7 editar, R8 eliminar)
    // =====================================================================

    private void guardarNuevo() {
        ejecutar("No se pudo registrar el trabajador", () -> {
            Trabajador t = servicio.registrar(leerFormulario());
            recargarTrabajadores();
            modoNuevo();
            informar("Trabajador registrado: " + t.getNombre() + " (" + t.getTipo() + "), pago del mes "
                    + Formato.moneda(t.calcularPago()) + ".");
        });
    }

    private void guardarCambios() {
        ejecutar("No se pudo actualizar el trabajador", () -> {
            Trabajador t = servicio.actualizar(leerFormulario());
            recargarTrabajadores();
            recargarPagos();
            seleccionarTrabajador(t.getDocumento());
            informar("Cambios guardados: " + t.getNombre() + ", pago del mes " + Formato.moneda(t.calcularPago()) + ".");
        });
    }

    private void eliminarTrabajador() {
        ejecutar("No se pudo eliminar el trabajador", () -> {
            String documento = txtDocumento.getText().trim();
            int respuesta = JOptionPane.showConfirmDialog(this,
                    "¿Eliminar al trabajador " + txtNombre.getText().trim() + " (" + documento + ")?\n"
                    + "También se eliminarán sus pagos liquidados.",
                    "Confirmar eliminación", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
            if (respuesta == JOptionPane.YES_OPTION) {
                servicio.eliminar(documento);
                recargarTrabajadores();
                recargarPagos();
                modoNuevo();
                informar("Trabajador " + documento + " eliminado.");
            }
        });
    }

    // =====================================================================
    //  Acciones: liquidación (patrón Observer en el flujo)
    // =====================================================================

    private void liquidarTrabajador() {
        ejecutar("No se pudo liquidar el pago", () -> {
            Trabajador trabajador = (Trabajador) cbTrabajadorLiquidar.getSelectedItem();
            if (trabajador == null) {
                throw new EntradaInvalidaException("Seleccione el trabajador que va a liquidar.");
            }
            Pago pago = liquidador.liquidar(trabajador, leerFecha(spFechaLiquidacion, "la fecha de liquidación"));
            despuesDeLiquidar(List.of(pago));
            informar("Pago liquidado: " + pago);
        });
    }

    private void liquidarPendientes() {
        ejecutar("No se pudo liquidar el mes", () -> {
            LocalDate fecha = leerFecha(spFechaLiquidacion, "la fecha de liquidación");
            List<Trabajador> pendientes = servicio.trabajadoresSinPago(YearMonth.from(fecha));
            if (pendientes.isEmpty()) {
                informar("No hay trabajadores pendientes por liquidar en " + Formato.mes(YearMonth.from(fecha)) + ".");
                return;
            }
            ResumenLiquidacion resumen = liquidador.liquidarTodos(pendientes, fecha);
            despuesDeLiquidar(resumen.pagos());
            informar("Se liquidaron " + resumen.pagos().size() + " pago(s) de " + Formato.mes(YearMonth.from(fecha)) + ".");
            if (!resumen.errores().isEmpty()) {
                mostrarError("Algunos trabajadores no se liquidaron", String.join("\n", resumen.errores()));
            }
        });
    }

    private void despuesDeLiquidar(List<Pago> pagos) throws NominaException {
        String notificados = String.join(", ", liquidador.getNombresObservadores());
        for (Pago pago : pagos) {
            notificar("Liquidado " + pago + "  -> notificado a: " + (notificados.isEmpty() ? "(ninguno)" : notificados));
        }
        recargarPagos();
        actualizarEtiquetasObservador();
    }

    private void eliminarPago() {
        ejecutar("No se pudo eliminar el pago", () -> {
            int fila = tablaPagos.getSelectedRow();
            if (fila < 0) {
                throw new EntradaInvalidaException("Seleccione en la tabla el pago que desea eliminar.");
            }
            Pago pago = modeloPagos.getPago(tablaPagos.convertRowIndexToModel(fila));
            int respuesta = JOptionPane.showConfirmDialog(this, "¿Eliminar el pago " + pago.getId() + "?\n" + pago,
                    "Confirmar eliminación", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
            if (respuesta == JOptionPane.YES_OPTION) {
                servicio.eliminarPago(pago.getId());
                recargarPagos();
                informar("Pago " + pago.getId() + " eliminado.");
            }
        });
    }

    /** Quita o vuelve a agregar el AlertaObserver en tiempo de ejecución. */
    private void cambiarAlerta() {
        if (chkAlerta.isSelected()) {
            liquidador.agregarObservador(alerta);
            notificar("Se agregó AlertaObserver al liquidador.");
        } else {
            liquidador.quitarObservador(alerta);
            notificar("Se quitó AlertaObserver del liquidador: no se generarán alertas.");
        }
        actualizarEtiquetasObservador();
    }

    // =====================================================================
    //  Consultas de negocio (R9)
    // =====================================================================

    private void consultarTotalPorTipo() {
        ejecutar("No se pudo hacer la consulta", () -> {
            YearMonth periodo = periodoConsulta();
            List<TotalPorTipo> filas = servicio.totalNominaPorTipo(periodo);
            modeloConsulta.setDataVector(new Object[0][], new Object[]{"Tipo de trabajador", "Pagos liquidados",
                "Total pagos", "Total bonos", "Total nómina"});
            int cantidad = 0;
            double pagos = 0;
            double bonos = 0;
            double total = 0;
            for (TotalPorTipo f : filas) {
                modeloConsulta.addRow(new Object[]{f.tipo(), f.cantidadPagos(), Formato.moneda(f.totalPagos()),
                    Formato.moneda(f.totalBonos()), Formato.moneda(f.total())});
                cantidad += f.cantidadPagos();
                pagos += f.totalPagos();
                bonos += f.totalBonos();
                total += f.total();
            }
            modeloConsulta.addRow(new Object[]{"TOTAL", cantidad, Formato.moneda(pagos), Formato.moneda(bonos),
                Formato.moneda(total)});
            lblResultadoConsulta.setText("Total de la nómina de " + Formato.mes(periodo) + ": "
                    + Formato.moneda(total) + " (" + cantidad + " pago(s))");
        });
    }

    private void consultarSinPago() {
        ejecutar("No se pudo hacer la consulta", () -> {
            YearMonth periodo = periodoConsulta();
            List<Trabajador> lista = servicio.trabajadoresSinPago(periodo);
            modeloConsulta.setDataVector(new Object[0][], new Object[]{"Documento", "Nombre", "Tipo",
                "Fecha de ingreso", "Datos del tipo", "Pago del mes"});
            for (Trabajador t : lista) {
                modeloConsulta.addRow(new Object[]{t.getDocumento(), t.getNombre(), t.getTipo(),
                    Formato.fecha(t.getFechaIngreso()), t.getDetalle(), Formato.moneda(t.calcularPago())});
            }
            lblResultadoConsulta.setText(lista.size() + " trabajador(es) sin pago liquidado en " + Formato.mes(periodo));
        });
    }

    // =====================================================================
    //  Formulario
    // =====================================================================

    /** Lee el formulario. Solo se leen los campos habilitados para el tipo elegido. */
    private DatosTrabajador leerFormulario() throws EntradaInvalidaException {
        return new DatosTrabajador(
                (TipoTrabajador) cbTipo.getSelectedItem(),
                txtDocumento.getText(),
                txtNombre.getText(),
                leerFecha(spFechaIngreso, "la fecha de ingreso"),
                txtSalarioBase.isEnabled() ? leerPesos(txtSalarioBase, "el salario base") : null,
                txtValorContrato.isEnabled() ? leerPesos(txtValorContrato, "el valor mensual del contrato") : null,
                txtValorHora.isEnabled() ? leerPesos(txtValorHora, "el valor de la hora") : null,
                txtHorasMes.isEnabled() ? leerEntero(txtHorasMes, "las horas trabajadas en el mes") : null);
    }

    /** R7: carga el trabajador seleccionado en el formulario para editarlo. */
    private void cargarEnFormulario(Trabajador trabajador) {
        DatosTrabajador d = trabajador.toDatos();
        cbTipo.setSelectedItem(d.tipo());   // primero el tipo: habilita sus campos
        txtDocumento.setText(d.documento());
        txtNombre.setText(d.nombre());
        spFechaIngreso.setValue(aDate(d.fechaIngreso()));
        txtSalarioBase.setText(textoPesos(d.salarioBase()));
        txtValorContrato.setText(textoPesos(d.valorContrato()));
        txtValorHora.setText(textoPesos(d.valorHora()));
        txtHorasMes.setText(d.horasMes() == null ? "" : String.valueOf(d.horasMes()));
        txtDocumento.setEnabled(false);
        cbTipo.setEnabled(false);
        btnGuardar.setEnabled(false);
        btnGuardarCambios.setEnabled(true);
        btnEliminar.setEnabled(true);
        informar("Editando a " + d.nombre() + ". Modifique los datos y presione \"Guardar cambios\".");
    }

    private void modoNuevo() {
        tablaTrabajadores.clearSelection();
        txtDocumento.setText("");
        txtNombre.setText("");
        spFechaIngreso.setValue(aDate(LocalDate.now()));
        txtDocumento.setEnabled(true);
        cbTipo.setEnabled(true);
        btnGuardar.setEnabled(true);
        btnGuardarCambios.setEnabled(false);
        btnEliminar.setEnabled(false);
        camposPorTipo.values().forEach(campos -> campos.forEach(campo -> campo.setText("")));
        habilitarCamposDelTipo();
    }

    /** R6: habilita solo los campos que aplican al tipo elegido. */
    private void habilitarCamposDelTipo() {
        TipoTrabajador elegido = (TipoTrabajador) cbTipo.getSelectedItem();
        camposPorTipo.forEach((tipo, campos) -> campos.forEach(campo -> {
            campo.setEnabled(tipo == elegido);
            if (tipo != elegido) {
                campo.setText("");
            }
        }));
    }

    // =====================================================================
    //  Recarga de tablas y etiquetas
    // =====================================================================

    private void recargarTrabajadores() throws NominaException {
        List<Trabajador> trabajadores = servicio.listarTrabajadores();
        modeloTrabajadores.setTrabajadores(trabajadores);
        Trabajador anterior = (Trabajador) cbTrabajadorLiquidar.getSelectedItem();
        cbTrabajadorLiquidar.removeAllItems();
        for (Trabajador t : trabajadores) {
            cbTrabajadorLiquidar.addItem(t);
            if (anterior != null && t.getDocumento().equals(anterior.getDocumento())) {
                cbTrabajadorLiquidar.setSelectedItem(t);
            }
        }
    }

    private void recargarPagos() throws NominaException {
        modeloPagos.setPagos(servicio.listarPagos());
    }

    private void seleccionarTrabajador(String documento) {
        for (int i = 0; i < modeloTrabajadores.getRowCount(); i++) {
            if (modeloTrabajadores.getTrabajador(i).getDocumento().equals(documento)) {
                int fila = tablaTrabajadores.convertRowIndexToView(i);
                tablaTrabajadores.setRowSelectionInterval(fila, fila);
                return;
            }
        }
    }

    private void actualizarMesLiquidado() {
        Date valor = (Date) spFechaLiquidacion.getValue();
        lblMesLiquidado.setText("Mes que se liquida: " + Formato.mes(YearMonth.from(aLocalDate(valor))));
    }

    private void actualizarEtiquetasObservador() {
        List<String> nombres = liquidador.getNombresObservadores();
        lblObservadores.setText("Observadores activos: " + (nombres.isEmpty() ? "ninguno" : String.join(", ", nombres)));
        lblContabilidad.setText("Contabilidad: " + contabilidad.getResumen());
    }

    private YearMonth periodoConsulta() {
        return YearMonth.of((Integer) spAnioConsulta.getValue(), cbMesConsulta.getSelectedIndex() + 1);
    }

    // =====================================================================
    //  Mensajes y manejo de excepciones
    // =====================================================================

    @FunctionalInterface
    private interface Accion {
        void ejecutar() throws NominaException;
    }

    /** Ejecuta una acción; cualquier excepción se muestra como mensaje y la ventana sigue abierta. */
    private void ejecutar(String titulo, Accion accion) {
        try {
            accion.ejecutar();
        } catch (NominaException e) {
            mostrarError(titulo, e.getMessage());
        } catch (RuntimeException e) {
            mostrarError(titulo, "Error inesperado: " + e);
        }
    }

    private void mostrarError(String titulo, String mensaje) {
        lblEstado.setForeground(new Color(170, 20, 20));
        lblEstado.setText(titulo + ": " + mensaje.replace('\n', ' '));
        JOptionPane.showMessageDialog(this, mensaje, titulo, JOptionPane.ERROR_MESSAGE);
    }

    private void informar(String mensaje) {
        lblEstado.setForeground(new Color(20, 90, 40));
        lblEstado.setText(mensaje);
    }

    private void notificar(String mensaje) {
        txtNotificaciones.append(LocalTime.now().withNano(0) + "  " + mensaje + "\n");
        txtNotificaciones.setCaretPosition(txtNotificaciones.getDocument().getLength());
    }

    // =====================================================================
    //  Utilidades de captura (convertir texto de la ventana a datos)
    // =====================================================================

    private static double leerPesos(JTextField campo, String nombre) throws EntradaInvalidaException {
        String texto = campo.getText().trim().replace("$", "").replace(" ", "");
        if (texto.isEmpty()) {
            throw new EntradaInvalidaException("Ingrese " + nombre + ".");
        }
        if (!texto.matches("-?\\d{1,3}([.,]\\d{3})+|-?\\d+")) {
            throw new EntradaInvalidaException("Escriba " + nombre + " en pesos, sin decimales "
                    + "(por ejemplo 2700000 o 2.700.000). Valor escrito: \"" + campo.getText().trim() + "\".");
        }
        try {
            return Long.parseLong(texto.replace(".", "").replace(",", ""));
        } catch (NumberFormatException e) {
            throw new EntradaInvalidaException("El valor de " + nombre + " es demasiado grande.");
        }
    }

    private static int leerEntero(JTextField campo, String nombre) throws EntradaInvalidaException {
        String texto = campo.getText().trim();
        if (texto.isEmpty()) {
            throw new EntradaInvalidaException("Ingrese " + nombre + ".");
        }
        try {
            return Integer.parseInt(texto);
        } catch (NumberFormatException e) {
            throw new EntradaInvalidaException("Escriba " + nombre + " como un número entero (por ejemplo 182). "
                    + "Valor escrito: \"" + texto + "\".");
        }
    }

    private static LocalDate leerFecha(JSpinner selector, String nombre) throws EntradaInvalidaException {
        try {
            selector.commitEdit();
        } catch (ParseException e) {
            throw new EntradaInvalidaException("Escriba " + nombre + " con el formato AAAA-MM-DD (por ejemplo 2026-11-30).");
        }
        return aLocalDate((Date) selector.getValue());
    }

    private static String textoPesos(Double valor) {
        return valor == null ? "" : String.valueOf(Math.round(valor));
    }

    private static JSpinner crearSelectorFecha(LocalDate inicial) {
        JSpinner selector = new JSpinner(new SpinnerDateModel(aDate(inicial), null, null, Calendar.DAY_OF_MONTH));
        JSpinner.DateEditor editor = new JSpinner.DateEditor(selector, "yyyy-MM-dd");
        editor.getFormat().setLenient(false);
        editor.getTextField().setColumns(10);
        selector.setEditor(editor);
        return selector;
    }

    private static Date aDate(LocalDate fecha) {
        return Date.from(fecha.atStartOfDay(ZoneId.systemDefault()).toInstant());
    }

    private static LocalDate aLocalDate(Date fecha) {
        return fecha.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
    }

    private static String[] nombresMeses() {
        String[] nombres = new String[12];
        for (Month mes : Month.values()) {
            String nombre = mes.getDisplayName(TextStyle.FULL_STANDALONE, Formato.COLOMBIA);
            nombres[mes.ordinal()] = Character.toUpperCase(nombre.charAt(0)) + nombre.substring(1);
        }
        return nombres;
    }

    // =====================================================================
    //  Ayudas de diseño
    // =====================================================================

    private static void configurarTabla(JTable tabla) {
        tabla.setAutoCreateRowSorter(true);
        tabla.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabla.setRowHeight(24);
        tabla.setFillsViewportHeight(true);
        tabla.getTableHeader().setReorderingAllowed(false);
        DefaultTableCellRenderer renderizador = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object valor, boolean sel, boolean foco,
                    int fila, int columna) {
                super.getTableCellRendererComponent(t, valor, sel, foco, fila, columna);
                String texto = valor == null ? "" : valor.toString();
                boolean dinero = texto.startsWith("$") || texto.startsWith("-$");
                setHorizontalAlignment(dinero ? SwingConstants.RIGHT : SwingConstants.LEFT);
                return this;
            }
        };
        tabla.setDefaultRenderer(Object.class, renderizador);
        tabla.setDefaultRenderer(Integer.class, renderizador);
    }

    private static GridBagConstraints restricciones(int columna, int fila) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = columna;
        c.gridy = fila;
        c.anchor = GridBagConstraints.WEST;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(3, 4, 3, 4);
        return c;
    }

    private static int agregarCampo(JPanel panel, int fila, String etiqueta, JComponent campo) {
        panel.add(new JLabel(etiqueta), restricciones(0, fila));
        GridBagConstraints c = restricciones(1, fila);
        c.weightx = 1;
        panel.add(campo, c);
        return fila + 1;
    }

    private static int agregarSeparador(JPanel panel, int fila, String titulo) {
        GridBagConstraints c = restricciones(0, fila);
        c.gridwidth = 2;
        c.insets = new Insets(10, 4, 2, 4);
        JLabel etiqueta = new JLabel(titulo);
        etiqueta.setFont(etiqueta.getFont().deriveFont(Font.BOLD));
        JPanel separador = new JPanel(new BorderLayout(6, 0));
        separador.add(etiqueta, BorderLayout.WEST);
        separador.add(new JSeparator(), BorderLayout.CENTER);
        panel.add(separador, c);
        return fila + 1;
    }
}
