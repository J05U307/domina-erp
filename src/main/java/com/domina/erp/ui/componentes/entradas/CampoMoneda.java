package com.domina.erp.ui.componentes.entradas;

import javafx.scene.control.Label;

import java.math.BigDecimal;

/**
 * Monto en soles: prefijo "S/", 2 decimales, alineado a la derecha.
 *
 * <pre>{@code
 * CampoMoneda precio = new CampoMoneda();
 * precio.setValor(new BigDecimal("8.5")); // muestra "8.50"
 * }</pre>
 */
public class CampoMoneda extends CampoNumero {

    public CampoMoneda() {
        decimalesFijos(2);
        minimo(BigDecimal.ZERO);
        campo.getStyleClass().add("dm-campo--moneda");
        Label prefijo = new Label("S/");
        prefijo.getStyleClass().addAll("dm-campo__prefijo");
        campo.setLeft(prefijo);
        placeholder("0.00");
    }
}
