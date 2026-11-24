package com.domina.erp.ui.infra;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Formatos de texto para la UI: cantidades, moneda (soles), fechas y enums.
 *
 * <pre>{@code
 * Formato.cantidad(new BigDecimal("1.2500"));  // "1.25"
 * Formato.moneda(new BigDecimal("8"));         // "S/ 8.00"
 * Formato.fecha(LocalDate.now());              // "17/11/2026"
 * Formato.legible(Magnitud.MASA);              // "Masa"
 * }</pre>
 */
public final class Formato {

    public static final Locale PERU = Locale.forLanguageTag("es-PE");
    private static final DecimalFormatSymbols SIMBOLOS = DecimalFormatSymbols.getInstance(Locale.ROOT);
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter FECHA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter FECHA_LARGA =
            DateTimeFormatter.ofPattern("EEEE d 'de' MMMM 'de' yyyy", PERU);

    private Formato() {
    }

    /** Cantidad sin ceros sobrantes (hasta 4 decimales). */
    public static String cantidad(BigDecimal valor) {
        return valor == null ? "" : new DecimalFormat("#,##0.####", SIMBOLOS).format(valor);
    }

    /** Cantidad con el símbolo de unidad: "250 g". */
    public static String cantidad(BigDecimal valor, String unidad) {
        if (valor == null) {
            return "";
        }
        return unidad == null || unidad.isBlank() ? cantidad(valor) : cantidad(valor) + " " + unidad;
    }

    /** Número con 2 decimales, sin símbolo: "12.50". */
    public static String decimal2(BigDecimal valor) {
        return valor == null ? "" : new DecimalFormat("#,##0.00", SIMBOLOS).format(valor);
    }

    /** Monto en soles: "S/ 12.50". */
    public static String moneda(BigDecimal valor) {
        return valor == null ? "" : "S/ " + decimal2(valor);
    }

    public static String fecha(LocalDate valor) {
        return valor == null ? "" : FECHA.format(valor);
    }

    public static String fecha(LocalDateTime valor) {
        return valor == null ? "" : FECHA.format(valor);
    }

    public static String fechaHora(LocalDateTime valor) {
        return valor == null ? "" : FECHA_HORA.format(valor);
    }

    public static String hora(LocalDateTime valor) {
        return valor == null ? "" : HORA.format(valor);
    }

    /** "lunes 17 de noviembre de 2026" con la primera letra en mayúscula. */
    public static String fechaLarga(LocalDate valor) {
        if (valor == null) {
            return "";
        }
        return capitalizar(FECHA_LARGA.format(valor));
    }

    /** Texto legible de un enum: {@code AJUSTE_ENTRADA} → "Ajuste entrada". */
    public static String legible(Enum<?> valor) {
        if (valor == null) {
            return "";
        }
        return capitalizar(valor.name().replace('_', ' ').toLowerCase(PERU));
    }

    public static String capitalizar(String texto) {
        if (texto == null || texto.isEmpty()) {
            return texto;
        }
        return texto.substring(0, 1).toUpperCase(PERU) + texto.substring(1);
    }

    public static DateTimeFormatter formatoFecha() {
        return FECHA;
    }
}
