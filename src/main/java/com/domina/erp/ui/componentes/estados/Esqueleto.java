package com.domina.erp.ui.componentes.estados;

import com.domina.erp.ui.tema.Duraciones;
import com.domina.erp.ui.tema.Tokens;
import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.geometry.Insets;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

/**
 * Marcadores de carga (rectángulos que laten) en vez de un spinner gigante.
 * La animación se detiene sola al quitarse de la escena.
 *
 * <pre>{@code
 * Esqueleto.tabla(8, 4);
 * Esqueleto.tarjetas(6);
 * }</pre>
 */
public final class Esqueleto {

    private Esqueleto() {
    }

    public static Region tabla(int filas, int columnas) {
        VBox caja = new VBox(14);
        caja.setPadding(new Insets(Tokens.ESPACIO_LG));
        for (int f = 0; f < filas; f++) {
            HBox fila = new HBox(Tokens.ESPACIO_XL);
            for (int c = 0; c < columnas; c++) {
                Region r = bloque(c == 0 ? 180 : 90 + (f * 37 + c * 23) % 60, 14);
                if (c == 0) {
                    HBox.setHgrow(r, Priority.SOMETIMES);
                }
                fila.getChildren().add(r);
            }
            caja.getChildren().add(fila);
        }
        return animar(caja);
    }

    public static Region tarjetas(int n) {
        FlowPane caja = new FlowPane(Tokens.ESPACIO_LG, Tokens.ESPACIO_LG);
        caja.setPadding(new Insets(Tokens.ESPACIO_SM));
        for (int i = 0; i < n; i++) {
            VBox t = new VBox(10, bloque(40, 40), bloque(150, 14), bloque(100, 12));
            t.getStyleClass().add("dm-esqueleto__tarjeta");
            t.setPrefSize(240, 130);
            caja.getChildren().add(t);
        }
        return animar(caja);
    }

    public static Region lineas(int n) {
        VBox caja = new VBox(12);
        caja.setPadding(new Insets(Tokens.ESPACIO_SM));
        for (int i = 0; i < n; i++) {
            caja.getChildren().add(bloque(i % 3 == 2 ? 140 : 220, 14));
        }
        return animar(caja);
    }

    private static Region bloque(double ancho, double alto) {
        Region r = new Region();
        r.getStyleClass().add("dm-esqueleto__bloque");
        r.setPrefSize(ancho, alto);
        r.setMinHeight(alto);
        r.setMaxHeight(alto);
        return r;
    }

    private static Region animar(Pane caja) {
        caja.getStyleClass().add("dm-esqueleto");
        if (Duraciones.reducidas()) {
            return caja;
        }
        Timeline t = new Timeline(
                new KeyFrame(Duration.ZERO, new KeyValue(caja.opacityProperty(), 1)),
                new KeyFrame(Duration.millis(900), new KeyValue(caja.opacityProperty(), 0.55)));
        t.setAutoReverse(true);
        t.setCycleCount(Animation.INDEFINITE);
        caja.sceneProperty().addListener((o, a, escena) -> {
            if (escena == null) {
                t.stop();
            } else {
                t.play();
            }
        });
        return caja;
    }
}
