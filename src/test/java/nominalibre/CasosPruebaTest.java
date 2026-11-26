package nominalibre;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import nominalibre.excepciones.DocumentoInvalidoException;
import nominalibre.excepciones.HorasInvalidasException;
import nominalibre.excepciones.LiquidacionDuplicadaException;
import nominalibre.excepciones.SalarioInvalidoException;
import nominalibre.modelo.Contratista;
import nominalibre.modelo.DatosTrabajador;
import nominalibre.modelo.Pago;
import nominalibre.modelo.Planta;
import nominalibre.modelo.PorHoras;
import nominalibre.modelo.TipoTrabajador;
import nominalibre.modelo.TotalPorTipo;
import nominalibre.modelo.Trabajador;
import nominalibre.patron.AlertaObserver;
import nominalibre.patron.ContabilidadObserver;
import nominalibre.patron.Liquidador;
import nominalibre.persistencia.ConexionBD;
import nominalibre.persistencia.PagoDAOJdbc;
import nominalibre.persistencia.TrabajadorDAOJdbc;
import nominalibre.servicio.NominaServicio;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Casos de prueba del enunciado (variante 3), liquidando noviembre de 2026 con fecha 2026-11-30. */
class CasosPruebaTest {

    private static final LocalDate NOVIEMBRE = LocalDate.of(2026, 11, 30);
    private static final LocalDate DICIEMBRE = LocalDate.of(2026, 12, 31);

    @TempDir
    Path carpeta;

    private ConexionBD conexion;
    private NominaServicio servicio;
    private Liquidador liquidador;
    private final List<String> alertas = new ArrayList<>();
    private ContabilidadObserver contabilidad;
    private AlertaObserver alerta;

    @BeforeEach
    void prepararBaseDeDatos() throws Exception {
        conexion = new ConexionBD(carpeta.resolve("prueba.db").toString());
        conexion.crearTablas();
        servicio = new NominaServicio(new TrabajadorDAOJdbc(conexion), new PagoDAOJdbc(conexion));
        liquidador = new Liquidador(new PagoDAOJdbc(conexion));
        contabilidad = new ContabilidadObserver(m -> { });
        alerta = new AlertaObserver(alertas::add);
        liquidador.agregarObservador(contabilidad);
        liquidador.agregarObservador(alerta);
    }

    private static DatosTrabajador planta(String doc, LocalDate ingreso, double salario) {
        return new DatosTrabajador(TipoTrabajador.PLANTA, doc, "Planta " + doc, ingreso, salario, null, null, null);
    }

    private static DatosTrabajador contratista(String doc, LocalDate ingreso, double contrato) {
        return new DatosTrabajador(TipoTrabajador.CONTRATISTA, doc, "Contratista " + doc, ingreso, null, contrato, null, null);
    }

    private static DatosTrabajador porHoras(String doc, LocalDate ingreso, double valorHora, int horas) {
        return new DatosTrabajador(TipoTrabajador.POR_HORAS, doc, "Por horas " + doc, ingreso, null, null, valorHora, horas);
    }

    private void registrarCasos1a4() throws Exception {
        servicio.registrar(planta("1012345678", LocalDate.of(2019, 3, 15), 2_700_000));
        servicio.registrar(planta("52123456", LocalDate.of(2024, 12, 1), 2_900_000));
        servicio.registrar(contratista("80765432", LocalDate.of(2025, 1, 10), 9_500_000));
        servicio.registrar(porHoras("1033221100", LocalDate.of(2014, 6, 30), 22_000, 182));
    }

    private Trabajador buscar(String documento) throws Exception {
        return servicio.listarTrabajadores().stream()
                .filter(t -> t.getDocumento().equals(documento)).findFirst().orElseThrow();
    }

    @Test
    void caso1_planta7AniosConAuxilio() throws Exception {
        Trabajador t = planta("1012345678", LocalDate.of(2019, 3, 15), 2_700_000).crearTrabajador();
        assertEquals(2_900_000, t.calcularPago());          // 2.700.000 + 200.000 de auxilio
        assertEquals(203_000, t.calcularBono(NOVIEMBRE));    // 7 años -> 7 %
        assertEquals(3_103_000, t.calcularTotal(NOVIEMBRE));
    }

    @Test
    void caso2_planta1AnioSinAuxilio() throws Exception {
        Trabajador t = planta("52123456", LocalDate.of(2024, 12, 1), 2_900_000).crearTrabajador();
        assertEquals(2_900_000, t.calcularPago());          // supera 2.800.000: sin auxilio
        assertEquals(29_000, t.calcularBono(NOVIEMBRE));     // 1 año completo (cumple 2 el 1 de diciembre)
        assertEquals(2_929_000, t.calcularTotal(NOVIEMBRE));
    }

    @Test
    void caso3_contratistaSinBono() throws Exception {
        Trabajador t = contratista("80765432", LocalDate.of(2025, 1, 10), 9_500_000).crearTrabajador();
        assertEquals(8_455_000, t.calcularPago());          // 9.500.000 - 11 %
        assertEquals(0, t.calcularBono(NOVIEMBRE));
        assertEquals(8_455_000, t.calcularTotal(NOVIEMBRE));
    }

    @Test
    void caso4_porHorasConExtrasYBonoMaximo() throws Exception {
        Trabajador t = porHoras("1033221100", LocalDate.of(2014, 6, 30), 22_000, 182).crearTrabajador();
        assertEquals(4_125_000, t.calcularPago());          // 160×22.000 + 22×22.000×1,25
        assertEquals(412_500, t.calcularBono(NOVIEMBRE));    // 12 años -> tope 10 %
        assertEquals(4_537_500, t.calcularTotal(NOVIEMBRE));
    }

