package com.domina.erp.ui.componentes.entradas;

import com.domina.erp.ui.infra.Formato;
import javafx.beans.property.ObjectProperty;
import javafx.scene.Node;
import javafx.scene.control.DatePicker;
import javafx.util.StringConverter;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;

/**
 * Fecha ({@link LocalDate}) con formato dd/MM/yyyy.
 *
 * <pre>{@code
 * CampoFecha fecha = new CampoFecha();
 * fecha.setValor(LocalDate.now());
 * }</pre>
 */
public class CampoFecha implements Entrada<LocalDate> {

    private final DatePicker campo = new DatePicker();

    public CampoFecha() {
        campo.getStyleClass().addAll("dm-campo", "dm-campo--fecha");
        campo.setEditable(true);
        campo.setPromptText("dd/mm/aaaa");
        campo.setConverter(new StringConverter<>() {
            @Override
            public String toString(LocalDate fecha) {
                return Formato.fecha(fecha);
            }

            @Override
            public LocalDate fromString(String texto) {
                if (texto == null || texto.isBlank()) {
                    return null;
                }
                try {
                    return LocalDate.parse(texto.trim(), Formato.formatoFecha());
                } catch (DateTimeParseException ex) {
                    return campo.getValue();
                }
            }
        });
        campo.focusedProperty().addListener((o, a, b) -> {
            if (!b) {
                campo.setValue(campo.getConverter().fromString(campo.getEditor().getText()));
            }
        });
    }

    public DatePicker control() {
        return campo;
    }

    @Override
    public ObjectProperty<LocalDate> valorProperty() {
        return campo.valueProperty();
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
    }

    @Override
    public Node nodo() {
        return campo;
    }
}
