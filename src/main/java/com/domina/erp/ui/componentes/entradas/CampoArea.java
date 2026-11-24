package com.domina.erp.ui.componentes.entradas;

import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.scene.Node;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextFormatter;

/**
 * Texto de varias líneas: arranca con 3 líneas y crece hasta 6.
 * Devuelve el texto recortado o {@code null} si está vacío.
 *
 * <pre>{@code
 * CampoArea motivo = new CampoArea().placeholder("Describe el motivo");
 * }</pre>
 */
public class CampoArea implements Entrada<String> {

    private static final int MIN_LINEAS = 3;
    private static final int MAX_LINEAS = 6;

    private final TextArea campo = new TextArea();
    private final ObjectProperty<String> valor = new SimpleObjectProperty<>();
    private boolean sincronizando;

    public CampoArea() {
        campo.getStyleClass().addAll("dm-campo", "dm-campo--area");
        campo.setWrapText(true);
        campo.setPrefRowCount(MIN_LINEAS);
        campo.textProperty().addListener((o, a, b) -> {
            ajustarAlto(b);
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

    public CampoArea placeholder(String texto) {
        campo.setPromptText(texto);
        return this;
    }

    public CampoArea maxCaracteres(int max) {
        campo.setTextFormatter(new TextFormatter<String>(c -> c.getControlNewText().length() <= max ? c : null));
        return this;
    }

    public TextArea control() {
        return campo;
    }

    private void ajustarAlto(String texto) {
        int lineas = texto == null ? 1 : (int) texto.lines().mapToLong(l -> 1 + l.length() / 60).sum();
        campo.setPrefRowCount(Math.max(MIN_LINEAS, Math.min(MAX_LINEAS, lineas)));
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
