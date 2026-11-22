package com.domina.erp.ui.plantillas;

import com.domina.erp.ui.infra.Tarea;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Lo que una página cancela al ocultarse: {@link Tarea}s sueltas (se cancelan
 * una vez y se olvidan) y cancelaciones permanentes de componentes (p. ej.
 * {@code tabla::cancelar}, se llaman cada vez). Lógica pura de
 * {@link PantallaBase}.
 */
final class Cancelables {

    private final List<Tarea<?>> tareas = new ArrayList<>();
    private final List<Runnable> permanentes = new ArrayList<>();

    <T> Tarea<T> tarea(Tarea<T> tarea) {
        if (tarea != null) {
            tareas.removeIf(t -> !t.enCurso());
            tareas.add(tarea);
        }
        return tarea;
    }

    void siempre(Runnable cancelar) {
        permanentes.add(Objects.requireNonNull(cancelar, "cancelar"));
    }

    /** Cancela todo: las tareas se olvidan, las permanentes quedan para la próxima vez. */
    void cancelarTodo() {
        List<Tarea<?>> copia = List.copyOf(tareas);
        tareas.clear();
        copia.forEach(Tarea::cancelar);
        permanentes.forEach(Runnable::run);
    }

    int tareasPendientes() {
        return tareas.size();
    }
}
