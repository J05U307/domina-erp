package com.domina.erp.ui.shell;

import com.domina.erp.ui.comun.menu.PaginaMenu;
import javafx.scene.Node;

/**
 * Pantalla del shell JavaFX (doc 12 · 01 §5). Reemplaza a la interfaz Swing
 * {@code ui.comun.PantallaModulo} cuando Swing desaparezca.
 *
 * <p>Las pantallas reales son beans {@code @Component @Lazy} que el
 * {@code Navegador} crea en el hilo de UI. La vista se arma de forma
 * perezosa en {@link #vista()}, nunca en el constructor (así ningún control
 * JavaFX se crea en pruebas ni antes de que el toolkit esté listo). Lo normal
 * es extender una plantilla de {@code ui.plantillas} en lugar de implementar
 * esta interfaz a mano.</p>
 *
 * <pre>{@code
 * Node n = pantalla.vista();   // la primera vez la construye
 * pantalla.alMostrar();        // carga datos, registra atajos, anima la entrada
 * ...
 * if (!pantalla.tieneCambiosSinGuardar()) pantalla.alOcultar();
 * }</pre>
 */
public interface PantallaModulo {

    // FASE 2: cambiar al PaginaMenu nuevo de ui.shell (tarea 2.1).
    PaginaMenu pagina();

    /** Nodo de la página. Se crea una sola vez y se reutiliza. */
    Node vista();

    /** Al entrar a la página: cargar/refrescar datos y permisos, registrar atajos. */
    default void alMostrar() {
    }

    /** Al salir de la página: cancelar tareas pendientes y quitar atajos. */
    default void alOcultar() {
    }

    /** Si devuelve {@code true}, el {@code Navegador} pregunta antes de salir. */
    default boolean tieneCambiosSinGuardar() {
        return false;
    }
}
