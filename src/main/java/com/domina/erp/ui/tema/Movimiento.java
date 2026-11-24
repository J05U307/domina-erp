package com.domina.erp.ui.tema;

import atlantafx.base.util.Animations;
import javafx.animation.Animation;
import javafx.animation.FadeTransition;
import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.ParallelTransition;
import javafx.animation.PauseTransition;
import javafx.animation.Timeline;
import javafx.animation.TranslateTransition;
import javafx.beans.property.DoubleProperty;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.css.PseudoClass;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Labeled;
import javafx.scene.image.ImageView;
import javafx.scene.image.WritableImage;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.util.Duration;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.function.Function;

/**
 * Animaciones de la app (doc 12 · 03). Las pantallas no crean
 * {@code Transition} a mano: llaman a estos métodos. Cada método detiene la
 * animación anterior del mismo nodo antes de empezar.
 *
 * <pre>{@code
 * Movimiento.entrar(pagina);
 * Movimiento.sacudir(formulario);
 * Movimiento.contar(lblTotal, BigDecimal.ZERO, total, Formato::moneda);
 * }</pre>
 */
public final class Movimiento {

    public static final PseudoClass RESALTADA = PseudoClass.getPseudoClass("resaltada");
    private static final String CLAVE = "dm-movimiento";

    private Movimiento() {
    }

    /** Aparece con fade y sube 8 px. */
    public static void entrar(Node nodo) {
        Duration d = Duraciones.normal();
        if (d.equals(Duration.ZERO)) {
            detener(nodo);
            nodo.setOpacity(1);
            nodo.setTranslateY(0);
            return;
        }
        nodo.setOpacity(0);
        nodo.setTranslateY(8);
        FadeTransition fade = new FadeTransition(d, nodo);
        fade.setToValue(1);
        TranslateTransition sube = new TranslateTransition(d, nodo);
        sube.setToY(0);
        ParallelTransition p = new ParallelTransition(fade, sube);
        p.setInterpolator(Interpolator.EASE_OUT);
        iniciar(nodo, p);
    }

    /** Desaparece con fade; al terminar ejecuta {@code alTerminar}. */
    public static void salir(Node nodo, Runnable alTerminar) {
        Duration d = Duraciones.rapida();
        if (d.equals(Duration.ZERO)) {
            detener(nodo);
            if (alTerminar != null) {
                alTerminar.run();
            }
            return;
        }
        FadeTransition fade = new FadeTransition(d.multiply(1.3), nodo);
        fade.setToValue(0);
        fade.setInterpolator(Interpolator.EASE_IN);
        fade.setOnFinished(e -> {
            if (alTerminar != null) {
                alTerminar.run();
            }
        });
        iniciar(nodo, fade);
    }

    /** Sacude horizontalmente (errores de validación o login). */
    public static void sacudir(Node nodo) {
        if (Duraciones.reducidas()) {
            return;
        }
        Timeline t = Animations.shakeX(nodo, 6);
        t.setRate(1.6);
        t.setOnFinished(e -> nodo.setTranslateX(0));
        iniciar(nodo, t);
    }

    /** Destello suave (fila nueva o editada). El color lo pone el CSS con {@code :resaltada}. */
    public static void resaltar(Node nodo) {
        nodo.pseudoClassStateChanged(RESALTADA, true);
        PauseTransition espera = new PauseTransition(Duration.millis(Duraciones.reducidas() ? 400 : 900));
        espera.setOnFinished(e -> nodo.pseudoClassStateChanged(RESALTADA, false));
        espera.play();
    }

    /** Latido corto ("agregado al carrito"). */
    public static void pulso(Node nodo) {
        if (Duraciones.reducidas()) {
            return;
        }
        Timeline t = Animations.pulse(nodo, 1.06);
        t.setRate(2);
        t.setOnFinished(e -> {
            nodo.setScaleX(1);
            nodo.setScaleY(1);
        });
        iniciar(nodo, t);
    }

    /** El número del label cuenta desde {@code desde} hasta {@code hasta}. */
    public static void contar(Labeled label, BigDecimal desde, BigDecimal hasta,
                              Function<BigDecimal, String> formato) {
        BigDecimal fin = hasta == null ? BigDecimal.ZERO : hasta;
        Duration d = Duraciones.conteo();
        if (d.equals(Duration.ZERO)) {
            detener(label);
            label.setText(formato.apply(fin));
            return;
        }
        BigDecimal inicio = desde == null ? BigDecimal.ZERO : desde;
        int escala = Math.max(0, fin.scale());
        DoubleProperty valor = new SimpleDoubleProperty(inicio.doubleValue());
        valor.addListener((o, a, b) -> label.setText(formato.apply(
                BigDecimal.valueOf(b.doubleValue()).setScale(escala, RoundingMode.HALF_UP))));
        Timeline t = new Timeline(new KeyFrame(d, new KeyValue(valor, fin.doubleValue(), Interpolator.EASE_OUT)));
        t.setOnFinished(e -> label.setText(formato.apply(fin)));
        label.setText(formato.apply(inicio));
        iniciar(label, t);
    }

    /** Anima el ancho preferido (sidebar colapsable). */
    public static void anchura(Region region, double nuevoAncho) {
        Duration d = Duraciones.normal();
        if (d.equals(Duration.ZERO)) {
            detener(region);
            region.setPrefWidth(nuevoAncho);
            region.setMinWidth(nuevoAncho);
            return;
        }
        Timeline t = new Timeline(new KeyFrame(d,
                new KeyValue(region.prefWidthProperty(), nuevoAncho, Interpolator.EASE_BOTH),
                new KeyValue(region.minWidthProperty(), nuevoAncho, Interpolator.EASE_BOTH)));
        iniciar(region, t);
    }

