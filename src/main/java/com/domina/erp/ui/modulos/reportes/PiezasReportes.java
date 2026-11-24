package com.domina.erp.ui.modulos.reportes;

import com.domina.erp.ui.componentes.bloques.Tarjeta;
import com.domina.erp.ui.tema.Tokens;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

/** Piezas de UI compartidas por las pantallas de reportes (solo combinan componentes y tokens). */
final class PiezasReportes {

    static final double ANCHO_BARRA = 80;

    private PiezasReportes() {
    }

    /**
     * Tarjeta del tablero con título, un resumen en gris a su lado (opcional) y una acción a la
     * derecha (opcional). El contenido crece con la tarjeta.
     */
    static Tarjeta tarjeta(String titulo, Label resumen, Node accion, Node contenido) {
        Label t = new Label(titulo);
        t.getStyleClass().addAll("texto-subtitulo", "dm-tablero__titulo");
        Region relleno = new Region();
        HBox.setHgrow(relleno, Priority.ALWAYS);
        HBox cabecera = new HBox(Tokens.ESPACIO_SM, t);
        cabecera.setAlignment(Pos.CENTER_LEFT);
        if (resumen != null) {
            resumen.getStyleClass().addAll("texto-muted", "texto-pequeno");
            cabecera.getChildren().add(resumen);
        }
        cabecera.getChildren().add(relleno);
        if (accion != null) {
            cabecera.getChildren().add(accion);
        }
        Tarjeta tarjeta = new Tarjeta(cabecera, contenido);
        tarjeta.getStyleClass().add("dm-tablero__tarjeta");
        VBox.setVgrow(contenido, Priority.ALWAYS);
        return tarjeta;
    }

    /** Barra horizontal de proporción (0–1) con la paleta de gráficos. */
    static Node barraProporcion(double proporcion) {
        Region pista = new Region();
        pista.getStyleClass().add("dm-barra-proporcion__pista");
        Region relleno = new Region();
        relleno.getStyleClass().add("dm-barra-proporcion__relleno");
        relleno.setMaxWidth(Region.USE_PREF_SIZE);
        relleno.setPrefWidth(proporcion > 0 ? Math.max(4, ANCHO_BARRA * proporcion) : 0);
        StackPane barra = new StackPane(pista, relleno);
        StackPane.setAlignment(relleno, Pos.CENTER_LEFT);
        barra.setMinSize(ANCHO_BARRA, 8);
        barra.setPrefSize(ANCHO_BARRA, 8);
        barra.setMaxSize(ANCHO_BARRA, 8);
        barra.setAlignment(Pos.CENTER_LEFT);
        return barra;
    }
}
