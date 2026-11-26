package nominalibre.persistencia;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import nominalibre.excepciones.NominaException;
import nominalibre.excepciones.PersistenciaException;
import nominalibre.modelo.DatosTrabajador;
import nominalibre.modelo.TipoTrabajador;
import nominalibre.modelo.Trabajador;

/** Implementación JDBC del DAO de trabajadores. Todas las sentencias usan PreparedStatement. */
public class TrabajadorDAOJdbc implements TrabajadorDAO {

    /** Columnas de trabajador (alias t), compartidas con PagoDAOJdbc. */
    static final String COLUMNAS = "t.documento, t.tipo, t.nombre, t.fecha_ingreso, "
            + "t.salario_base, t.valor_contrato, t.valor_hora, t.horas_mes";

    private static final String INSERTAR = "INSERT INTO trabajador (documento, tipo, nombre, fecha_ingreso, "
            + "salario_base, valor_contrato, valor_hora, horas_mes) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
    private static final String ACTUALIZAR = "UPDATE trabajador SET tipo = ?, nombre = ?, fecha_ingreso = ?, "
            + "salario_base = ?, valor_contrato = ?, valor_hora = ?, horas_mes = ? WHERE documento = ?";
    private static final String ELIMINAR = "DELETE FROM trabajador WHERE documento = ?";
    private static final String EXISTE = "SELECT 1 FROM trabajador WHERE documento = ?";
    private static final String LISTAR = "SELECT " + COLUMNAS + " FROM trabajador t ORDER BY t.nombre";
    private static final String SIN_PAGO = "SELECT " + COLUMNAS + " FROM trabajador t "
            + "WHERE t.fecha_ingreso <= ? "
            + "AND NOT EXISTS (SELECT 1 FROM pago p WHERE p.documento = t.documento AND p.periodo = ?) "
            + "ORDER BY t.nombre";

    private final ConexionBD conexionBD;

    public TrabajadorDAOJdbc(ConexionBD conexionBD) {
        this.conexionBD = conexionBD;
    }

    @Override
    public void insertar(Trabajador trabajador) throws PersistenciaException {
        DatosTrabajador d = trabajador.toDatos();
        try (Connection con = conexionBD.abrir(); PreparedStatement ps = con.prepareStatement(INSERTAR)) {
            ps.setString(1, d.documento());
            ps.setString(2, d.tipo().name());
            ps.setString(3, d.nombre());
            ps.setString(4, d.fechaIngreso().toString());
            escribirDatosDelTipo(ps, 5, d);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new PersistenciaException("No se pudo guardar el trabajador " + d.documento() + ".", e);
        }
    }

    @Override
    public void actualizar(Trabajador trabajador) throws PersistenciaException {
        DatosTrabajador d = trabajador.toDatos();
        try (Connection con = conexionBD.abrir(); PreparedStatement ps = con.prepareStatement(ACTUALIZAR)) {
            ps.setString(1, d.tipo().name());
            ps.setString(2, d.nombre());
            ps.setString(3, d.fechaIngreso().toString());
            escribirDatosDelTipo(ps, 4, d);
            ps.setString(8, d.documento());
            if (ps.executeUpdate() == 0) {
                throw new PersistenciaException("No existe un trabajador con el documento " + d.documento() + ".");
            }
        } catch (SQLException e) {
            throw new PersistenciaException("No se pudo actualizar el trabajador " + d.documento() + ".", e);
        }
    }

    @Override
    public void eliminar(String documento) throws PersistenciaException {
        try (Connection con = conexionBD.abrir(); PreparedStatement ps = con.prepareStatement(ELIMINAR)) {
            ps.setString(1, documento);
            if (ps.executeUpdate() == 0) {
                throw new PersistenciaException("No existe un trabajador con el documento " + documento + ".");
            }
        } catch (SQLException e) {
            throw new PersistenciaException("No se pudo eliminar el trabajador " + documento + ".", e);
        }
    }

    @Override
    public boolean existe(String documento) throws PersistenciaException {
        try (Connection con = conexionBD.abrir(); PreparedStatement ps = con.prepareStatement(EXISTE)) {
            ps.setString(1, documento);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            throw new PersistenciaException("No se pudo consultar el documento " + documento + ".", e);
        }
    }

    @Override
    public List<Trabajador> listar() throws PersistenciaException {
        try (Connection con = conexionBD.abrir(); PreparedStatement ps = con.prepareStatement(LISTAR);
                ResultSet rs = ps.executeQuery()) {
            return leerLista(rs);
        } catch (SQLException e) {
            throw new PersistenciaException("No se pudo leer la lista de trabajadores.", e);
        }
    }

    @Override
    public List<Trabajador> listarSinPago(YearMonth periodo) throws PersistenciaException {
        try (Connection con = conexionBD.abrir(); PreparedStatement ps = con.prepareStatement(SIN_PAGO)) {
            ps.setString(1, periodo.atEndOfMonth().toString());
            ps.setString(2, periodo.toString());
            try (ResultSet rs = ps.executeQuery()) {
                return leerLista(rs);
            }
        } catch (SQLException e) {
            throw new PersistenciaException("No se pudo consultar los trabajadores sin pago.", e);
        }
    }

    private static List<Trabajador> leerLista(ResultSet rs) throws SQLException, PersistenciaException {
        List<Trabajador> lista = new ArrayList<>();
        while (rs.next()) {
            lista.add(leerTrabajador(rs));
        }
        return lista;
    }

    /**
     * R3: reconstruye el trabajador con su tipo correcto (Planta, Contratista o PorHoras),
     * nunca uno genérico. Lo usa también PagoDAOJdbc.
     */
    static Trabajador leerTrabajador(ResultSet rs) throws SQLException, PersistenciaException {
        String documento = rs.getString("documento");
        try {
            DatosTrabajador datos = new DatosTrabajador(
                    TipoTrabajador.valueOf(rs.getString("tipo")),
                    documento,
                    rs.getString("nombre"),
                    LocalDate.parse(rs.getString("fecha_ingreso")),
                    leerDecimal(rs, "salario_base"),
                    leerDecimal(rs, "valor_contrato"),
                    leerDecimal(rs, "valor_hora"),
                    leerEntero(rs, "horas_mes"));
            return datos.crearTrabajador();
        } catch (NominaException | RuntimeException e) {
            throw new PersistenciaException("El trabajador " + documento + " tiene datos inválidos en la base de datos: "
                    + e.getMessage());
        }
    }

    private static void escribirDatosDelTipo(PreparedStatement ps, int desde, DatosTrabajador d) throws SQLException {
        escribirDecimal(ps, desde, d.salarioBase());
        escribirDecimal(ps, desde + 1, d.valorContrato());
        escribirDecimal(ps, desde + 2, d.valorHora());
        if (d.horasMes() == null) {
            ps.setNull(desde + 3, Types.INTEGER);
        } else {
            ps.setInt(desde + 3, d.horasMes());
        }
    }

    private static void escribirDecimal(PreparedStatement ps, int posicion, Double valor) throws SQLException {
        if (valor == null) {
            ps.setNull(posicion, Types.REAL);
        } else {
            ps.setDouble(posicion, valor);
        }
    }

    private static Double leerDecimal(ResultSet rs, String columna) throws SQLException {
        double valor = rs.getDouble(columna);
        return rs.wasNull() ? null : valor;
    }

    static Integer leerEntero(ResultSet rs, String columna) throws SQLException {
        int valor = rs.getInt(columna);
        return rs.wasNull() ? null : valor;
    }
}
