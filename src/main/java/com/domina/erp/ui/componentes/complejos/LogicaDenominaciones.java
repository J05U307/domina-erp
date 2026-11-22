package com.domina.erp.ui.componentes.complejos;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * Lógica pura (sin JavaFX) del conteo por denominaciones de soles: lista de
 * billetes y monedas y sumas exactas en {@link BigDecimal}.
 */
public final class LogicaDenominaciones {

    /** Billetes en circulación, de mayor a menor. */
    public static final List<BigDecimal> BILLETES = List.of(
            soles("200"), soles("100"), soles("50"), soles("20"), soles("10"));

    /** Monedas en circulación, de mayor a menor. */
    public static final List<BigDecimal> MONEDAS = List.of(
            soles("5"), soles("2"), soles("1"), soles("0.50"), soles("0.20"), soles("0.10"));

    private LogicaDenominaciones() {
    }

    private static BigDecimal soles(String valor) {
        return new BigDecimal(valor).setScale(2);
    }

    /** Subtotal de una denominación; cantidades nulas o negativas cuentan como cero. */
    public static BigDecimal subtotal(BigDecimal denominacion, Integer cantidad) {
        if (denominacion == null || cantidad == null || cantidad <= 0) {
            return soles("0");
        }
        return denominacion.multiply(BigDecimal.valueOf(cantidad)).setScale(2);
    }

    /** Suma exacta de todas las denominaciones contadas. */
    public static BigDecimal total(Map<BigDecimal, Integer> cantidades) {
        BigDecimal suma = soles("0");
        if (cantidades != null) {
            for (Map.Entry<BigDecimal, Integer> e : cantidades.entrySet()) {
                suma = suma.add(subtotal(e.getKey(), e.getValue()));
            }
        }
        return suma;
    }

    /** Texto de la denominación: "S/ 200" o "S/ 0.50". */
    public static String etiqueta(BigDecimal denominacion) {
        BigDecimal d = denominacion.stripTrailingZeros();
        return "S/ " + (d.scale() <= 0 ? d.toBigInteger().toString() : denominacion.setScale(2).toPlainString());
    }
}
