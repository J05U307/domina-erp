package com.domina.erp.ui.shell;

import com.domina.erp.ui.tema.Duraciones;
import javafx.animation.FadeTransition;
import javafx.animation.Interpolator;
import javafx.animation.ParallelTransition;
import javafx.animation.PauseTransition;
import javafx.animation.TranslateTransition;
import javafx.event.EventHandler;
import javafx.geometry.Bounds;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.Pane;
import javafx.util.Duration;

/**
 * Muestra un único {@link GloboMenu} a la vez sobre la capa flotante del
 * {@link Shell} (un {@code Pane} encima del marco que deja pasar el mouse
 * fuera del globo). No usa ventanas emergentes: el globo es un nodo más de la
 * escena, así no lo recorta el sidebar.
 *
 * <ul>
 *   <li>Entra con fade y un deslizamiento corto (6 px) hacia su ancla; con
 *       "Reducir animaciones" aparece y se va al instante.</li>
 *   <li>Sigue abierto mientras el mouse esté sobre el ancla o el globo; al
 *       salir de ambos se cierra tras {@value #RETARDO_CIERRE_MS} ms.</li>
 *   <li>Se cierra con Esc, al hacer clic fuera o al navegar.</li>
 * </ul>
 */
public final class ControlGlobos {

    static final int RETARDO_CIERRE_MS = 150;
    private static final double SEPARACION = 10;
    private static final double MARGEN = 8;
    private static final double DESLIZAMIENTO = 6;

    private final Pane capa;
    private final PauseTransition cierre = new PauseTransition(Duration.millis(RETARDO_CIERRE_MS));
    private final EventHandler<KeyEvent> alTeclear = e -> {
        if (e.getCode() == KeyCode.ESCAPE && estaAbierto()) {
            cerrar();
            e.consume();
        }
    };
    private final EventHandler<MouseEvent> alPresionar = this::alPresionarEnEscena;
    private GloboMenu globo;
    private Node ancla;
    private ParallelTransition entrada;
    private Scene escena;

    public ControlGlobos(Pane capa) {
        this.capa = capa;
        capa.setPickOnBounds(false);
        cierre.setOnFinished(e -> cerrar());
    }

    /** Muestra {@code nuevo} pegado a {@code ancla} (reemplaza al que hubiera). */
    public void mostrar(Node ancla, GloboMenu nuevo) {
        cancelarCierre();
        if (globo != null && this.ancla == ancla && capa.getChildren().contains(globo)) {
            return;
        }
        quitarAhora();
        this.ancla = ancla;
        this.globo = nuevo;
        nuevo.setOnMouseEntered(e -> cancelarCierre());
        nuevo.setOnMouseExited(e -> programarCierre());
        nuevo.setManaged(false);
        capa.getChildren().add(nuevo);
        nuevo.applyCss();
        nuevo.autosize();
        nuevo.layout();
        ubicar(ancla, nuevo);
        engancharEscena();
        animarEntrada(nuevo);
    }

    /** {@code true} si hay un globo visible. */
    public boolean estaAbierto() {
        return globo != null;
    }

    /** Ancla del globo abierto, o {@code null}. */
    public Node ancla() {
        return ancla;
    }

    /** Globo abierto, o {@code null}. */
    public GloboMenu globo() {
        return globo;
    }

    /** Cierra el globo tras el retardo, salvo que el mouse vuelva al ancla o al globo. */
    public void programarCierre() {
        if (globo != null) {
            cierre.playFromStart();
        }
    }

    public void cancelarCierre() {
        cierre.stop();
    }

    /** Cierra el globo (con fade corto). */
    public void cerrar() {
        cierre.stop();
        if (globo == null) {
            return;
        }
        GloboMenu saliente = globo;
        globo = null;
        ancla = null;
        desengancharEscena();
        if (entrada != null) {
            entrada.stop();
        }
        Duration d = Duraciones.rapida();
        if (d.equals(Duration.ZERO)) {
            capa.getChildren().remove(saliente);
            return;
        }
        saliente.setMouseTransparent(true);
        FadeTransition fade = new FadeTransition(d, saliente);
        fade.setToValue(0);
        fade.setInterpolator(Interpolator.EASE_IN);
        fade.setOnFinished(e -> capa.getChildren().remove(saliente));
        fade.play();
    }

    // ------------------------------------------------------------ interno

    private void quitarAhora() {
        if (entrada != null) {
            entrada.stop();
        }
        capa.getChildren().removeIf(n -> n instanceof GloboMenu);
        globo = null;
        ancla = null;
    }

    private void ubicar(Node ancla, GloboMenu g) {
        Bounds a = capa.sceneToLocal(ancla.localToScene(ancla.getBoundsInLocal()));
        double ancho = g.getWidth();
        double alto = g.getHeight();
        double maxX = Math.max(MARGEN, capa.getWidth() - ancho - MARGEN);
        double maxY = Math.max(MARGEN, capa.getHeight() - alto - MARGEN);
        if (g.lado() == GloboMenu.Lado.DERECHA) {
            double x = a.getMaxX() + SEPARACION;
            double y = a.getCenterY() - g.centroTitulo();
            y = Math.max(MARGEN, Math.min(y, maxY));
            g.relocate(x, y);
            g.apuntarA(a.getCenterY() - y);
        } else {
            double x = a.getMinX();
            x = Math.max(MARGEN, Math.min(x, maxX));
            double y = a.getMaxY() + SEPARACION;
            g.relocate(x, y);
            g.apuntarA(a.getCenterX() - x);
        }
    }

    private void animarEntrada(GloboMenu g) {
        Duration d = Duraciones.normal();
        if (d.equals(Duration.ZERO)) {
            g.setOpacity(1);
            return;
        }
        g.setOpacity(0);
        boolean horizontal = g.lado() == GloboMenu.Lado.DERECHA;
        if (horizontal) {
            g.setTranslateX(-DESLIZAMIENTO);
        } else {
            g.setTranslateY(-DESLIZAMIENTO);
        }
        FadeTransition fade = new FadeTransition(d, g);
        fade.setToValue(1);
        TranslateTransition mueve = new TranslateTransition(d, g);
        if (horizontal) {
            mueve.setToX(0);
        } else {
            mueve.setToY(0);
        }
        entrada = new ParallelTransition(fade, mueve);
        entrada.setInterpolator(Interpolator.EASE_OUT);
        entrada.play();
    }

    private void engancharEscena() {
        Scene s = capa.getScene();
        if (s == null || s == escena) {
            return;
        }
        desengancharEscena();
        escena = s;
        s.addEventFilter(KeyEvent.KEY_PRESSED, alTeclear);
        s.addEventFilter(MouseEvent.MOUSE_PRESSED, alPresionar);
    }

    private void desengancharEscena() {
        if (escena != null) {
            escena.removeEventFilter(KeyEvent.KEY_PRESSED, alTeclear);
            escena.removeEventFilter(MouseEvent.MOUSE_PRESSED, alPresionar);
            escena = null;
        }
    }

    /** Clic fuera del globo y de su ancla: se cierra. */
    private void alPresionarEnEscena(MouseEvent e) {
        if (globo == null) {
            return;
        }
        if (contiene(globo, e) || (ancla != null && contiene(ancla, e))) {
            return;
        }
        cerrar();
    }

    private static boolean contiene(Node n, MouseEvent e) {
        Bounds b = n.localToScene(n.getBoundsInLocal());
        return b != null && b.contains(e.getSceneX(), e.getSceneY());
    }
}
