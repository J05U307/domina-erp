package com.domina.erp.ui.componentes.tabla;

/**
 * Lógica pura que decide qué columnas caben según el ancho de la tabla.
 * Con menos de {@value #LIMITE_PRIORIDAD_3} px se ocultan las columnas de
 * prioridad 3; con menos de {@value #LIMITE_PRIORIDAD_2} px también las de
 * prioridad 2. Las de prioridad 1 siempre se ven.
 *
 * <pre>{@code
 * PrioridadColumnas.visible(3, 850); // false
 * PrioridadColumnas.prioridadMaxima(650); // 1
 * }</pre>
 */
public final class PrioridadColumnas {

    public static final double LIMITE_PRIORIDAD_3 = 900;
    public static final double LIMITE_PRIORIDAD_2 = 700;

    private PrioridadColumnas() {
    }

    /**
     * Prioridad más alta (número mayor) que todavía se muestra con ese ancho.
     * Un ancho ≤ 0 (la tabla aún no se ha dibujado) muestra todo.
     */
    public static int prioridadMaxima(double ancho) {
        if (ancho <= 0 || ancho >= LIMITE_PRIORIDAD_3) {
            return 3;
        }
        return ancho >= LIMITE_PRIORIDAD_2 ? 2 : 1;
    }

    /** ¿Se muestra una columna de esa prioridad? Prioridades fuera de 1..3 se acotan. */
    public static boolean visible(int prioridad, double ancho) {
        int p = Math.max(1, Math.min(3, prioridad));
        return p <= prioridadMaxima(ancho);
    }
}
