package com.domina.erp.ui.componentes.tabla.celdas;

import javafx.scene.control.ContentDisplay;
import javafx.scene.control.Labeled;
import javafx.scene.control.OverrunStyle;
import javafx.scene.control.TableCell;
import javafx.scene.control.Tooltip;
import javafx.util.Duration;

/**
 * Base de las celdas de {@code TablaDatos}: el valor de la celda es la fila
 * completa ({@code TableColumn<T, T>}), así cada celda saca lo que necesita.
 * Las subclases implementan {@link #mostrar(Object)}; la base limpia la celda
 * cuando queda vacía.
 */
public abstract class CeldaBase<T> extends TableCell<T, T> {

    protected CeldaBase() {
        getStyleClass().add("dm-celda");
        setTextOverrun(OverrunStyle.ELLIPSIS);
    }

    @Override
    protected final void updateItem(T item, boolean vacio) {
        super.updateItem(item, vacio);
        if (vacio || item == null) {
            setText(null);
            setGraphic(null);
            setTooltip(null);
            return;
        }
        mostrar(item);
    }

    /** Pinta la fila {@code item} (nunca nulo). */
    protected abstract void mostrar(T item);

    /** Muestra solo el gráfico (badges, barras, etc.). */
    protected void soloGrafico() {
        setText(null);
        setContentDisplay(ContentDisplay.GRAPHIC_ONLY);
    }

    /**
     * Pone un tooltip con el texto completo cuando el texto del label se
     * trunca con "…" (usa {@code Labeled.textTruncatedProperty()}, JavaFX 23).
     */
    public static void tooltipSiTrunca(Labeled label) {
        Tooltip tip = new Tooltip();
        tip.setShowDelay(Duration.millis(500));
        tip.textProperty().bind(label.textProperty());
        label.textTruncatedProperty().addListener((o, a, truncado) -> label.setTooltip(truncado ? tip : null));
    }
}
