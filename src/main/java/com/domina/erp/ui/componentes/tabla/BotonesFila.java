package com.domina.erp.ui.componentes.tabla;

import javafx.scene.input.KeyCode;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

/**
 * Reparto de las acciones de una fila concreta (lógica pura): botón
 * principal, botón contextual, menú "⋯" con el resto y la lista completa
 * para el clic derecho. Las acciones nulas no se muestran.
 *
 * @param principal  acción del primer botón de ícono (o {@code null})
 * @param contextual acción del segundo botón de ícono (o {@code null})
 * @param menu       resto, en el orden del menú (las de peligro al final)
 * @param todas      principal + contextual + menú (clic derecho)
 */
public record BotonesFila<T>(AccionFila<T> principal, AccionFila<T> contextual,
                             List<AccionFila<T>> menu, List<AccionFila<T>> todas) {

    public BotonesFila {
        menu = List.copyOf(menu);
        todas = List.copyOf(todas);
    }

    public static <T> BotonesFila<T> ninguno() {
        return new BotonesFila<>(null, null, Collections.emptyList(), Collections.emptyList());
    }

    /** Calcula las acciones visibles para {@code item} (ya filtradas por rol). */
    public static <T> BotonesFila<T> calcular(AccionFila<T> principal, AccionFila<T> contextual,
                                              List<AccionFila<T>> otras, T item) {
        AccionFila<T> p = principal != null && principal.visiblePara(item) ? principal : null;
        AccionFila<T> c = contextual != null && contextual.visiblePara(item) ? contextual : null;
        List<AccionFila<T>> menu = ResolutorAcciones.ordenMenu(ResolutorAcciones.paraFila(otras, item));
        List<AccionFila<T>> todas = new ArrayList<>();
        if (p != null) {
            todas.add(p);
        }
        if (c != null) {
            todas.add(c);
        }
        todas.addAll(menu);
        return new BotonesFila<>(p, c, menu, todas);
    }

    public boolean vacio() {
        return todas.isEmpty();
    }

    /** Primera acción cuyo {@code atajo()} es esa tecla (p. ej. Supr → cambiar estado). */
    public Optional<AccionFila<T>> conAtajo(KeyCode tecla) {
        return todas.stream().filter(a -> a.atajo() == tecla).findFirst();
    }
}
