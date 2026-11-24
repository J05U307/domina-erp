package com.domina.erp.ui.infra;

import com.domina.erp.ui.shell.PaginaMenu;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Optional;
import java.util.function.Predicate;

/**
 * Historial simple de páginas para {@code Alt+←} (lógica pura, sin JavaFX).
 * Guarda las páginas que se dejaron atrás; no repite la misma dos veces
 * seguidas y se limita a {@value #MAXIMO} entradas.
 */
final class HistorialNavegacion {

    static final int MAXIMO = 30;

    private final Deque<PaginaMenu> pila = new ArrayDeque<>();

    /** Registra la página que se deja (no hace nada con {@code null}). */
    void registrar(PaginaMenu saliente) {
        if (saliente == null || saliente == pila.peekLast()) {
            return;
        }
        pila.addLast(saliente);
        while (pila.size() > MAXIMO) {
            pila.removeFirst();
        }
    }

    /**
     * Saca la página anterior más reciente que cumpla {@code permitida} y que
     * no sea {@code actual}; descarta las que no cumplen.
     */
    Optional<PaginaMenu> anterior(PaginaMenu actual, Predicate<PaginaMenu> permitida) {
        while (!pila.isEmpty()) {
            PaginaMenu p = pila.removeLast();
            if (p != actual && permitida.test(p)) {
                return Optional.of(p);
            }
        }
        return Optional.empty();
    }

    void limpiar() {
        pila.clear();
    }

    int tamano() {
        return pila.size();
    }
}
