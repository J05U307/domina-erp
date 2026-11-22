package com.domina.erp.ui.infra;

import javafx.event.EventHandler;
import javafx.geometry.Point2D;
import javafx.geometry.Rectangle2D;
import javafx.scene.Node;
import javafx.scene.control.Control;
import javafx.scene.control.Tooltip;
import javafx.scene.input.MouseEvent;
import javafx.stage.Screen;
import javafx.stage.WindowEvent;
import javafx.util.Duration;

import java.util.List;

/**
 * Única forma de crear e instalar tooltips en la app (no usar {@code new Tooltip},
 * {@code Tooltip.install} ni {@code setTooltip} directo).
 *
 * <p><b>Por qué existe.</b> JavaFX muestra el tooltip en una ventana aparte, la
 * ancla a solo 10×7 px del puntero y no la mueve mientras está visible. En
 * Linux/X11 esa ventana atrapa el puntero aunque el píxel sea transparente:
 * en cuanto el mouse avanza unos píxeles hacia abajo-derecha entra en ella, el
 * nodo recibe {@code MOUSE_EXITED}, el tooltip se oculta, el puntero vuelve al
 * nodo y el tooltip reaparece… en bucle (parpadeo). Aquí cada tooltip:</p>
 * <ul>
 *   <li>se crea una sola vez por nodo y se reutiliza (cambiar el texto no lo recrea);</li>
 *   <li>usa los mismos tiempos en toda la app, fijados en código (el CSS no los toca,
 *       porque una hoja de estilos pisa lo que se fija en código);</li>
 *   <li>se coloca separado del puntero ({@link #posicion}) y lo sigue mientras se
 *       mueve sobre el nodo, así el puntero nunca queda dentro de su ventana;</li>
 *   <li>si aun así el puntero entra en él (movimiento muy rápido), se aparta.</li>
 * </ul>
 * Los nodos con tooltip no deben cambiar de tamaño, escala ni posición en
 * {@code :hover} (eso también dispara salir/entrar).
 *
 * <pre>{@code
 * Tooltips.instalar(boton, "Guardar · Ctrl+S");
 * Tooltips.instalar(boton, null);               // lo quita
 * Tooltips.grafico(barra, "Lun\nS/ 120.00");    // gráficos: aparece antes
 * }</pre>
 */
public final class Tooltips {

    /** Espera antes de mostrar el tooltip de un control. */
    public static final Duration RETARDO = Duration.millis(400);
    /** Espera antes de mostrar el valor de un gráfico (se recorre con el mouse). */
    public static final Duration RETARDO_GRAFICO = Duration.millis(150);
    /** Margen al salir del nodo: permite pasar a un nodo vecino sin parpadeo. */
    public static final Duration OCULTAR = Duration.millis(200);
    /** Visible mientras el mouse siga encima (JavaFX lo oculta a los 5 s por defecto). */
    public static final Duration DURACION = Duration.hours(1);

    /** Separación del puntero: a la derecha y por debajo del dibujo del cursor. */
    static final double SEPARACION_X = 12;
    static final double SEPARACION_Y = 20;
    /** Separación cuando no cabe debajo (o a la derecha) y se muestra arriba (o a la izquierda). */
    static final double SEPARACION_INVERSA = 8;

    private static final String CLAVE_TOOLTIP = "dm-tooltips.tooltip";
    private static final String CLAVE_SEGUIR = "dm-tooltips.seguir";
    private static final String CLAVE_PREPARADO = "dm-tooltips.preparado";
    private static final String CLASE_GRAFICO = "dm-grafico__tooltip";

    /** Último punto del puntero (pantalla) visto sobre un nodo con tooltip. */
    private static double punteroX;
    private static double punteroY;

    private Tooltips() {
    }

    /** Tooltip suelto con los tiempos y la colocación de la app (para enlazar su texto). */
    public static Tooltip crear(String texto) {
        Tooltip t = new Tooltip(texto);
        t.setShowDelay(RETARDO);
        t.setHideDelay(OCULTAR);
        t.setShowDuration(DURACION);
        t.setWrapText(true);
        t.setMaxWidth(360);
        preparar(t);
        return t;
    }

    /**
     * Pone {@code texto} como tooltip del nodo reutilizando el que ya tenga;
     * {@code null} o vacío lo quita.
     */
    public static Tooltip instalar(Node nodo, String texto) {
        if (texto == null || texto.isBlank()) {
            asignar(nodo, null);
            return null;
        }
        Tooltip actual = de(nodo);
        if (actual != null) {
            actual.setText(texto);
            return actual;
        }
        Tooltip t = crear(texto);
        asignar(nodo, t);
        return t;
    }

