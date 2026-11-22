package com.domina.erp.ui.componentes.tabla.celdas;

import java.util.function.Function;

/** Texto de una línea, truncado con "…" y tooltip con el texto completo. */
public class CeldaTexto<T> extends CeldaBase<T> {

    private final Function<T, String> texto;

    public CeldaTexto(Function<T, String> texto) {
        this.texto = texto;
        getStyleClass().add("dm-celda__texto");
        tooltipSiTrunca(this);
    }

    @Override
    protected void mostrar(T item) {
        setGraphic(null);
        setText(texto.apply(item));
    }
}
