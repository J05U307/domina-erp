package com.domina.erp.ui.componentes.entradas;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Conversión de texto a número para los campos numéricos. Acepta coma o
 * punto como separador decimal (sin separador de miles).
 *
 * <pre>{@code
 * ParserNumeros.parsear("1,5");  // 1.5
 * ParserNumeros.parsear("");     // null
 * ParserNumeros.parsear("abc");  // lanza FormatoInvalido
 * }</pre>
 */
public final class ParserNumeros {

    private static final Pattern NUMERO = Pattern.compile("-?\\d+(\\.\\d+)?|-?\\d+\\.|-?\\.\\d+");

    private ParserNumeros() {
    }

    /** Error controlado: el texto no es un número válido. */
    public static final class FormatoInvalido extends RuntimeException {
        public FormatoInvalido(String texto) {
            super("Número inválido: " + texto);
        }
    }

    public static BigDecimal parsear(String texto) {
        if (texto == null || texto.isBlank()) {
            return null;
        }
        String t = normalizar(texto);
        if (!NUMERO.matcher(t).matches()) {
            throw new FormatoInvalido(texto);
        }
        if (t.endsWith(".")) {
            t = t.substring(0, t.length() - 1);
        }
        if (t.startsWith(".") || t.startsWith("-.")) {
            t = t.replace(".", "0.");
        }
        return new BigDecimal(t);
    }

    /**
     * ¿El texto es un estado válido mientras se escribe? Permite "", "-",
     * "1.", ",5", y limita los decimales.
     */
    public static boolean esParcialValido(String texto, boolean negativos, int decimales) {
        if (texto == null || texto.isEmpty()) {
            return true;
        }
        String t = normalizar(texto);
        if (t.startsWith("-")) {
            if (!negativos) {
                return false;
            }
            t = t.substring(1);
        }
        if (t.isEmpty()) {
            return true;
        }
        int punto = t.indexOf('.');
        if (punto != t.lastIndexOf('.')) {
            return false;
        }
        String entero = punto < 0 ? t : t.substring(0, punto);
        String fraccion = punto < 0 ? "" : t.substring(punto + 1);
        if (!entero.chars().allMatch(Character::isDigit) || !fraccion.chars().allMatch(Character::isDigit)) {
            return false;
        }
        if (punto >= 0 && decimales == 0) {
            return false;
        }
        return decimales < 0 || fraccion.length() <= decimales;
    }

    /** Texto para mostrar en un campo (sin separador de miles). {@code decimales < 0}: sin ceros sobrantes. */
    public static String formatear(BigDecimal valor, int decimales) {
        if (valor == null) {
            return "";
        }
        DecimalFormatSymbols simbolos = DecimalFormatSymbols.getInstance(Locale.ROOT);
        if (decimales < 0) {
            return new DecimalFormat("0.####", simbolos).format(valor);
        }
        String patron = decimales == 0 ? "0" : "0." + "0".repeat(decimales);
        return new DecimalFormat(patron, simbolos).format(valor.setScale(decimales, RoundingMode.HALF_UP));
    }

    private static String normalizar(String texto) {
        return texto.trim().replace(" ", "").replace(',', '.');
    }
}
