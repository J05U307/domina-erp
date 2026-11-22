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
 * Atajos de teclado registrados sobre la {@link Scene} de la app, de dos
 * tipos (tarea 2.4):
 *
 * <ul>
 *   <li><b>Globales</b> ({@link #registrarGlobal}): viven toda la sesión de la
 *       escena (Ctrl+K, Alt+←) y se evalúan primero; su acción decide si aplica.</li>
 *   <li><b>De página</b> ({@link #registrar}): los cambia cada pantalla y se
 *       limpian con {@link #quitarTodosDePagina()}.</li>
 * </ul>
 *
 * <ul>
 *   <li>Ninguno se dispara con la paleta abierta ({@link #setBloqueado}).</li>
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
    private final List<Registro> globales = new ArrayList<>();
    private boolean bloqueado;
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

    /** Registra un atajo global (no lo borra {@link #quitarTodosDePagina()}). Reemplaza el de igual combinación. */
    public Atajos registrarGlobal(KeyCombination combinacion, Runnable accion) {
        Objects.requireNonNull(combinacion, "combinacion");
        Objects.requireNonNull(accion, "accion");
        globales.removeIf(r -> r.combinacion().equals(combinacion));
        globales.add(new Registro(combinacion, accion));
        return this;
    }

    /** Suspende todos los atajos (la paleta abierta maneja su propio teclado). */
    public void setBloqueado(boolean bloqueado) {
        this.bloqueado = bloqueado;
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
        if (bloqueado || hayOverlay.getAsBoolean()) {
            return false;
        }
        for (Registro r : List.copyOf(globales)) {
            if (coincide.test(r.combinacion())) {
                r.accion().run();
                return true;
            }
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
