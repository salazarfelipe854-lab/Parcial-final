package nominalibre.patron;

import java.util.List;
import nominalibre.modelo.Pago;

/** Resultado de liquidar varios trabajadores a la vez. */
public record ResumenLiquidacion(List<Pago> pagos, List<String> errores) {
}
