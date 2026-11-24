package com.domina.erp.ui.shell;

import com.domina.erp.ui.tema.Duraciones;
import javafx.animation.Animation;
import javafx.animation.FadeTransition;
import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.SequentialTransition;
import javafx.animation.Timeline;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Rectangle;
import javafx.scene.shape.SVGPath;
import javafx.scene.text.TextAlignment;
import javafx.util.Duration;

import java.time.Year;
import java.util.ArrayList;
import java.util.List;

/**
 * Panel de marca del login (doc 12 · 07 §2): degradado café que "respira",
 * granos de café y destellos difuminados que flotan despacio, logo con halo,
 * frase, un consejo rotativo con fundido (con puntos para elegirlo) y un pie
 * con versión y año.
 *
 * <p>Es un componente propio del login: sus animaciones de ambiente viven aquí
 * (doc 03 §2 regla 6). Son bucles lentos de {@link Timeline} sobre
 * {@code translate/rotate/opacity} (baratos, sin efectos de desenfoque).
 * {@link #iniciar()} las arranca solo si "Reducir animaciones" está apagado;
 * {@link #detener()} las para y deja todo en su posición de reposo. La
 * pantalla las detiene cuando el login sale de la escena o el panel se oculta.</p>
 */
final class PanelMarcaLogin extends StackPane {

    static final List<String> CONSEJOS = List.of(
            "Vende en segundos desde el punto de venta, con atajos de teclado.",
            "Controla insumos y kardex al momento, con alertas de stock bajo.",
            "Abre y cierra caja con el cuadre calculado por ti.",
            "Cada receta descuenta sus insumos en cada venta.",
            "Pulsa Ctrl+K para ir a cualquier pantalla al instante.");
    private static final Duration CADA_CONSEJO = Duration.seconds(7);

    /** Granos: x, y (fracción del panel), escala, giro base. */
    private static final double[][] GRANOS = {
            {0.12, 0.14, 1.25, -28}, {0.84, 0.10, 0.85, 35}, {0.08, 0.56, 0.75, 62},
            {0.90, 0.46, 1.35, -12}, {0.20, 0.86, 1.05, 18}, {0.74, 0.82, 0.70, -48},
            {0.52, 0.06, 0.60, 80}, {0.60, 0.94, 0.95, 140}};
    /** Destellos: x, y (fracción), radio. */
    private static final double[][] DESTELLOS = {{0.18, 0.24, 190}, {0.86, 0.72, 230}, {0.62, 0.30, 120}};

    private final List<Animation> ambiente = new ArrayList<>();
    private final List<Node> movibles = new ArrayList<>();
    private final List<Region> puntos = new ArrayList<>();
    private final Label consejo = new Label();
    private final Timeline rotacion;
    private Animation cambioConsejo;
    private int indice;
    private boolean activo;

    PanelMarcaLogin(Image logo) {
        getStyleClass().add("dm-login__marca");
        setMinWidth(0);

        Region brillo = new Region();
        brillo.getStyleClass().add("dm-login__marca-brillo");
        brillo.setMouseTransparent(true);
        ambiente.add(bucle(6.5, 0, new KeyValue(brillo.opacityProperty(), 0.45, Interpolator.EASE_BOTH),
                new KeyValue(brillo.opacityProperty(), 1.0, Interpolator.EASE_BOTH)));

        Pane decoracion = new Pane();
        decoracion.setMouseTransparent(true);
        decoracion.setMinSize(0, 0);
        for (int i = 0; i < DESTELLOS.length; i++) {
            double[] d = DESTELLOS[i];
            Circle c = new Circle(d[2]);
            c.getStyleClass().add("dm-login__destello");
            ubicar(c, decoracion, d[0], d[1]);
            movibles.add(c);
            ambiente.add(bucle(11 + i * 3, i * 1.7,
                    new KeyValue(c.translateYProperty(), -18, Interpolator.EASE_BOTH),
                    new KeyValue(c.translateYProperty(), 18, Interpolator.EASE_BOTH)));
            decoracion.getChildren().add(c);
        }
        for (int i = 0; i < GRANOS.length; i++) {
            double[] g = GRANOS[i];
            Group grano = grano(g[2], g[3]);
            ubicar(grano, decoracion, g[0], g[1]);
            double amplitud = 10 + (i % 3) * 5;
            ambiente.add(bucle(8 + (i % 4) * 2.3, i * 0.9,
                    new KeyValue(grano.translateYProperty(), -amplitud, Interpolator.EASE_BOTH),
                    new KeyValue(grano.translateYProperty(), amplitud, Interpolator.EASE_BOTH)));
            ambiente.add(bucle(13 + (i % 3) * 3, i * 0.6,
                    new KeyValue(grano.rotateProperty(), g[3] - 9, Interpolator.EASE_BOTH),
                    new KeyValue(grano.rotateProperty(), g[3] + 9, Interpolator.EASE_BOTH)));
            decoracion.getChildren().add(grano);
        }

        getChildren().addAll(brillo, decoracion, centro(logo), pie());
        Rectangle recorte = new Rectangle();
        recorte.widthProperty().bind(widthProperty());
        recorte.heightProperty().bind(heightProperty());
        setClip(recorte);

        rotacion = new Timeline(new KeyFrame(CADA_CONSEJO, e -> mostrarConsejo(indice + 1, true)));
        rotacion.setCycleCount(Animation.INDEFINITE);
        mostrarConsejo(0, false);
    }

