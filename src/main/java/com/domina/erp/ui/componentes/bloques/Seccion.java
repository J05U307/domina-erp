package com.domina.erp.ui.componentes.bloques;

import com.domina.erp.ui.tema.Tokens;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;

/**
 * Título de sección + descripción opcional + contenido.
 *
 * <pre>{@code
 * new Seccion("Masa", tarjetasDeMasa);
 * }</pre>
 */
public final class Seccion extends VBox {

    public Seccion(String titulo, Node contenido) {
        this(titulo, null, contenido);
    }

    public Seccion(String titulo, String descripcion, Node contenido) {
        super(Tokens.ESPACIO_SM);
        getStyleClass().add("dm-seccion");
        Label lbl = new Label(titulo);
        lbl.getStyleClass().addAll("texto-subtitulo", "dm-seccion__titulo");
        getChildren().add(lbl);
        if (descripcion != null) {
            Label d = new Label(descripcion);
            d.getStyleClass().addAll("texto-muted", "texto-pequeno");
            d.setWrapText(true);
            getChildren().add(d);
        }
        if (contenido != null) {
            getChildren().add(contenido);
        }
    }
}
