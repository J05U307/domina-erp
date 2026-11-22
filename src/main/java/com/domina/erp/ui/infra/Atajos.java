package com.domina.erp.ui.infra;

import com.domina.erp.ui.componentes.overlays.OverlayBase;
import javafx.scene.Scene;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCodeCombination;
import javafx.scene.input.KeyCombination;
import javafx.scene.input.KeyEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;

/**
 * Atajos de teclado de la página activa, registrados sobre la {@link Scene}
 * de la app (versión mínima de la tarea 1.11; la tarea 2.4 agrega los
 * globales y la ayuda de atajos).
 *
 * <ul>
 *   <li>Usa un manejador (no un filtro) en la escena: si un control ya
 *       consumió la tecla, el atajo no se dispara.</li>
 *   <li>No se dispara si hay un modal, drawer o confirmación abierto
 *       ({@link OverlayBase#hayAbiertos()}).</li>
 *   <li>Para Ctrl usa {@link KeyCombination#SHORTCUT_DOWN} (Ctrl en
 *       Windows/Linux, ⌘ en macOS): ver {@link #ctrl(KeyCode)}.</li>
 * </ul>
 *
 * <pre>{@code
 * Atajos atajos = Atajos.de(escena);
 * atajos.registrar(Atajos.ctrl(KeyCode.N), this::nuevo);
 * atajos.registrar(new KeyCodeCombination(KeyCode.F5), this::refrescar);
 * ...
 * atajos.quitarTodosDePagina();   // al salir de la página
 * }</pre>
 */
public final class Atajos {

    private static final String CLAVE = "dm-atajos";

    /** Atajo registrado: combinación + acción. */
    record Registro(KeyCombination combinacion, Runnable accion) {
    }

    private final List<Registro> dePagina = new ArrayList<>();
    private BooleanSupplier hayOverlay = OverlayBase::hayAbiertos;

    Atajos() {
    }

    /** Atajos de esa escena (se instala un único manejador la primera vez). */
    public static Atajos de(Scene escena) {
        Objects.requireNonNull(escena, "escena");
        Object previo = escena.getProperties().get(CLAVE);
        if (previo instanceof Atajos a) {
            return a;
        }
        Atajos nuevo = new Atajos();
        escena.getProperties().put(CLAVE, nuevo);
        escena.addEventHandler(KeyEvent.KEY_PRESSED, e -> {
            if (!e.isConsumed() && nuevo.despachar(c -> c.match(e))) {
                e.consume();
            }
        });
        return nuevo;
    }

    /** {@code Ctrl+tecla} (⌘ en macOS). */
    public static KeyCombination ctrl(KeyCode tecla) {
        return new KeyCodeCombination(tecla, KeyCombination.SHORTCUT_DOWN);
    }

    /** {@code Alt+tecla}. */
    public static KeyCombination alt(KeyCode tecla) {
        return new KeyCodeCombination(tecla, KeyCombination.ALT_DOWN);
    }

    /** Tecla sola (F5, F1…). */
    public static KeyCombination tecla(KeyCode tecla) {
        return new KeyCodeCombination(tecla);
    }

    /** Registra un atajo de la página activa. Si la combinación ya existía, la reemplaza. */
    public Atajos registrar(KeyCombination combinacion, Runnable accion) {
        Objects.requireNonNull(combinacion, "combinacion");
        Objects.requireNonNull(accion, "accion");
        dePagina.removeIf(r -> r.combinacion().equals(combinacion));
        dePagina.add(new Registro(combinacion, accion));
        return this;
    }

    /** Quita todos los atajos de página (al ocultar la página). */
    public void quitarTodosDePagina() {
        dePagina.clear();
    }

    public int cantidadDePagina() {
        return dePagina.size();
    }

    /**
     * Ejecuta el primer atajo cuya combinación coincide. Devuelve {@code true}
     * si ejecutó alguno (el evento se consume). Separado del evento para
     * poder probarlo sin toolkit.
     */
    boolean despachar(Predicate<KeyCombination> coincide) {
        if (dePagina.isEmpty() || hayOverlay.getAsBoolean()) {
            return false;
        }
        for (Registro r : List.copyOf(dePagina)) {
            if (coincide.test(r.combinacion())) {
                r.accion().run();
                return true;
            }
        }
        return false;
    }

    /** Solo para pruebas. */
    void setHayOverlay(BooleanSupplier proveedor) {
        this.hayOverlay = proveedor;
    }
}
