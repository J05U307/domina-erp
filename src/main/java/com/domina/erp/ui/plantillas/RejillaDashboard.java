package com.domina.erp.ui.plantillas;

import javafx.scene.Node;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;

import java.util.ArrayList;
import java.util.List;

/**
 * Rejilla responsiva de tarjetas del tablero: 1 a 3 columnas iguales según
 * el ancho ({@link CalculosDashboard#columnas}); las tarjetas anchas ocupan 2.
 */
final class RejillaDashboard extends GridPane {

    private final List<Node> nodos = new ArrayList<>();
    private final List<Integer> anchos = new ArrayList<>();
    private int columnasActuales = -1;

    RejillaDashboard() {
        setHgap(PantallaDashboard.HUECO);
        setVgap(PantallaDashboard.HUECO);
        getStyleClass().add("dm-tablero__rejilla");
        widthProperty().addListener((o, a, b) -> reubicar(false));
    }

    void agregar(Node nodo, int ancho) {
        nodos.add(nodo);
        anchos.add(ancho);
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
        List<CalculosDashboard.Celda> celdas = CalculosDashboard.ubicar(anchos, cols);
        for (int i = 0; i < nodos.size(); i++) {
            CalculosDashboard.Celda c = celdas.get(i);
            Node n = nodos.get(i);
            add(n, c.columna(), c.fila(), c.ancho(), 1);
            GridPane.setFillHeight(n, true);
        }
    }
}
