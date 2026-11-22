package com.domina.erp.ui.plantillas;

import javafx.scene.Node;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntUnaryOperator;

/**
 * Rejilla responsiva de tarjetas del tablero: 1 a 3 columnas iguales según
 * el ancho ({@link CalculosDashboard#columnas}); las tarjetas anchas ocupan 2.
 */
final class RejillaDashboard extends GridPane {

    private final List<Node> nodos = new ArrayList<>();
    private final List<IntUnaryOperator> anchos = new ArrayList<>();
    private int columnasActuales = -1;

    RejillaDashboard() {
        setHgap(PantallaDashboard.HUECO);
        setVgap(PantallaDashboard.HUECO);
        getStyleClass().add("dm-tablero__rejilla");
        widthProperty().addListener((o, a, b) -> reubicar(false));
    }

    void agregar(Node nodo, int ancho) {
        agregar(nodo, columnas -> ancho);
    }

    /** Tarjeta cuyo ancho depende de las columnas actuales (p. ej. 2 de 3, pero 1 de 2). */
    void agregar(Node nodo, IntUnaryOperator anchoSegunColumnas) {
        nodos.add(nodo);
        anchos.add(anchoSegunColumnas);
        // Una tarjeta oculta (managed=false) no debe dejar un hueco: se reubica sin ella.
        nodo.managedProperty().addListener((o, a, b) -> reubicar(true));
        reubicar(true);
    }

    private void reubicar(boolean forzar) {
        int cols = CalculosDashboard.columnas(getWidth() <= 0 ? 1200 : getWidth());
        if (!forzar && cols == columnasActuales) {
            return;
        }
        columnasActuales = cols;
        getChildren().clear();
        getColumnConstraints().clear();
        for (int i = 0; i < cols; i++) {
            ColumnConstraints cc = new ColumnConstraints();
            cc.setPercentWidth(100.0 / cols);
            cc.setHgrow(Priority.ALWAYS);
            cc.setFillWidth(true);
            getColumnConstraints().add(cc);
        }
        List<Node> visibles = new ArrayList<>();
        List<Integer> anchosVisibles = new ArrayList<>();
        for (int i = 0; i < nodos.size(); i++) {
            if (nodos.get(i).isManaged()) {
                visibles.add(nodos.get(i));
                anchosVisibles.add(anchos.get(i).applyAsInt(cols));
            }
        }
        List<CalculosDashboard.Celda> celdas = CalculosDashboard.ubicar(anchosVisibles, cols);
        for (int i = 0; i < visibles.size(); i++) {
            CalculosDashboard.Celda c = celdas.get(i);
            Node n = visibles.get(i);
            add(n, c.columna(), c.fila(), c.ancho(), 1);
            GridPane.setFillHeight(n, true);
        }
        // Las ocultas quedan fuera de la rejilla pero siguen en la escena (para volver a mostrarse).
        for (Node n : nodos) {
            if (!n.isManaged()) {
                add(n, 0, 0);
            }
        }
    }
}
