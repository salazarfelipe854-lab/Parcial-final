package nominalibre.util;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Formatos de presentación en español de Colombia: $2.900.000, "noviembre de 2026". */
public final class Formato {

    public static final Locale COLOMBIA = Locale.forLanguageTag("es-CO");

    private static final DecimalFormat PESOS =
            new DecimalFormat("$#,##0", DecimalFormatSymbols.getInstance(COLOMBIA));
    private static final DateTimeFormatter MES =
            DateTimeFormatter.ofPattern("MMMM 'de' yyyy", COLOMBIA);

    private Formato() {
    }

    public static String moneda(double valor) {
        return PESOS.format(valor);
    }

    public static String mes(YearMonth periodo) {
        return MES.format(periodo);
    }

    public static String fecha(LocalDate fecha) {
        return fecha == null ? "" : fecha.toString();
    }
}
