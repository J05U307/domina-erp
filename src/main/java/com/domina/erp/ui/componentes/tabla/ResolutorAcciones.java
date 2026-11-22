package com.domina.erp.ui.componentes.tabla;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;

/**
 * Lógica pura que decide qué acciones se muestran para una fila según el
 * rol, el permiso de escritura de la pantalla y la propia fila.
 */
public final class ResolutorAcciones {

    private ResolutorAcciones() {
    }

    /** Acciones aplicables a la pantalla (rol + escritura), sin mirar filas. */
    public static <T> List<AccionFila<T>> porPermiso(List<AccionFila<T>> todas, boolean puedeEscribir,
                                                     Predicate<String[]> puede) {
        List<AccionFila<T>> r = new ArrayList<>();
        for (AccionFila<T> a : todas) {
            if (a == null) {
                continue;
            }
            AccionFila<T> resuelta = a.resolver(puedeEscribir);
            if (resuelta != null && puede.test(resuelta.roles())) {
                r.add(resuelta);
            }
        }
        return r;
    }

    /** Acciones visibles para una fila concreta. */
    public static <T> List<AccionFila<T>> paraFila(List<AccionFila<T>> aplicables, T item) {
        return aplicables.stream().filter(a -> a.visiblePara(item)).toList();
    }

    /** Orden del menú "⋯": normales primero, las de peligro al final. */
    public static <T> List<AccionFila<T>> ordenMenu(List<AccionFila<T>> acciones) {
        List<AccionFila<T>> copia = new ArrayList<>(acciones);
        copia.sort(Comparator.comparing(a -> a.tipo() == TipoAccion.PELIGRO ? 1 : 0));
        return copia;
    }
}
