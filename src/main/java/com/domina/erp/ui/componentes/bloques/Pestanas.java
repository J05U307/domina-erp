package com.domina.erp.ui.componentes.bloques;

import com.domina.erp.ui.tema.Movimiento;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;

/**
 * Pestañas con el estilo de la app (subrayado del seleccionado). El
 * contenido entra con animación al cambiar.
 *
 * <p><b>Alto = el de la pestaña seleccionada.</b> El {@code TabPane} de
 * JavaFX mide el máximo de todas las pestañas y, como su área de contenido
 * no es "managed", no se entera cuando el contenido crece después (p. ej. al
 * llegar una carga en segundo plano): se quedaba con el alto de la pestaña
 * anterior y recortaba el resto. Aquí cada contenido va en una envoltura que
 * avisa al {@code TabPane} de cualquier cambio de tamaño, y el alto se
 * calcula solo con la pestaña visible (sin huecos ni recortes).</p>
 *
 * <pre>{@code
 * Pestanas p = new Pestanas();
 * p.agregar("Variantes", tablaVariantes);
 * p.agregar("Receta", editorReceta);
 * }</pre>
 */
public final class Pestanas extends TabPane {

    private boolean enLayout;

    public Pestanas() {
        getStyleClass().add("dm-pestanas");
        setTabClosingPolicy(TabClosingPolicy.UNAVAILABLE);
        getSelectionModel().selectedItemProperty().addListener((o, a, b) -> {
            requestLayout();
            if (b != null && b.getContent() != null) {
                Movimiento.entrar(b.getContent());
            }
        });
    }

    /** Agrega una pestaña; {@code tab.getContent()} es una envoltura de {@code contenido}. */
    public Tab agregar(String titulo, Node contenido) {
        Tab t = new Tab(titulo, new Envoltura(contenido));
        getTabs().add(t);
        return t;
    }

    public void seleccionar(Tab tab) {
        getSelectionModel().select(tab);
    }

    @Override
    protected double computePrefHeight(double ancho) {
        double alto = altoSeleccionada(false);
        return alto < 0 ? super.computePrefHeight(ancho) : alto;
    }

    @Override
    protected double computeMinHeight(double ancho) {
        double alto = altoSeleccionada(true);
        return alto < 0 ? super.computeMinHeight(ancho) : alto;
    }

    @Override
    protected void layoutChildren() {
        enLayout = true;
        try {
            super.layoutChildren();
        } finally {
            enLayout = false;
        }
    }

    /** Cabecera + área de la pestaña seleccionada; {@code -1} si aún no hay skin. */
    private double altoSeleccionada(boolean minimo) {
        Tab t = getSelectionModel().getSelectedItem();
        Node cabecera = lookup(".tab-header-area");
        if (t == null || t.getContent() == null || !(cabecera instanceof Region cab)
                || getSide() != javafx.geometry.Side.TOP) {
            return -1;
        }
        Parent area = t.getContent().getParent();
        double contenido;
        if (area instanceof Region r) {
            contenido = minimo ? r.minHeight(-1) : r.prefHeight(-1);
        } else {
            contenido = minimo ? t.getContent().minHeight(-1) : t.getContent().prefHeight(-1);
        }
        Insets in = getInsets();
        return snapSizeY(cab.prefHeight(-1)) + snapSizeY(contenido) + snapSpaceY(in.getTop())
                + snapSpaceY(in.getBottom());
    }

    /** Contenedor del contenido de una pestaña que propaga sus cambios de tamaño al {@code TabPane}. */
    private final class Envoltura extends StackPane {
        Envoltura(Node contenido) {
            super(contenido);
            getStyleClass().add("dm-pestanas__contenido");
        }

        @Override
        public void requestLayout() {
            super.requestLayout();
            if (!enLayout) {
                Pestanas.this.requestLayout();
            }
        }
    }
}
