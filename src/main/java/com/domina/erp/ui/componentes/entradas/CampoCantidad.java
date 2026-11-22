package com.domina.erp.ui.componentes.entradas;

import javafx.scene.control.Label;

/**
 * Cantidad con el símbolo de su unidad al lado: "250 | g".
 *
 * <pre>{@code
 * CampoCantidad c = new CampoCantidad();
 * c.setUnidad("kg");
 * }</pre>
 */
public class CampoCantidad extends CampoNumero {

    private final Label sufijo = new Label();

    public CampoCantidad() {
        decimales(4);
        campo.getStyleClass().add("dm-campo--cantidad");
        sufijo.getStyleClass().add("dm-campo__sufijo");
        campo.setRight(sufijo);
        sufijo.setVisible(false);
    }

    public CampoCantidad unidad(String simbolo) {
        setUnidad(simbolo);
        return this;
    }

    public void setUnidad(String simbolo) {
        sufijo.setText(simbolo == null ? "" : simbolo);
        sufijo.setVisible(simbolo != null && !simbolo.isBlank());
    }
}
