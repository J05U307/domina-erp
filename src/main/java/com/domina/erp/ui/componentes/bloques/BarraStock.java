package com.domina.erp.ui.componentes.bloques;

import com.domina.erp.ui.infra.Formato;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;

import java.math.BigDecimal;

/**
 * Barra horizontal de stock actual vs mínimo + el número ("1.25 kg").
 * Verde (sobrado), ámbar (cerca del mínimo), rojo (≤ mínimo), gris (inactivo).
 *
 * <pre>{@code
 * BarraStock b = new BarraStock();
 * b.mostrar(stockActual, stockMinimo, "kg", true);
 * }</pre>
 */
public final class BarraStock extends HBox {

    private static final double ANCHO = 90;

    private final Region relleno = new Region();
    private final Label texto = new Label();
    private NivelStock nivel;

    public BarraStock() {
        getStyleClass().add("dm-barra-stock");
        Region pista = new Region();
        pista.getStyleClass().add("dm-barra-stock__pista");
        relleno.getStyleClass().add("dm-barra-stock__relleno");
        StackPane barra = new StackPane(pista, relleno);
        StackPane.setAlignment(relleno, Pos.CENTER_LEFT);
        barra.setMinSize(ANCHO, 8);
        barra.setPrefSize(ANCHO, 8);
        barra.setMaxSize(ANCHO, 8);
        relleno.setMaxWidth(Region.USE_PREF_SIZE);
        texto.getStyleClass().add("dm-barra-stock__texto");
        setSpacing(10);
        setAlignment(Pos.CENTER_LEFT);
        getChildren().addAll(barra, texto);
    }

    public void mostrar(BigDecimal actual, BigDecimal minimo, String unidad, boolean activo) {
        NivelStock nuevo = NivelStock.de(actual, minimo, activo);
        if (nivel != null) {
            getStyleClass().remove("dm-barra-stock--" + nivel.css());
        }
        nivel = nuevo;
        getStyleClass().add("dm-barra-stock--" + nivel.css());
        double p = NivelStock.proporcion(actual, minimo);
        relleno.setPrefWidth(Math.max(p > 0 ? 4 : 0, ANCHO * p));
        texto.setText(Formato.cantidad(actual == null ? BigDecimal.ZERO : actual, unidad));
    }

    public NivelStock nivel() {
        return nivel;
    }
}
