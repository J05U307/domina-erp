package com.domina.erp.ui.componentes.complejos;

import java.util.ArrayList;
import java.util.List;

/**
 * Estado del "Cargar más" de {@link VistaMaestroDetalle} con origen servidor:
 * acumula las páginas recibidas y calcula cuál pedir después. Lógica pura.
 */
final class CargaPaginada<M> {

    private final int tamano;
    private final List<M> acumulado = new ArrayList<>();
    private int siguiente;
    private boolean hayMas;

    CargaPaginada(int tamano) {
        this.tamano = tamano;
    }

    int tamano() {
        return tamano;
    }

    /** Vuelve a la primera página y descarta lo acumulado. */
    void reiniciar() {
        acumulado.clear();
        siguiente = 0;
        hayMas = false;
    }

    /** Número de página a pedir ahora (base 0). */
    int paginaAPedir() {
        return siguiente;
    }

    /**
     * Registra la página recibida y la agrega a lo acumulado. Ignora páginas
     * que no son la esperada (respuesta atrasada).
     *
     * @return {@code true} si se aplicó
     */
    boolean aplicar(int pagina, List<M> contenido, boolean hayMasPaginas) {
        if (pagina != siguiente) {
            return false;
        }
        acumulado.addAll(contenido);
        hayMas = hayMasPaginas;
        siguiente = pagina + 1;
        return true;
    }

    boolean hayMas() {
        return hayMas;
    }

    List<M> elementos() {
        return List.copyOf(acumulado);
    }
}
