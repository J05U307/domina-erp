package com.domina.erp.ui.componentes.tabla;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/**
 * Acciones de una tabla o lista ya resueltas por permiso (rol y escritura de
 * la pantalla). Se calcula una vez al construir el componente; luego
 * {@link #paraFila} reparte por fila. Lógica pura.
 *
 * <pre>{@code
 * ConjuntoAcciones<X> c = ConjuntoAcciones.resolver(editar, kardex, List.of(cambiarEstado),
 *         Permisos.permite(Roles.ALMACEN), Permisos::permite);
 * if (!c.vacio()) { ... agrega la columna de acciones ... }
 * }</pre>
 */
public final class ConjuntoAcciones<T> {

    private final AccionFila<T> principal;
    private final AccionFila<T> contextual;
    private final List<AccionFila<T>> otras;

    private ConjuntoAcciones(AccionFila<T> principal, AccionFila<T> contextual, List<AccionFila<T>> otras) {
        this.principal = principal;
        this.contextual = contextual;
        this.otras = List.copyOf(otras);
    }

    /**
     * @param puedeEscribir permiso de escritura de la pantalla ("Editar" pasa a "Ver" sin él)
     * @param puede         decide si el rol actual tiene alguno de los roles de la acción
     */
    public static <T> ConjuntoAcciones<T> resolver(AccionFila<T> principal, AccionFila<T> contextual,
                                                   List<AccionFila<T>> otras, boolean puedeEscribir,
                                                   Predicate<String[]> puede) {
        return new ConjuntoAcciones<>(
                resolverUna(principal, puedeEscribir, puede),
                resolverUna(contextual, puedeEscribir, puede),
                ResolutorAcciones.porPermiso(otras == null ? List.of() : otras, puedeEscribir, puede));
    }

    private static <T> AccionFila<T> resolverUna(AccionFila<T> a, boolean puedeEscribir, Predicate<String[]> puede) {
        if (a == null) {
            return null;
        }
        List<AccionFila<T>> r = ResolutorAcciones.porPermiso(java.util.Collections.singletonList(a), puedeEscribir, puede);
        return r.isEmpty() ? null : r.get(0);
    }

    /** ¿Ninguna acción aplica al rol actual? (entonces no hay columna de acciones). */
    public boolean vacio() {
        return principal == null && contextual == null && otras.isEmpty();
    }

    /** Huecos de botón que necesita la columna: principal, contextual y "⋯". */
    public int huecos() {
        return (principal == null ? 0 : 1) + (contextual == null ? 0 : 1) + (otras.isEmpty() ? 0 : 1);
    }

    public BotonesFila<T> paraFila(T item) {
        if (item == null || vacio()) {
            return BotonesFila.ninguno();
        }
        return BotonesFila.calcular(principal, contextual, otras, item);
    }

    public AccionFila<T> principal() {
        return principal;
    }

    public AccionFila<T> contextual() {
        return contextual;
    }

    public List<AccionFila<T>> otras() {
        return new ArrayList<>(otras);
    }
}
