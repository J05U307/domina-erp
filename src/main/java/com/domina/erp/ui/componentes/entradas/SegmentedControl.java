package com.domina.erp.ui.componentes.entradas;

import atlantafx.base.theme.Styles;
import com.domina.erp.ui.componentes.basicos.Estados;
import com.domina.erp.ui.tema.Iconos;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.scene.Node;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.HBox;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * Botones unidos para elegir entre 2 y 4 opciones. Siempre hay una elegida.
 *
 * <pre>{@code
 * SegmentedControl<Magnitud> m = SegmentedControl.de(Magnitud.class);
 * m.setValor(Magnitud.MASA);
 * }</pre>
 */
public class SegmentedControl<E> implements Entrada<E> {

    private final HBox caja = new HBox();
    private final ToggleGroup grupo = new ToggleGroup();
    private final ObjectProperty<E> valor = new SimpleObjectProperty<>();
    private final Map<E, ToggleButton> botones = new LinkedHashMap<>();

    private SegmentedControl(List<E> opciones, Function<E, String> texto) {
        caja.getStyleClass().add("dm-segmentado");
        for (int i = 0; i < opciones.size(); i++) {
            E opcion = opciones.get(i);
            ToggleButton b = new ToggleButton(texto.apply(opcion));
            b.setToggleGroup(grupo);
            b.setUserData(opcion);
            b.getStyleClass().add("dm-segmentado__opcion");
            if (opcion instanceof Enum<?> e && Estados.presentacion(e).icono() != null) {
                b.setGraphic(Iconos.crear(Estados.presentacion(e).icono()));
            }
            if (opciones.size() > 1) {
                b.getStyleClass().add(i == 0 ? Styles.LEFT_PILL
                        : i == opciones.size() - 1 ? Styles.RIGHT_PILL : Styles.CENTER_PILL);
            }
            b.addEventFilter(MouseEvent.MOUSE_RELEASED, e -> {
                if (b.isSelected()) {
                    e.consume();
                }
            });
            botones.put(opcion, b);
            caja.getChildren().add(b);
        }
        grupo.selectedToggleProperty().addListener((o, a, b) -> {
            if (b == null && a != null) {
                grupo.selectToggle(a);
                return;
            }
            if (b != null) {
                @SuppressWarnings("unchecked")
                E elegido = (E) b.getUserData();
                valor.set(elegido);
            }
        });
        valor.addListener((o, a, b) -> {
            ToggleButton boton = botones.get(b);
            if (boton != null && !boton.isSelected()) {
                grupo.selectToggle(boton);
            }
        });
        if (!opciones.isEmpty()) {
            valor.set(opciones.get(0));
        }
    }

    public static <E extends Enum<E>> SegmentedControl<E> de(Class<E> tipo) {
        return new SegmentedControl<>(Arrays.asList(tipo.getEnumConstants()), e -> Estados.texto((Enum<?>) e));
    }

    public static <E> SegmentedControl<E> de(List<E> opciones, Function<E, String> texto) {
        return new SegmentedControl<>(opciones, texto);
    }

    public SegmentedControl<E> valor(E v) {
        setValor(v);
        return this;
    }

    @Override
    public ObjectProperty<E> valorProperty() {
        return valor;
    }

    @Override
    public void setError(boolean conError) {
        caja.pseudoClassStateChanged(ERROR, conError);
    }

    @Override
    public void setDeshabilitada(boolean deshabilitada) {
        caja.setDisable(deshabilitada);
    }

    @Override
    public void enfocar() {
        ToggleButton b = botones.get(valor.get());
        if (b != null) {
            b.requestFocus();
        }
    }

    @Override
    public Node nodo() {
        return caja;
    }
}
