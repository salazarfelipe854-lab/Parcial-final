package nominalibre.persistencia;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import nominalibre.excepciones.PersistenciaException;
import nominalibre.modelo.Pago;
import nominalibre.modelo.TipoTrabajador;
import nominalibre.modelo.TotalPorTipo;

/** Implementación JDBC del DAO de pagos. Todas las sentencias usan PreparedStatement. */
public class PagoDAOJdbc implements PagoDAO {

    private static final String INSERTAR = "INSERT INTO pago (documento, periodo, fecha_liquidacion, horas, "
            + "valor_pago, bono, total) VALUES (?, ?, ?, ?, ?, ?, ?)";
    private static final String ELIMINAR = "DELETE FROM pago WHERE id = ?";
    private static final String EXISTE = "SELECT 1 FROM pago WHERE documento = ? AND periodo = ?";
    private static final String LISTAR = "SELECT p.id, p.fecha_liquidacion, p.horas AS horas_pago, p.valor_pago, "
            + "p.bono, p.total, " + TrabajadorDAOJdbc.COLUMNAS
            + " FROM pago p JOIN trabajador t ON t.documento = p.documento "
            + "ORDER BY p.periodo, t.nombre";
    private static final String TOTAL_POR_TIPO = "SELECT t.tipo, COUNT(*) AS cantidad, SUM(p.valor_pago) AS pagos, "
            + "SUM(p.bono) AS bonos, SUM(p.total) AS total "
            + "FROM pago p JOIN trabajador t ON t.documento = p.documento "
            + "WHERE p.periodo = ? GROUP BY t.tipo";

    private final ConexionBD conexionBD;

    public PagoDAOJdbc(ConexionBD conexionBD) {
        this.conexionBD = conexionBD;
    }

    @Override
    public void insertar(Pago pago) throws PersistenciaException {
        try (Connection con = conexionBD.abrir();
                PreparedStatement ps = con.prepareStatement(INSERTAR, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, pago.getTrabajador().getDocumento());
            ps.setString(2, pago.getPeriodo().toString());
            ps.setString(3, pago.getFechaLiquidacion().toString());
            if (pago.getHoras() == null) {
                ps.setNull(4, Types.INTEGER);
            } else {
                ps.setInt(4, pago.getHoras());
            }
            ps.setDouble(5, pago.getValorPago());
            ps.setDouble(6, pago.getBono());
            ps.setDouble(7, pago.getTotal());
            ps.executeUpdate();
            try (ResultSet llaves = ps.getGeneratedKeys()) {
                if (llaves.next()) {
                    pago.setId(llaves.getInt(1));
                }
            }
        } catch (SQLException e) {
            throw new PersistenciaException("No se pudo guardar el pago de " + pago.getTrabajador().getDocumento() + ".", e);
        }
    }

    @Override
    public void eliminar(int id) throws PersistenciaException {
        try (Connection con = conexionBD.abrir(); PreparedStatement ps = con.prepareStatement(ELIMINAR)) {
            ps.setInt(1, id);
            if (ps.executeUpdate() == 0) {
                throw new PersistenciaException("No existe el pago con id " + id + ".");
            }
        } catch (SQLException e) {
            throw new PersistenciaException("No se pudo eliminar el pago " + id + ".", e);
        }
    }

    @Override
    public boolean existe(String documento, YearMonth periodo) throws PersistenciaException {
        try (Connection con = conexionBD.abrir(); PreparedStatement ps = con.prepareStatement(EXISTE)) {
            ps.setString(1, documento);
            ps.setString(2, periodo.toString());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            throw new PersistenciaException("No se pudo consultar los pagos de " + documento + ".", e);
        }
    }

    @Override
    public List<Pago> listar() throws PersistenciaException {
        try (Connection con = conexionBD.abrir(); PreparedStatement ps = con.prepareStatement(LISTAR);
                ResultSet rs = ps.executeQuery()) {
            List<Pago> pagos = new ArrayList<>();
            while (rs.next()) {
                pagos.add(new Pago(
                        rs.getInt("id"),
                        TrabajadorDAOJdbc.leerTrabajador(rs),   // objeto de su tipo correcto
                        LocalDate.parse(rs.getString("fecha_liquidacion")),
                        TrabajadorDAOJdbc.leerEntero(rs, "horas_pago"),
                        rs.getDouble("valor_pago"),
                        rs.getDouble("bono"),
                        rs.getDouble("total")));
            }
            return pagos;
        } catch (SQLException | RuntimeException e) {
            throw new PersistenciaException("No se pudo leer la lista de pagos.", e);
        }
    }

    @Override
    public List<TotalPorTipo> totalPorTipo(YearMonth periodo) throws PersistenciaException {
        Map<TipoTrabajador, TotalPorTipo> totales = new EnumMap<>(TipoTrabajador.class);
        for (TipoTrabajador tipo : TipoTrabajador.values()) {
            totales.put(tipo, new TotalPorTipo(tipo, 0, 0, 0, 0));
        }
        try (Connection con = conexionBD.abrir(); PreparedStatement ps = con.prepareStatement(TOTAL_POR_TIPO)) {
            ps.setString(1, periodo.toString());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    TipoTrabajador tipo = TipoTrabajador.valueOf(rs.getString("tipo"));
                    totales.put(tipo, new TotalPorTipo(tipo, rs.getInt("cantidad"), rs.getDouble("pagos"),
                            rs.getDouble("bonos"), rs.getDouble("total")));
                }
            }
        } catch (SQLException | RuntimeException e) {
            throw new PersistenciaException("No se pudo calcular el total de la nómina.", e);
        }
        return new ArrayList<>(totales.values());
    }
}