    @Test
    void caso5_contratoMenorAlSalarioDeReferencia() {
        assertThrows(SalarioInvalidoException.class,
                () -> servicio.registrar(contratista("11223344", LocalDate.of(2025, 1, 1), 1_200_000)));
    }

    @Test
    void caso6_documentoRepetido() throws Exception {
        registrarCasos1a4();
        assertThrows(DocumentoInvalidoException.class,
                () -> servicio.registrar(contratista("80765432", LocalDate.of(2025, 1, 1), 2_000_000)));
        assertThrows(DocumentoInvalidoException.class,
                () -> servicio.registrar(planta("12A45", LocalDate.of(2025, 1, 1), 2_000_000)));
    }

    @Test
    void caso7_horasFueraDeRango() throws Exception {
        registrarCasos1a4();
        assertThrows(HorasInvalidasException.class,
                () -> servicio.actualizar(porHoras("1033221100", LocalDate.of(2014, 6, 30), 22_000, 320)));
        PorHoras t = (PorHoras) buscar("1033221100");
        assertThrows(HorasInvalidasException.class, () -> t.setHorasMes(320));
        assertEquals(182, t.getHorasMes());   // la validación ocurre antes de modificar el objeto
    }

    @Test
    void caso8_observerAlertaYContabilidad() throws Exception {
        registrarCasos1a4();
        liquidador.liquidarTodos(servicio.trabajadoresSinPago(YearMonth.from(NOVIEMBRE)), NOVIEMBRE);
        assertEquals(1, alertas.size());                     // solo el contratista supera 8.000.000
        assertTrue(alertas.get(0).contains("80765432"));
        assertEquals(19_024_500, contabilidad.getTotalSesion());

        liquidador.quitarObservador(alerta);                 // se quita la alerta desde la ventana
        liquidador.liquidar(buscar("80765432"), DICIEMBRE);
        assertEquals(1, alertas.size());                     // no se generó una nueva alerta
        assertEquals(27_479_500, contabilidad.getTotalSesion());
        assertEquals(5, contabilidad.getPagosSesion());
        assertThrows(LiquidacionDuplicadaException.class, () -> liquidador.liquidar(buscar("80765432"), DICIEMBRE));

        liquidador.agregarObservador(alerta);                // se vuelve a agregar
        servicio.eliminarPago(servicio.listarPagos().get(servicio.listarPagos().size() - 1).getId());
        liquidador.liquidar(buscar("80765432"), DICIEMBRE);
        assertEquals(2, alertas.size());
    }

    @Test
    void caso9_reconstruccionDesdeLaBaseDeDatos() throws Exception {
        registrarCasos1a4();
        liquidador.liquidarTodos(servicio.trabajadoresSinPago(YearMonth.from(NOVIEMBRE)), NOVIEMBRE);

        // "Cerrar y volver a abrir": objetos nuevos sobre el mismo archivo.
        NominaServicio reabierto = new NominaServicio(new TrabajadorDAOJdbc(conexion), new PagoDAOJdbc(conexion));
        List<Trabajador> trabajadores = reabierto.listarTrabajadores();
        assertEquals(4, trabajadores.size());
        for (Trabajador t : trabajadores) {
            Class<?> esperado = t.getTipo() == TipoTrabajador.PLANTA ? Planta.class
                    : t.getTipo() == TipoTrabajador.CONTRATISTA ? Contratista.class : PorHoras.class;
            assertSame(esperado, t.getClass());              // tipo correcto, no uno genérico
        }
        List<Pago> pagos = reabierto.listarPagos();
        assertEquals(4, pagos.size());
        for (Pago p : pagos) {                               // el cálculo da lo mismo que antes de guardar
            assertEquals(p.getValorPago(), p.getTrabajador().calcularPago());
            assertEquals(p.getBono(), p.getTrabajador().calcularBono(p.getFechaLiquidacion()));
            assertEquals(p.getTotal(), p.getTrabajador().calcularTotal(p.getFechaLiquidacion()));
        }
    }

    @Test
    void consultasDeNegocio() throws Exception {
        registrarCasos1a4();
        liquidador.liquidarTodos(servicio.trabajadoresSinPago(YearMonth.from(NOVIEMBRE)), NOVIEMBRE);
        liquidador.liquidar(buscar("80765432"), DICIEMBRE);

        List<TotalPorTipo> totales = servicio.totalNominaPorTipo(YearMonth.of(2026, 11));
        assertEquals(new TotalPorTipo(TipoTrabajador.PLANTA, 2, 5_800_000, 232_000, 6_032_000), totales.get(0));
        assertEquals(new TotalPorTipo(TipoTrabajador.CONTRATISTA, 1, 8_455_000, 0, 8_455_000), totales.get(1));
        assertEquals(new TotalPorTipo(TipoTrabajador.POR_HORAS, 1, 4_125_000, 412_500, 4_537_500), totales.get(2));

        assertEquals(0, servicio.trabajadoresSinPago(YearMonth.of(2026, 11)).size());
        assertEquals(3, servicio.trabajadoresSinPago(YearMonth.of(2026, 12)).size());
        List<Trabajador> dic2024 = servicio.trabajadoresSinPago(YearMonth.of(2024, 12));
        assertEquals(3, dic2024.size());   // el contratista aún no trabajaba (ingresó en 2025)
        assertTrue(dic2024.stream().noneMatch(t -> t.getDocumento().equals("80765432")));
    }

    @Test
    void eliminarTrabajadorBorraSusPagos() throws Exception {
        registrarCasos1a4();
        liquidador.liquidar(buscar("52123456"), NOVIEMBRE);
        servicio.eliminar("52123456");
        assertEquals(3, servicio.listarTrabajadores().size());
        assertEquals(0, servicio.listarPagos().size());
    }
}
