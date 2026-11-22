package com.domina.erp.ui.shell;

import javafx.scene.Node;

/**
 * Pantalla del shell JavaFX (doc 12 · 01 §5).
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

    /**
     * Texto propio del aviso de salida cuando {@link #tieneCambiosSinGuardar()}
     * es {@code true} y la pantalla no guarda desde el aviso (p. ej. el POS: "La
     * venta en curso se guardará para continuar luego"). {@code null} = el aviso
     * genérico "¿Salir sin guardar?".
     */
    default AvisoSalida avisoSalida() {
        return null;
    }

    /** Pregunta del aviso de salida: título, mensaje, botón de salir y botón de quedarse. */
    record AvisoSalida(String titulo, String mensaje, String botonSalir, String botonQuedarse) {
    }

    /**
     * ¿Puede guardar sus cambios desde el aviso de salida? Si es
     * {@code true}, el {@code Navegador} ofrece "Guardar" además de
     * "Descartar" y "Seguir editando", y llama a {@link #guardarCambios}.
     */
    default boolean puedeGuardarCambios() {
        return false;
    }

    /**
     * Guarda los cambios pendientes y, solo si sale bien, ejecuta
     * {@code siGuarda} (la navegación). Si la validación falla, no la ejecuta.
     */
    default void guardarCambios(Runnable siGuarda) {
    }
}
