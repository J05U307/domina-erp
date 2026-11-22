package com.domina.erp.ui.componentes.bloques;

import com.domina.erp.ui.tema.Movimiento;
import javafx.scene.Node;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;

/**
 * Pestañas con el estilo de la app (subrayado del seleccionado). El
 * contenido entra con animación al cambiar.
 *
 * <pre>{@code
 * Pestanas p = new Pestanas();
 * p.agregar("Variantes", tablaVariantes);
 * p.agregar("Receta", editorReceta);
 * }</pre>
 */
public final class Pestanas extends TabPane {

    public Pestanas() {
        getStyleClass().add("dm-pestanas");
        setTabClosingPolicy(TabClosingPolicy.UNAVAILABLE);
        getSelectionModel().selectedItemProperty().addListener((o, a, b) -> {
            if (b != null && b.getContent() != null) {
                Movimiento.entrar(b.getContent());
            }
        });
    }

    public Tab agregar(String titulo, Node contenido) {
        Tab t = new Tab(titulo, contenido);
        getTabs().add(t);
        return t;
    }

    public void seleccionar(Tab tab) {
        getSelectionModel().select(tab);
    }
}
