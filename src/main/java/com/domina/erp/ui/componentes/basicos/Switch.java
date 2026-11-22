package com.domina.erp.ui.componentes.basicos;

import atlantafx.base.controls.ToggleSwitch;
import javafx.beans.property.BooleanProperty;

/**
 * Interruptor animado con etiqueta (envuelve el {@link ToggleSwitch} de AtlantaFX).
 *
 * <pre>{@code
 * Switch s = Switch.de("Reducir animaciones");
 * s.valorProperty().bindBidirectional(prefs.reducirAnimacionesProperty());
 * }</pre>
 */
public final class Switch extends ToggleSwitch {

    private Switch(String texto) {
        super(texto);
        getStyleClass().add("dm-switch");
    }

    public static Switch de(String texto) {
        return new Switch(texto);
    }

    public Switch valor(boolean valor) {
        setSelected(valor);
        return this;
    }

    public BooleanProperty valorProperty() {
        return selectedProperty();
    }

    public boolean valor() {
        return isSelected();
    }
}
