package com.domina.erp.ui.componentes.overlays;

import com.domina.erp.ui.app.RaizApp;
import com.domina.erp.ui.componentes.basicos.Boton;
import com.domina.erp.ui.componentes.basicos.Tono;
import com.domina.erp.ui.tema.Duraciones;
import com.domina.erp.ui.tema.Iconos;
import com.domina.erp.ui.tema.Tokens;
import javafx.animation.FadeTransition;
import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.ParallelTransition;
import javafx.animation.Timeline;
import javafx.animation.TranslateTransition;
import javafx.beans.property.DoubleProperty;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Rectangle;
import javafx.util.Duration;
import org.kordamp.ikonli.Ikon;

/**
 * Notificación efímera arriba a la derecha. Se crea con {@link Toasts} y se
 * muestra sola al terminar el turno del hilo de UI, así que se puede
 * encadenar {@link #accion} y {@link #duracion}. Dura 4 s (6 s con acción);
 * con el mouse encima el tiempo se pausa.
 */
public final class Toast {

    private final Tono tono;
    private final String mensaje;
    private String textoAccion;
    private Runnable accion;
    private Duration duracion;

    private VBox tarjeta;
    private Timeline tiempo;
    private boolean cerrando;

    Toast(Tono tono, String mensaje) {
        this.tono = tono;
        this.mensaje = mensaje;
    }

    public Tono tono() {
        return tono;
    }

    public String mensaje() {
        return mensaje;
    }

    /** Agrega un enlace (p. ej. "Deshacer"); al pulsarlo se ejecuta y el toast se cierra. */
    public Toast accion(String texto, Runnable alPulsar) {
        this.textoAccion = texto;
        this.accion = alPulsar;
        return this;
    }

    public Toast duracion(Duration valor) {
        this.duracion = valor;
        return this;
    }

    /** Cierra el toast (con fade). */
    public void cerrar() {
        if (tarjeta == null || cerrando) {
            return;
        }
        cerrando = true;
        if (tiempo != null) {
            tiempo.stop();
        }
        Toasts.olvidar(this);
        RaizApp app = RaizApp.actual();
        Runnable quitar = () -> {
            if (app != null) {
                app.capaToasts().getChildren().remove(tarjeta);
            }
        };
        Duration d = Duraciones.rapida();
        if (d.equals(Duration.ZERO)) {
            quitar.run();
            return;
        }
        FadeTransition fade = new FadeTransition(d.multiply(1.5), tarjeta);
        fade.setToValue(0);
        fade.setOnFinished(e -> quitar.run());
        fade.play();
    }

    /** Lo agrega a la capa de toasts. Solo desde el hilo de UI. */
    void mostrar(RaizApp app) {
        Duration total = duracion != null ? duracion : Duration.seconds(accion != null ? 6 : 4);
        tarjeta = construir(total);
        app.capaToasts().getChildren().add(tarjeta);
        entrar();
        tiempo.play();
    }

    private VBox construir(Duration total) {
        Ikon ikon = switch (tono) {
            case EXITO -> Iconos.EXITO;
            case PELIGRO -> Iconos.ERROR;
            case ADVERTENCIA -> Iconos.ALERTA;
            default -> Iconos.INFO;
        };
        Node icono = Iconos.crear(ikon, Tokens.ICONO_MD);
        icono.getStyleClass().add("dm-toast__icono");

        Label lbl = new Label(mensaje);
        lbl.setWrapText(true);
        lbl.getStyleClass().add("dm-toast__mensaje");
        VBox textos = new VBox(Tokens.ESPACIO_XS, lbl);
        HBox.setHgrow(textos, Priority.ALWAYS);

        HBox fila = new HBox(Tokens.ESPACIO_MD, icono, textos);
        fila.setAlignment(Pos.CENTER_LEFT);
        fila.getStyleClass().add("dm-toast__fila");

        if (accion != null && textoAccion != null) {
            Hyperlink enlace = new Hyperlink(textoAccion);
            enlace.getStyleClass().add("dm-toast__accion");
            enlace.setOnAction(e -> {
                cerrar();
                accion.run();
            });
            fila.getChildren().add(enlace);
        }
        Boton x = Boton.icono(Iconos.CERRAR, "Cerrar");
        x.getStyleClass().add("dm-toast__cerrar");
        x.setFocusTraversable(false);
        x.setOnAction(e -> cerrar());
        fila.getChildren().add(x);

        Region barra = new Region();
        barra.getStyleClass().add("dm-toast__barra");
        barra.setMinHeight(3);
        barra.setPrefHeight(3);
        barra.setMaxHeight(3);
        StackPane pista = new StackPane(barra);
        pista.setAlignment(Pos.CENTER_LEFT);
        pista.setMinHeight(3);
        pista.setMaxHeight(3);

        VBox caja = new VBox(fila, pista);
        caja.getStyleClass().addAll("dm-toast", "dm-toast--" + tono.css());
        caja.setMinWidth(300);
        caja.setMaxWidth(400);
        caja.setAccessibleText(mensaje);

        // La tarjeta recorta la barra con sus esquinas redondeadas.
        Rectangle recorte = new Rectangle();
        recorte.setArcWidth(20);
        recorte.setArcHeight(20);
        recorte.widthProperty().bind(caja.widthProperty());
        recorte.heightProperty().bind(caja.heightProperty());
        caja.setClip(recorte);

        DoubleProperty restante = new SimpleDoubleProperty(1);
        barra.maxWidthProperty().bind(caja.widthProperty().multiply(restante));
        barra.prefWidthProperty().bind(barra.maxWidthProperty());
        tiempo = new Timeline(new KeyFrame(total, new KeyValue(restante, 0, Interpolator.LINEAR)));
        tiempo.setOnFinished(e -> cerrar());

        caja.setOnMouseEntered(e -> tiempo.pause());
        caja.setOnMouseExited(e -> {
            if (!cerrando) {
                tiempo.play();
            }
        });
        return caja;
    }

    private void entrar() {
        Duration d = Duraciones.normal();
        if (d.equals(Duration.ZERO)) {
            return;
        }
        tarjeta.setOpacity(0);
        tarjeta.setTranslateX(40);
        FadeTransition fade = new FadeTransition(d, tarjeta);
        fade.setToValue(1);
        TranslateTransition desliza = new TranslateTransition(d, tarjeta);
        desliza.setToX(0);
        ParallelTransition p = new ParallelTransition(fade, desliza);
        p.setInterpolator(Interpolator.EASE_OUT);
        p.play();
    }
}