    /** Arranca el ambiente y la rotación de consejos (nada si "Reducir animaciones"). */
    void iniciar() {
        if (activo || Duraciones.reducidas()) {
            return;
        }
        activo = true;
        ambiente.forEach(Animation::play);
        rotacion.playFromStart();
    }

    /** Para todo y deja los elementos en reposo. */
    void detener() {
        activo = false;
        ambiente.forEach(Animation::stop);
        rotacion.stop();
        if (cambioConsejo != null) {
            cambioConsejo.stop();
        }
        consejo.setOpacity(1);
        for (Node n : movibles) {
            n.setTranslateY(0);
            if (!(n instanceof Group)) {
                n.setScaleX(1);
                n.setScaleY(1);
            }
            Object giro = n.getProperties().get("dm-giro");
            if (giro instanceof Double g) {
                n.setRotate(g);
            }
        }
        lookupAll(".dm-login__marca-brillo").forEach(n -> n.setOpacity(0.8));
    }

    boolean activo() {
        return activo;
    }

    private VBox centro(Image imagen) {
        ImageView logo = new ImageView(imagen);
        logo.setFitWidth(120);
        logo.setPreserveRatio(true);
        logo.setSmooth(true);
        Circle halo = new Circle(110);
        halo.getStyleClass().add("dm-login__halo");
        StackPane emblema = new StackPane(halo, logo);
        emblema.setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
        ambiente.add(bucle(5.5, 0, new KeyValue(logo.translateYProperty(), -4, Interpolator.EASE_BOTH),
                new KeyValue(logo.translateYProperty(), 4, Interpolator.EASE_BOTH)));
        ambiente.add(bucle(6.5, 0.5, new KeyValue(halo.scaleXProperty(), 0.94, Interpolator.EASE_BOTH),
                new KeyValue(halo.scaleXProperty(), 1.06, Interpolator.EASE_BOTH),
                new KeyValue(halo.scaleYProperty(), 0.94, Interpolator.EASE_BOTH),
                new KeyValue(halo.scaleYProperty(), 1.06, Interpolator.EASE_BOTH)));
        movibles.add(logo);
        movibles.add(halo);

        Label nombre = new Label("Domina ERP");
        nombre.getStyleClass().add("dm-login__marca-nombre");
        Label frase = new Label("Gestión de tu cafetería de especialidad");
        frase.getStyleClass().add("dm-login__marca-frase");
        frase.setWrapText(true);
        frase.setTextAlignment(TextAlignment.CENTER);
        frase.setMaxWidth(340);

        Region linea = new Region();
        linea.getStyleClass().add("dm-login__marca-linea");
        linea.setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);

        consejo.getStyleClass().add("dm-login__consejo");
        consejo.setWrapText(true);
        consejo.setTextAlignment(TextAlignment.CENTER);
        consejo.setAlignment(Pos.CENTER);
        consejo.setMaxWidth(340);

        HBox selector = new HBox(6);
        selector.setAlignment(Pos.CENTER);
        for (int i = 0; i < CONSEJOS.size(); i++) {
            int n = i;
            Region punto = new Region();
            punto.getStyleClass().add("dm-login__punto");
            punto.setCursor(Cursor.HAND);
            punto.setOnMouseClicked(e -> {
                mostrarConsejo(n, true);
                if (activo) {
                    rotacion.playFromStart();
                }
            });
            puntos.add(punto);
            selector.getChildren().add(punto);
        }

