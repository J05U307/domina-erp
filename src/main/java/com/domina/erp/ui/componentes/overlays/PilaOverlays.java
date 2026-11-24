package com.domina.erp.ui.componentes.overlays;

import com.domina.erp.ui.app.RaizApp;
import com.domina.erp.ui.tema.Duraciones;
import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.ScrollBar;
import javafx.scene.control.ScrollPane;
import javafx.scene.effect.GaussianBlur;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.StackPane;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/**
 * Pila de overlays abiertos (modales, drawers, confirmaciones). Se encarga de
 * lo que es común a todos: desenfoque del contenido mientras haya alguno,
 * Esc para el superior, foco atrapado en el superior y restauración del foco.
 * Solo se usa desde el hilo de UI.
 */
final class PilaOverlays {

    private static final double RADIO_BLUR = 6;
    private static final String CLAVE_INSTALADO = "dm-overlays-instalado";

    private static final Deque<OverlayBase<?>> PILA = new ArrayDeque<>();
    private static final GaussianBlur BLUR = new GaussianBlur(0);
    private static Timeline animacionBlur;

    private PilaOverlays() {
    }

    static boolean hayAbiertos() {
        return !PILA.isEmpty();
    }

    /** Agrega el overlay a la capa de modales y lo deja como superior. */
    static void empujar(OverlayBase<?> overlay, RaizApp app) {
        instalar(app);
        Scene escena = app.escena();
        overlay.focoPrevio = escena == null ? null : escena.getFocusOwner();
        boolean primero = PILA.isEmpty();
        PILA.push(overlay);
        app.capaModal().getChildren().add(overlay.raiz());
        if (primero) {
            animarBlur(app.capaContenido(), true);
        }
        Platform.runLater(() -> {
            if (PILA.peek() == overlay) {
                overlay.enfocarInicial();
            }
        });
    }

    /** Quita el overlay de la pila (al empezar a cerrarse) y devuelve el foco. */
    static void sacar(OverlayBase<?> overlay, RaizApp app) {
        boolean eraSuperior = PILA.peek() == overlay;
        PILA.remove(overlay);
        if (PILA.isEmpty()) {
            animarBlur(app.capaContenido(), false);
        }
        if (eraSuperior) {
            Node previo = overlay.focoPrevio;
            Platform.runLater(() -> {
                if (previo != null && previo.getScene() != null && previo.isVisible() && !previo.isDisabled()) {
                    previo.requestFocus();
                } else if (!PILA.isEmpty()) {
                    PILA.peek().devolverFoco();
                }
            });
        }
    }

    // ---------------------------------------------------------------- blur

    private static void animarBlur(StackPane contenido, boolean activar) {
        if (animacionBlur != null) {
            animacionBlur.stop();
            animacionBlur = null;
        }
        double destino = activar ? RADIO_BLUR : 0;
        if (activar) {
            contenido.setEffect(BLUR);
        }
        if (Duraciones.reducidas()) {
            BLUR.setRadius(destino);
            if (!activar) {
                contenido.setEffect(null);
            }
            return;
        }
        Timeline t = new Timeline(new KeyFrame(activar ? Duraciones.lenta() : Duraciones.rapida(),
                new KeyValue(BLUR.radiusProperty(), destino, Interpolator.EASE_BOTH)));
        t.setOnFinished(e -> {
            if (!activar && PILA.isEmpty()) {
                contenido.setEffect(null);
            }
        });
        animacionBlur = t;
        t.play();
    }

    // ------------------------------------------------------ teclado y foco

    private static void instalar(RaizApp app) {
        StackPane capa = app.capaModal();
        if (capa.getProperties().putIfAbsent(CLAVE_INSTALADO, Boolean.TRUE) != null) {
            return;
        }
        // Esc (burbujeo: si un hijo ya lo consumió, no llega aquí).
        capa.addEventHandler(KeyEvent.KEY_PRESSED, e -> {
            if (e.getCode() == KeyCode.ESCAPE && !PILA.isEmpty()) {
                OverlayBase<?> top = PILA.peek();
                if (!top.esPersistente()) {
                    e.consume();
                    top.solicitarCierre();
                }
            }
        });
        // Tab cíclico dentro del overlay superior.
        capa.addEventFilter(KeyEvent.KEY_PRESSED, e -> {
            if (e.getCode() != KeyCode.TAB || PILA.isEmpty() || e.isControlDown() || e.isAltDown()) {
                return;
            }
            OverlayBase<?> top = PILA.peek();
            List<Node> foco = enfocables(top.raiz());
            Node actual = app.escena().getFocusOwner();
            int idx = foco.indexOf(actual);
            if (foco.isEmpty()) {
                e.consume();
            } else if (idx >= 0 && !e.isShiftDown() && idx == foco.size() - 1) {
                e.consume();
                foco.get(0).requestFocus();
            } else if (idx >= 0 && e.isShiftDown() && idx == 0) {
                e.consume();
                foco.get(foco.size() - 1).requestFocus();
            }
        });
        // Si el foco se escapa del superior (clic, Tab raro), se devuelve.
        app.escena().focusOwnerProperty().addListener((o, ant, nuevo) -> {
            if (PILA.isEmpty()) {
                return;
            }
            OverlayBase<?> top = PILA.peek();
            if (nuevo != null && contiene(top.raiz(), nuevo)) {
                top.ultimoFoco = nuevo;
                return;
            }
            Platform.runLater(() -> {
                Node actual = app.escena().getFocusOwner();
                if (PILA.peek() == top && (actual == null || !contiene(top.raiz(), actual))) {
                    top.devolverFoco();
                }
            });
        });
    }

    static boolean contiene(Node raiz, Node nodo) {
        for (Node n = nodo; n != null; n = n.getParent()) {
            if (n == raiz) {
                return true;
            }
        }
        return false;
    }

    /** Controles que reciben foco, en orden de árbol, ignorando ocultos y deshabilitados. */
    static List<Node> enfocables(Node raiz) {
        List<Node> lista = new ArrayList<>();
        recorrer(raiz, lista);
        return lista;
    }

    private static void recorrer(Node nodo, List<Node> lista) {
        if (!nodo.isVisible() || nodo.isDisabled() || !nodo.isManaged()) {
            return;
        }
        if (nodo.isFocusTraversable() && !(nodo instanceof ScrollPane) && !(nodo instanceof ScrollBar)) {
            lista.add(nodo);
        }
        if (nodo instanceof Parent p) {
            for (Node hijo : p.getChildrenUnmodifiable()) {
                recorrer(hijo, lista);
            }
        }
    }
}
