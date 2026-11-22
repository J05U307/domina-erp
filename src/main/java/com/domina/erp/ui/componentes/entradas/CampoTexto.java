package com.domina.erp.ui.componentes.entradas;

import atlantafx.base.controls.CustomTextField;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.TextFormatter;

/**
 * Campo de texto de una línea. Devuelve el texto recortado o {@code null}
 * si está vacío.
 *
 * <pre>{@code
 * CampoTexto nombre = new CampoTexto().placeholder("Nombre").maxCaracteres(80, true);
 * String valor = nombre.getValor();
 * }</pre>
 */
public class CampoTexto implements Entrada<String> {

    protected final CustomTextField campo = new CustomTextField();
    private final ObjectProperty<String> valor = new SimpleObjectProperty<>();
    private boolean sincronizando;

    public CampoTexto() {
        campo.getStyleClass().add("dm-campo");
        campo.textProperty().addListener((o, a, b) -> {
            if (!sincronizando) {
                sincronizando = true;
                valor.set(b == null || b.isBlank() ? null : b.trim());
                sincronizando = false;
            }
        });
        valor.addListener((o, a, b) -> {
            if (!sincronizando) {
                sincronizando = true;
                campo.setText(b == null ? "" : b);
                sincronizando = false;
            }
        });
    }

    public CampoTexto placeholder(String texto) {
        campo.setPromptText(texto);
        return this;
    }

    /** Limita la longitud; con {@code contador} muestra "12/80" a la derecha. */
    public CampoTexto maxCaracteres(int max, boolean contador) {
        campo.setTextFormatter(new TextFormatter<String>(c ->
                c.getControlNewText().length() <= max ? c : null));
        if (contador) {
            Label lbl = new Label();
            lbl.getStyleClass().addAll("dm-campo__contador", "texto-pequeno", "texto-muted");
            lbl.textProperty().bind(campo.textProperty().length().asString().concat("/" + max));
            campo.setRight(lbl);
        }
        return this;
    }

    public CampoTexto maxCaracteres(int max) {
        return maxCaracteres(max, false);
    }

    public CustomTextField control() {
        return campo;
    }

    @Override
    public ObjectProperty<String> valorProperty() {
        return valor;
    }

    @Override
    public void setError(boolean conError) {
        campo.pseudoClassStateChanged(ERROR, conError);
    }

    @Override
    public void setDeshabilitada(boolean deshabilitada) {
        campo.setDisable(deshabilitada);
    }

    @Override
    public void enfocar() {
        campo.requestFocus();
        campo.end();
    }

    @Override
    public Node nodo() {
        return campo;
    }
}
