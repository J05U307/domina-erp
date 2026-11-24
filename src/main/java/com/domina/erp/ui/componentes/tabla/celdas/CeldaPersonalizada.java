package com.domina.erp.ui.componentes.tabla.celdas;

import javafx.scene.Node;

import java.util.function.Function;

/**
 * Escape para casos especiales: la fábrica crea el nodo de cada fila. Úsala
 * solo cuando ningún otro tipo de columna sirve (y justifícalo en la pantalla).
 */
public class CeldaPersonalizada<T> extends CeldaBase<T> {

    private final Function<T, Node> fabrica;

    public CeldaPersonalizada(Function<T, Node> fabrica) {
        this.fabrica = fabrica;
        getStyleClass().add("dm-celda--personalizada");
    }

    @Override
    protected void mostrar(T item) {
        soloGrafico();
        setGraphic(fabrica.apply(item));
    }
}
