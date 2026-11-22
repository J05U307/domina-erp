package com.domina.erp.ui.componentes.basicos;

import com.domina.erp.ui.tema.Iconos;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;

/**
 * Etiqueta con "x" opcional (filtros activos).
 *
 * <pre>{@code
 * Chip.de("Estado: Activo").alCerrar(() -> filtros.quitar("estado"));
 * }</pre>
 */
public final class Chip extends HBox {

    private final Label texto;

    private Chip(String valor) {
        texto = new Label(valor);
        texto.getStyleClass().add("dm-chip__texto");
        getChildren().add(texto);
        getStyleClass().add("dm-chip");
        setAlignment(Pos.CENTER_LEFT);
        setSpacing(4);
    }

    public static Chip de(String texto) {
        return new Chip(texto);
    }

    public Chip alCerrar(Runnable accion) {
        Button cerrar = new Button();
        cerrar.setGraphic(Iconos.crear(Iconos.CERRAR, 12));
        cerrar.getStyleClass().add("dm-chip__cerrar");
        cerrar.setAccessibleText("Quitar " + texto.getText());
        cerrar.setOnAction(e -> accion.run());
        cerrar.setFocusTraversable(false);
        getChildren().add(cerrar);
        return this;
    }

    public Chip activo(boolean valor) {
        getStyleClass().remove("dm-chip--activo");
        if (valor) {
            getStyleClass().add("dm-chip--activo");
        }
        return this;
    }
}
