package com.domina.erp.ui.componentes.entradas;

import com.domina.erp.ui.componentes.basicos.Estados;
import javafx.beans.property.ObjectProperty;
import javafx.collections.FXCollections;
import javafx.scene.Node;
import javafx.scene.control.ComboBox;
import javafx.scene.control.ListCell;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Function;

/**
 * Combo de un enum con textos legibles ({@link Estados}). Con
 * {@link #opcionTodos(String)} agrega la opción "Todos" (valor {@code null})
 * para filtros.
 *
 * <pre>{@code
 * ComboEnum<Estado> estado = ComboEnum.de(Estado.class).opcionTodos("Todos");
 * }</pre>
 */
public class ComboEnum<E extends Enum<E>> implements Entrada<E> {

    private final ComboBox<E> combo = new ComboBox<>();
    private final List<E> opciones;
    private String textoTodos;
    private Function<E, String> textos;

    private ComboEnum(List<E> opciones) {
        this.opciones = opciones;
        combo.getStyleClass().addAll("dm-campo", "dm-combo-enum");
        combo.setItems(FXCollections.observableArrayList(opciones));
        combo.setCellFactory(v -> new Celda());
        combo.setButtonCell(new Celda());
        combo.setVisibleRowCount(8);
    }

    public static <E extends Enum<E>> ComboEnum<E> de(Class<E> tipo) {
        return new ComboEnum<>(Arrays.asList(tipo.getEnumConstants()));
    }

    @SafeVarargs
    public static <E extends Enum<E>> ComboEnum<E> de(E... valores) {
        return new ComboEnum<>(Arrays.asList(valores));
    }

    public ComboEnum<E> opcionTodos(String texto) {
        this.textoTodos = texto;
        List<E> items = new ArrayList<>();
        items.add(null);
        items.addAll(opciones);
        combo.setItems(FXCollections.observableArrayList(items));
        combo.setPromptText(texto);
        return this;
    }

    /** Textos propios de las opciones (p. ej. en plural en un filtro); por defecto, los de {@link Estados}. */
    public ComboEnum<E> textos(Function<E, String> textos) {
        this.textos = textos;
        return this;
    }

    public ComboEnum<E> valor(E valor) {
        setValor(valor);
        return this;
    }

    public ComboBox<E> control() {
        return combo;
    }

    public String textoDe(E valor) {
        if (valor == null) {
            return textoTodos == null ? "" : textoTodos;
        }
        return textos != null ? textos.apply(valor) : Estados.texto(valor);
    }

    @Override
    public ObjectProperty<E> valorProperty() {
        return combo.valueProperty();
    }

    @Override
    public void setError(boolean conError) {
        combo.pseudoClassStateChanged(ERROR, conError);
    }

    @Override
    public void setDeshabilitada(boolean deshabilitada) {
        combo.setDisable(deshabilitada);
    }

    @Override
    public void enfocar() {
        combo.requestFocus();
    }

    @Override
    public Node nodo() {
        return combo;
    }

    private final class Celda extends ListCell<E> {
        @Override
        protected void updateItem(E item, boolean vacio) {
            super.updateItem(item, vacio);
            if (vacio) {
                setText(textoTodos);
            } else {
                setText(textoDe(item));
            }
        }
    }
}
