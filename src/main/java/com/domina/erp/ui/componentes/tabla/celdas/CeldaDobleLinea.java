package com.domina.erp.ui.componentes.tabla.celdas;

import javafx.scene.control.Label;
import javafx.scene.layout.VBox;

import java.util.function.Function;

/** Texto principal + texto secundario pequeño y apagado debajo. */
public class CeldaDobleLinea<T> extends CeldaBase<T> {

    private final Function<T, String> principal;
    private final Function<T, String> secundaria;
    private final Label lblPrincipal = new Label();
    private final Label lblSecundaria = new Label();
    private final VBox caja = new VBox(1, lblPrincipal, lblSecundaria);

    public CeldaDobleLinea(Function<T, String> principal, Function<T, String> secundaria) {
        this.principal = principal;
        this.secundaria = secundaria;
        lblPrincipal.getStyleClass().addAll("dm-celda__texto", "dm-celda__principal");
        lblSecundaria.getStyleClass().addAll("dm-celda__texto", "dm-celda__secundaria");
        lblPrincipal.setMinWidth(0);
        lblSecundaria.setMinWidth(0);
        caja.setMinWidth(0);
        caja.setFillWidth(true);
        caja.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        tooltipSiTrunca(lblPrincipal);
        tooltipSiTrunca(lblSecundaria);
    }

    @Override
    protected void mostrar(T item) {
        lblPrincipal.setText(principal.apply(item));
        String sec = secundaria == null ? null : secundaria.apply(item);
        boolean hay = sec != null && !sec.isBlank();
        lblSecundaria.setText(hay ? sec : null);
        lblSecundaria.setVisible(hay);
        lblSecundaria.setManaged(hay);
        soloGrafico();
        setGraphic(caja);
    }
}
