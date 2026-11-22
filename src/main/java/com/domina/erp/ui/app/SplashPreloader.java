package com.domina.erp.ui.app;

import com.domina.erp.ui.tema.Tema;
import javafx.animation.FadeTransition;
import javafx.application.Preloader;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import javafx.util.Duration;

/** Ventana de bienvenida mientras arrancan Spring, la BD y Flyway. */
public class SplashPreloader extends Preloader {

    private Stage ventana;

    @Override
    public void start(Stage stage) {
        this.ventana = stage;
        Tema.cargarFuentes();

        ImageView logo = new ImageView(new Image(
                SplashPreloader.class.getResourceAsStream("/ui/img/icono-128.png")));
        logo.setFitWidth(84);
        logo.setFitHeight(84);

        Label nombre = new Label("Domina ERP");
        nombre.getStyleClass().addAll("dm-splash__titulo");
        Label lema = new Label("Café de Especialidad");
        lema.getStyleClass().add("dm-splash__lema");
        Label estado = new Label("Iniciando…");
        estado.getStyleClass().add("dm-splash__estado");
        ProgressBar barra = new ProgressBar(ProgressBar.INDETERMINATE_PROGRESS);
        barra.getStyleClass().add("dm-splash__barra");
        barra.setPrefWidth(220);

        VBox caja = new VBox(10, logo, nombre, lema, barra, estado);
        caja.setAlignment(Pos.CENTER);
        StackPane raiz = new StackPane(caja);
        raiz.getStyleClass().add("dm-splash");

        Scene escena = new Scene(raiz, 480, 300);
        escena.setFill(Color.TRANSPARENT);
        Tema.aplicarHojas(escena, Tema.Modo.CLARO);
        stage.initStyle(StageStyle.TRANSPARENT);
        stage.setScene(escena);
        stage.getIcons().addAll(Tema.iconosVentana());
        stage.centerOnScreen();
        stage.show();
    }

    @Override
    public void handleStateChangeNotification(StateChangeNotification evento) {
        if (evento.getType() == StateChangeNotification.Type.BEFORE_START && ventana != null) {
            FadeTransition fade = new FadeTransition(Duration.millis(200), ventana.getScene().getRoot());
            fade.setToValue(0);
            fade.setOnFinished(e -> ventana.hide());
            fade.play();
        }
    }
}
