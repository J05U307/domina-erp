package com.domina.erp.ui.infra;

import javafx.beans.property.ReadOnlyBooleanProperty;
import javafx.beans.property.ReadOnlyBooleanWrapper;

/**
 * Trabajo en segundo plano lanzado con {@link Tareas}. Permite cancelarlo y
 * saber si sigue en curso (para bloquear botones o mostrar un spinner).
 *
 * <pre>{@code
 * Tarea<List<X>> t = Tareas.ejecutar(ctrl::listar, this::mostrar);
 * boton.vincularCarga(t.enCursoProperty());
 * t.cancelar(); // no se llama ni alTerminar ni alFallar
 * }</pre>
 */
public final class Tarea<T> {

    private final ReadOnlyBooleanWrapper enCurso = new ReadOnlyBooleanWrapper(true);
    private volatile boolean cancelada;
    private volatile Runnable alCancelar = () -> { };

    Tarea() {
    }

    /** Cancela la tarea: sus callbacks ya no se ejecutan. Se puede llamar desde cualquier hilo. */
    public void cancelar() {
        if (cancelada) {
            return;
        }
        cancelada = true;
        alCancelar.run();
        Hilos.enUi(() -> enCurso.set(false));
    }

    public boolean cancelada() {
        return cancelada;
    }

    public boolean enCurso() {
        return enCurso.get();
    }

    public ReadOnlyBooleanProperty enCursoProperty() {
        return enCurso.getReadOnlyProperty();
    }

    void terminar() {
        enCurso.set(false);
    }

    void alCancelar(Runnable accion) {
        this.alCancelar = accion;
    }
}