    /** Tooltip de un dato de gráfico (barra, porción, punto): aparece antes. */
    public static Tooltip grafico(Node nodo, String texto) {
        Tooltip t = instalar(nodo, texto);
        if (t != null) {
            t.setShowDelay(RETARDO_GRAFICO);
            if (!t.getStyleClass().contains(CLASE_GRAFICO)) {
                t.getStyleClass().add(CLASE_GRAFICO);
            }
        }
        return t;
    }

    /** Asigna un tooltip ya creado con {@link #crear} (p. ej. con texto enlazado); {@code null} lo quita. */
    public static void asignar(Node nodo, Tooltip tooltip) {
        Tooltip actual = de(nodo);
        if (actual == tooltip) {
            return;
        }
        if (tooltip != null) {
            preparar(tooltip);
        }
        if (nodo instanceof Control c) {
            c.setTooltip(tooltip);
        } else {
            if (actual != null) {
                Tooltip.uninstall(nodo, actual);
            }
            if (tooltip != null) {
                Tooltip.install(nodo, tooltip);
            }
        }
        if (tooltip == null) {
            nodo.getProperties().remove(CLAVE_TOOLTIP);
        } else {
            nodo.getProperties().put(CLAVE_TOOLTIP, tooltip);
            seguirPuntero(nodo);
        }
    }

    /** Tooltip instalado en el nodo (o {@code null}). */
    public static Tooltip de(Node nodo) {
        if (nodo instanceof Control c && c.getTooltip() != null) {
            return c.getTooltip();
        }
        return (Tooltip) nodo.getProperties().get(CLAVE_TOOLTIP);
    }

    /**
     * Esquina superior izquierda de la ventana del tooltip para el puntero
     * ({@code px}, {@code py}): debajo y a la derecha; arriba si no cabe debajo y a
     * la izquierda si no cabe a la derecha. La franja vertical nunca incluye al
     * puntero, así su ventana no queda debajo de él.
     */
    static Point2D posicion(double px, double py, double ancho, double alto, Rectangle2D pantalla) {
        double x = px + SEPARACION_X;
        if (x + ancho > pantalla.getMaxX()) {
            x = px - SEPARACION_INVERSA - ancho;
        }
        x = Math.max(pantalla.getMinX(), Math.min(x, pantalla.getMaxX() - ancho));
        double y = py + SEPARACION_Y;
        if (y + alto > pantalla.getMaxY() && py - SEPARACION_INVERSA - alto >= pantalla.getMinY()) {
            y = py - SEPARACION_INVERSA - alto;
        }
        return new Point2D(x, y);
    }

    // ===== Interno =====

    /** Una sola vez por tooltip: recolocar al mostrarse y apartarse si el puntero entra. */
    private static void preparar(Tooltip t) {
        if (t.getProperties().containsKey(CLAVE_PREPARADO)) {
            return;
        }
        t.getProperties().put(CLAVE_PREPARADO, Boolean.TRUE);
        t.addEventHandler(WindowEvent.WINDOW_SHOWN, e -> colocar(t, punteroX, punteroY));
        EventHandler<MouseEvent> apartar = e -> colocar(t, e.getScreenX(), e.getScreenY());
        t.getScene().addEventFilter(MouseEvent.MOUSE_ENTERED, apartar);
        t.getScene().addEventFilter(MouseEvent.MOUSE_MOVED, apartar);
    }

    /** Una sola vez por nodo: recordar el puntero y llevar el tooltip visible con él. */
    private static void seguirPuntero(Node nodo) {
        if (nodo.getProperties().containsKey(CLAVE_SEGUIR)) {
            return;
        }
        nodo.getProperties().put(CLAVE_SEGUIR, Boolean.TRUE);
        EventHandler<MouseEvent> seguir = e -> {
            punteroX = e.getScreenX();
            punteroY = e.getScreenY();
            Tooltip t = de(nodo);
            if (t != null && t.isShowing()) {
                colocar(t, punteroX, punteroY);
            }
        };
        // Filtro (no manejador): se ejecuta antes que el de JavaFX, que usa el punto al mostrar.
        nodo.addEventFilter(MouseEvent.MOUSE_ENTERED, seguir);
        nodo.addEventFilter(MouseEvent.MOUSE_MOVED, seguir);
    }

    private static void colocar(Tooltip t, double px, double py) {
        if (!t.isShowing() || t.getWidth() <= 0) {
            return;
        }
        Point2D p = posicion(px, py, t.getWidth(), t.getHeight(), pantalla(px, py));
        if (p.getX() != t.getAnchorX() || p.getY() != t.getAnchorY()) {
            t.setAnchorX(p.getX());
            t.setAnchorY(p.getY());
        }
    }

    private static Rectangle2D pantalla(double x, double y) {
        List<Screen> pantallas = Screen.getScreensForRectangle(x, y, 1, 1);
        Screen s = pantallas.isEmpty() ? Screen.getPrimary() : pantallas.get(0);
        return s.getVisualBounds();
    }
}