    /**
     * Cambio de tema con fundido cruzado: toma una foto de la escena, la pone
     * encima, aplica el cambio y desvanece la foto.
     */
    public static void cruzarTema(Scene escena, Runnable cambiar) {
        Parent raiz = escena.getRoot();
        if (Duraciones.reducidas() || !(raiz instanceof Pane pane)) {
            cambiar.run();
            return;
        }
        WritableImage foto = raiz.snapshot(null, null);
        ImageView capa = new ImageView(foto);
        capa.setManaged(false);
        capa.setMouseTransparent(true);
        capa.setFitWidth(escena.getWidth());
        capa.setFitHeight(escena.getHeight());
        pane.getChildren().add(capa);
        if (pane instanceof StackPane) {
            capa.toFront();
        }
        cambiar.run();
        FadeTransition fade = new FadeTransition(Duraciones.lenta().multiply(1.4), capa);
        fade.setToValue(0);
        fade.setInterpolator(Interpolator.EASE_OUT);
        fade.setOnFinished(e -> pane.getChildren().remove(capa));
        fade.play();
    }

    /**
     * Fundido cruzado dentro de un {@link StackPane} (Login ↔ Shell): el nodo
     * nuevo entra encima con fade (LENTA) y al terminar se quitan los demás
     * hijos. Con animaciones reducidas reemplaza al instante.
     */
    public static void fundirCruzado(StackPane contenedor, Node nuevo) {
        Duration d = Duraciones.lenta();
        contenedor.getChildren().forEach(Movimiento::detener);
        if (d.equals(Duration.ZERO) || contenedor.getChildren().isEmpty()) {
            detener(nuevo);
            nuevo.setOpacity(1);
            contenedor.getChildren().setAll(nuevo);
            return;
        }
        contenedor.getChildren().remove(nuevo);
        contenedor.getChildren().add(nuevo);
        nuevo.setOpacity(0);
        FadeTransition fade = new FadeTransition(d, nuevo);
        fade.setToValue(1);
        fade.setInterpolator(Interpolator.EASE_OUT);
        fade.setOnFinished(e -> contenedor.getChildren().retainAll(nuevo));
        iniciar(nuevo, fade);
    }

    /** Desliza el nodo verticalmente hasta {@code y} (indicador del ítem activo del sidebar). */
    public static void deslizarY(Node nodo, double y, Runnable alTerminar) {
        Duration d = Duraciones.normal();
        if (d.equals(Duration.ZERO)) {
            detener(nodo);
            nodo.setTranslateY(y);
            if (alTerminar != null) {
                alTerminar.run();
            }
            return;
        }
        TranslateTransition t = new TranslateTransition(d, nodo);
        t.setToY(y);
        t.setInterpolator(Interpolator.EASE_OUT);
        t.setOnFinished(e -> {
            if (alTerminar != null) {
                alTerminar.run();
            }
        });
        iniciar(nodo, t);
    }

    /**
     * Aparece creciendo desde el 40 % con un leve rebote (éxito de una venta).
     * Con animaciones reducidas queda visible al instante.
     */
    public static void brotar(Node nodo) {
        Duration d = Duraciones.lenta();
        if (d.equals(Duration.ZERO)) {
            detener(nodo);
            nodo.setOpacity(1);
            nodo.setScaleX(1);
            nodo.setScaleY(1);
            return;
        }
        nodo.setOpacity(0);
        nodo.setScaleX(0.4);
        nodo.setScaleY(0.4);
        Interpolator rebote = Interpolator.SPLINE(0.34, 1.56, 0.64, 1);
        Timeline t = new Timeline(
                new KeyFrame(d.multiply(0.6), new KeyValue(nodo.opacityProperty(), 1, Interpolator.EASE_OUT)),
                new KeyFrame(d.multiply(1.4),
                        new KeyValue(nodo.scaleXProperty(), 1, rebote),
                        new KeyValue(nodo.scaleYProperty(), 1, rebote)));
        iniciar(nodo, t);
    }

    /**
     * "Dibuja" el trazo de una figura (p. ej. el check de éxito) animando su
     * {@code strokeDashOffset}; {@code longitud} es el largo total del trazo y
     * {@code retraso} la espera antes de empezar.
     */
    public static void trazar(javafx.scene.shape.Shape figura, double longitud, Duration retraso) {
        Duration d = Duraciones.lenta();
        figura.getStrokeDashArray().setAll(longitud, longitud);
        if (d.equals(Duration.ZERO)) {
            detener(figura);
            figura.setStrokeDashOffset(0);
            return;
        }
        figura.setStrokeDashOffset(longitud);
        Timeline t = new Timeline(
                new KeyFrame(retraso, new KeyValue(figura.strokeDashOffsetProperty(), longitud)),
                new KeyFrame(retraso.add(d.multiply(1.2)),
                        new KeyValue(figura.strokeDashOffsetProperty(), 0, Interpolator.EASE_OUT)));
        iniciar(figura, t);
    }

    /** Detiene la animación activa del nodo, si hay. */
    public static void detener(Node nodo) {
        Object previa = nodo.getProperties().remove(CLAVE);
        if (previa instanceof Animation a) {
            a.stop();
        }
    }

    private static void iniciar(Node nodo, Animation animacion) {
        detener(nodo);
        nodo.getProperties().put(CLAVE, animacion);
        animacion.play();
    }
}
