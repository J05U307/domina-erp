package com.domina.erp.ui.componentes.complejos;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * Cálculos puros de {@link ListaTarjetas}: cuántas columnas caben, el ancho
 * de cada tarjeta para llenar la fila y el agrupado en secciones.
 *
 * <pre>{@code
 * CuadriculaTarjetas.columnas(800, 240, 16);       // 3
 * CuadriculaTarjetas.anchoTarjeta(800, 240, 16);   // 256.0
 * }</pre>
 */
public final class CuadriculaTarjetas {

    private CuadriculaTarjetas() {
    }

    /** Columnas que caben con tarjetas de al menos {@code minimo} px (siempre ≥ 1). */
    public static int columnas(double ancho, double minimo, double hueco) {
        if (ancho <= 0 || minimo <= 0) {
            return 1;
        }
        return Math.max(1, (int) Math.floor((ancho + hueco) / (minimo + hueco)));
    }

    /** Ancho de cada tarjeta para que las columnas llenen todo el ancho disponible. */
    public static double anchoTarjeta(double ancho, double minimo, double hueco) {
        if (ancho <= 0) {
            return minimo;
        }
        int n = columnas(ancho, minimo, hueco);
        return Math.max(minimo, Math.floor((ancho - hueco * (n - 1)) / n));
    }

    /**
     * Agrupa respetando el orden de aparición de cada grupo. Un grupo
     * {@code null} o en blanco se llama {@code "Otros"}.
     */
    public static <T> Map<String, List<T>> agrupar(List<T> elementos, Function<T, String> grupo) {
        Map<String, List<T>> r = new LinkedHashMap<>();
        for (T e : elementos) {
            String g = grupo.apply(e);
            String clave = g == null || g.isBlank() ? "Otros" : g;
            r.computeIfAbsent(clave, k -> new ArrayList<>()).add(e);
        }
        return r;
    }
}
