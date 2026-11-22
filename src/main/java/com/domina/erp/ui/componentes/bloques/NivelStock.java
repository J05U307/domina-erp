package com.domina.erp.ui.componentes.bloques;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Nivel de stock de un insumo. "BAJO" usa la misma regla que el backend:
 * {@code stock_actual <= stock_minimo}.
 */
public enum NivelStock {
    INACTIVO, SIN_STOCK, BAJO, CERCA, OK;

    public static NivelStock de(BigDecimal actual, BigDecimal minimo, boolean activo) {
        if (!activo) {
            return INACTIVO;
        }
        BigDecimal a = actual == null ? BigDecimal.ZERO : actual;
        BigDecimal m = minimo == null ? BigDecimal.ZERO : minimo;
        if (a.signum() <= 0) {
            return SIN_STOCK;
        }
        if (a.compareTo(m) <= 0) {
            return BAJO;
        }
        if (a.compareTo(m.multiply(new BigDecimal("1.5"))) <= 0) {
            return CERCA;
        }
        return OK;
    }

    /** Proporción de la barra: {@code actual / max(actual, minimo × 2)}, entre 0 y 1. */
    public static double proporcion(BigDecimal actual, BigDecimal minimo) {
        BigDecimal a = actual == null ? BigDecimal.ZERO : actual.max(BigDecimal.ZERO);
        BigDecimal m = minimo == null ? BigDecimal.ZERO : minimo;
        BigDecimal tope = a.max(m.multiply(BigDecimal.valueOf(2)));
        if (tope.signum() == 0) {
            return 0;
        }
        return a.divide(tope, 4, RoundingMode.HALF_UP).doubleValue();
    }

    public String css() {
        return name().toLowerCase().replace('_', '-');
    }
}