        VBox bloqueConsejo = new VBox(12, consejo, selector);
        bloqueConsejo.setAlignment(Pos.CENTER);

        VBox centro = new VBox(14, emblema, nombre, frase, linea, bloqueConsejo);
        VBox.setMargin(linea, new Insets(10, 0, 6, 0));
        centro.setAlignment(Pos.CENTER);
        centro.setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
        return centro;
    }

    private static Label pie() {
        String version = PanelMarcaLogin.class.getPackage().getImplementationVersion();
        String texto = (version == null || version.isBlank() ? "" : "Versión " + version.replace("-SNAPSHOT", "") + "  ·  ")
                + "© " + Year.now().getValue() + " Domina ERP";
        Label pie = new Label(texto);
        pie.getStyleClass().add("dm-login__marca-pie");
        StackPane.setAlignment(pie, Pos.BOTTOM_CENTER);
        StackPane.setMargin(pie, new Insets(0, 0, 28, 0));
        return pie;
    }

    private void mostrarConsejo(int nuevo, boolean animar) {
        int i = Math.floorMod(nuevo, CONSEJOS.size());
        if (animar && i == indice && consejo.getText() != null && !consejo.getText().isEmpty()) {
            return;
        }
        indice = i;
        for (int p = 0; p < puntos.size(); p++) {
            puntos.get(p).getStyleClass().remove("dm-login__punto--activo");
            if (p == i) {
                puntos.get(p).getStyleClass().add("dm-login__punto--activo");
            }
        }
        if (cambioConsejo != null) {
            cambioConsejo.stop();
        }
        if (!animar || Duraciones.reducidas()) {
            consejo.setText(CONSEJOS.get(i));
            consejo.setOpacity(1);
            return;
        }
        FadeTransition sale = new FadeTransition(Duraciones.normal(), consejo);
        sale.setToValue(0);
        sale.setInterpolator(Interpolator.EASE_IN);
        sale.setOnFinished(e -> consejo.setText(CONSEJOS.get(i)));
        FadeTransition entra = new FadeTransition(Duraciones.lenta(), consejo);
        entra.setToValue(1);
        entra.setInterpolator(Interpolator.EASE_OUT);
        cambioConsejo = new SequentialTransition(sale, entra);
        cambioConsejo.play();
    }

    /** Grano de café: cuerpo ovalado + surco en S. */
    private Group grano(double escala, double giro) {
        SVGPath cuerpo = new SVGPath();
        cuerpo.setContent("M0,-15 C9,-15 12,-7 12,0 C12,8 7,15 0,15 C-8,15 -12,7 -12,0 C-12,-8 -8,-15 0,-15 Z");
        cuerpo.getStyleClass().add("dm-login__grano");
        SVGPath surco = new SVGPath();
        surco.setContent("M-1,-13 C5,-6 -5,4 1,13");
        surco.getStyleClass().add("dm-login__grano-surco");
        Group g = new Group(cuerpo, surco);
        g.setScaleX(escala * 1.6);
        g.setScaleY(escala * 1.6);
        g.setRotate(giro);
        g.getProperties().put("dm-giro", giro);
        movibles.add(g);
        return g;
    }

    private static void ubicar(Node n, Pane padre, double fx, double fy) {
        n.layoutXProperty().bind(padre.widthProperty().multiply(fx));
        n.layoutYProperty().bind(padre.heightProperty().multiply(fy));
    }

    /** Bucle de ida y vuelta entre dos estados, con desfase inicial. */
    private static Timeline bucle(double segundos, double desfase, KeyValue... valores) {
        int mitad = valores.length / 2;
        KeyValue[] desde = new KeyValue[mitad];
        KeyValue[] hasta = new KeyValue[mitad];
        for (int i = 0; i < mitad; i++) {
            desde[i] = valores[2 * i];
            hasta[i] = valores[2 * i + 1];
        }
        Timeline t = new Timeline(new KeyFrame(Duration.ZERO, desde), new KeyFrame(Duration.seconds(segundos), hasta));
        t.setAutoReverse(true);
        t.setCycleCount(Animation.INDEFINITE);
        t.setDelay(Duration.seconds(desfase));
        return t;
    }
}
