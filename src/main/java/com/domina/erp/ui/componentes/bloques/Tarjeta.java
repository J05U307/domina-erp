package com.domina.erp.ui.componentes.bloques;

import com.domina.erp.ui.tema.Tokens;
import javafx.css.PseudoClass;
import javafx.scene.Cursor;
import javafx.scene.Node;
import javafx.scene.input.KeyCode;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.VBox;

/**
 * Superficie con radio, borde y padding. Puede ser interactiva (hover +
 * clic) y marcarse como seleccionada.
 *
 * <pre>{@code
 * new Tarjeta(titulo, contenido).interactiva(() -> abrir());
 * }</pre>
 */
public class Tarjeta extends VBox {

    private static final PseudoClass SELECCIONADA = PseudoClass.getPseudoClass("seleccionada");

    public Tarjeta(Node... hijos) {
        super(Tokens.ESPACIO_MD, hijos);
        getStyleClass().add("dm-tarjeta");
    }

    public Tarjeta interactiva(Runnable alPulsar) {
        getStyleClass().add("dm-tarjeta--interactiva");
        setCursor(Cursor.HAND);
        setFocusTraversable(true);
        setOnMouseClicked(e -> {
            if (e.getButton() == MouseButton.PRIMARY) {
                alPulsar.run();
            }
        });
        setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.ENTER || e.getCode() == KeyCode.SPACE) {
                alPulsar.run();
                e.consume();
            }
        });
        return this;
    }

    public Tarjeta seleccionada(boolean valor) {
        pseudoClassStateChanged(SELECCIONADA, valor);
        return this;
    }

    public Tarjeta sinPadding() {
        getStyleClass().add("dm-tarjeta--sin-padding");
        return this;
    }
}
