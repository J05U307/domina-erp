package com.domina.erp.ui.componentes.complejos;

/**
 * Estado de navegación de {@link Wizard} (sin JavaFX).
 */
final class NavegacionPasos {

    enum Estado { COMPLETADO, ACTUAL, PENDIENTE }

    private final int total;
    private int actual;

    NavegacionPasos(int total) {
        if (total < 1) {
            throw new IllegalArgumentException("El asistente necesita al menos un paso");
        }
        this.total = total;
    }

    int total() {
        return total;
    }

    int actual() {
        return actual;
    }

    boolean puedeRetroceder() {
        return actual > 0;
    }

    boolean esUltimo() {
        return actual == total - 1;
    }

    /** Avanza un paso; no hace nada en el último. */
    boolean avanzar() {
        if (esUltimo()) {
            return false;
        }
        actual++;
        return true;
    }

    boolean retroceder() {
        if (!puedeRetroceder()) {
            return false;
        }
        actual--;
        return true;
    }

    /** Salta a un paso anterior o al actual (no se puede saltar hacia adelante). */
    boolean irA(int indice) {
        if (indice < 0 || indice > actual) {
            return false;
        }
        actual = indice;
        return true;
    }

    Estado estado(int indice) {
        if (indice < actual) {
            return Estado.COMPLETADO;
        }
        return indice == actual ? Estado.ACTUAL : Estado.PENDIENTE;
    }
}
