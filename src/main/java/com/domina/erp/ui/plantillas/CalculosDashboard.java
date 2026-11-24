package com.domina.erp.ui.plantillas;

import com.domina.erp.ui.componentes.complejos.CuadriculaTarjetas;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

/**
 * Cálculos puros del tablero ({@link PantallaDashboard}, {@link Graficos}):
 * columnas de la rejilla según el ancho, ubicación de tarjetas anchas y
 * textos de los tooltips de gráficos.
 *
 * <pre>{@code
 * CalculosDashboard.columnas(1200);                        // 2
 * CalculosDashboard.ubicar(List.of(2, 1, 1), 2);           // (0,0,2) (1,0,1) (1,1,1)
 * CalculosDashboard.porcentaje(25, 100);                   // "25 %"
 * }</pre>
 */
public final class CalculosDashboard {

    /** Ancho mínimo cómodo de una tarjeta de gráfico. */
    public static final double ANCHO_MINIMO_TARJETA = 420;
    public static final int COLUMNAS_MAXIMAS = 3;

    /** Posición de una tarjeta en la rejilla. */
    public record Celda(int fila, int columna, int ancho) {
    }

    private CalculosDashboard() {
    }

    /** Columnas de la rejilla para ese ancho (1 a {@value #COLUMNAS_MAXIMAS}). */
    public static int columnas(double ancho) {
        int n = CuadriculaTarjetas.columnas(ancho, ANCHO_MINIMO_TARJETA, PantallaDashboard.HUECO);
        return Math.min(COLUMNAS_MAXIMAS, n);
    }

    /**
     * Ubica tarjetas de izquierda a derecha y de arriba abajo. Una tarjeta que
     * no cabe en lo que queda de la fila pasa a la siguiente; un ancho mayor
     * que las columnas se recorta.
     */
    public static List<Celda> ubicar(List<Integer> anchos, int columnas) {
        int cols = Math.max(1, columnas);
        List<Celda> r = new ArrayList<>(anchos.size());
        int fila = 0;
        int col = 0;
        for (Integer pedido : anchos) {
            int a = Math.max(1, Math.min(cols, pedido == null ? 1 : pedido));
            if (col + a > cols) {
                fila++;
                col = 0;
            }
            r.add(new Celda(fila, col, a));
            col += a;
            if (col >= cols) {
                fila++;
                col = 0;
            }
        }
        return r;
    }

    /** "25 %" (entero, redondeo normal); "0 %" si el total es 0. */
    public static String porcentaje(Number valor, Number total) {
        BigDecimal t = aDecimal(total);
        if (t.signum() == 0) {
            return "0 %";
        }
        BigDecimal p = aDecimal(valor).multiply(BigDecimal.valueOf(100)).divide(t, 0, RoundingMode.HALF_UP);
        return p.toPlainString() + " %";
    }

    /** Texto del tooltip de un punto: "Ventas · Lun\nS/ 120.00" (sin serie si no tiene nombre). */
    public static String textoTooltip(String serie, String categoria, String valor) {
        String cabecera = serie == null || serie.isBlank() ? categoria : serie + " · " + categoria;
        return cabecera + "\n" + valor;
    }

    static BigDecimal aDecimal(Number n) {
        if (n == null) {
            return BigDecimal.ZERO;
        }
        if (n instanceof BigDecimal b) {
            return b;
        }
        if (n instanceof Long || n instanceof Integer || n instanceof Short || n instanceof Byte) {
            return BigDecimal.valueOf(n.longValue());
        }
        return BigDecimal.valueOf(n.doubleValue());
    }
}
