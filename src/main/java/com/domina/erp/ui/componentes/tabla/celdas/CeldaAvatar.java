package com.domina.erp.ui.componentes.tabla.celdas;

import com.domina.erp.ui.componentes.basicos.Avatar;
import com.domina.erp.ui.componentes.basicos.Tamano;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.util.function.Function;

/**
 * {@link Avatar} con iniciales + nombre + subtexto. Las iniciales salen de la
 * primera y la última palabra del nombre ("Ana María Pérez" → "AP").
 */
public class CeldaAvatar<T> extends CeldaBase<T> {

    private final Function<T, String> nombre;
    private final Function<T, String> subtexto;
    private final Label lblNombre = new Label();
    private final Label lblSub = new Label();
    private final VBox textos = new VBox(1, lblNombre, lblSub);
    private final HBox caja = new HBox(10);
    private String nombrePrevio;

    public CeldaAvatar(Function<T, String> nombre, Function<T, String> subtexto) {
        this.nombre = nombre;
        this.subtexto = subtexto;
        lblNombre.getStyleClass().addAll("dm-celda__texto", "dm-celda__principal");
        lblSub.getStyleClass().addAll("dm-celda__texto", "dm-celda__secundaria");
        lblNombre.setMinWidth(0);
        lblSub.setMinWidth(0);
        textos.setMinWidth(0);
        textos.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(textos, Priority.ALWAYS);
        caja.setAlignment(Pos.CENTER_LEFT);
        caja.setMinWidth(0);
        caja.getChildren().add(textos);
        tooltipSiTrunca(lblNombre);
        tooltipSiTrunca(lblSub);
    }

    @Override
    protected void mostrar(T item) {
        String n = nombre.apply(item);
        if (!java.util.Objects.equals(n, nombrePrevio) || caja.getChildren().size() == 1) {
            String[] partes = n == null ? new String[0] : n.trim().split("\\s+");
            String primera = partes.length > 0 ? partes[0] : "";
            String ultima = partes.length > 1 ? partes[partes.length - 1] : "";
            Avatar avatar = Avatar.de(primera, ultima).tamano(Tamano.SM);
            if (caja.getChildren().size() > 1) {
                caja.getChildren().set(0, avatar);
            } else {
                caja.getChildren().add(0, avatar);
            }
            nombrePrevio = n;
        }
        lblNombre.setText(n);
        String s = subtexto == null ? null : subtexto.apply(item);
        boolean hay = s != null && !s.isBlank();
        lblSub.setText(hay ? s : null);
        lblSub.setVisible(hay);
        lblSub.setManaged(hay);
        soloGrafico();
        setGraphic(caja);
    }
}
