package com.domina.erp.ui.shell;

import com.domina.erp.ui.componentes.estados.EstadoVacio;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.layout.StackPane;

/**
 * Página de relleno para las entradas del menú que aún no tienen pantalla
 * (no hay bean {@code @Pantalla} para ellas). No es un bean: el
 * {@code Navegador} la crea con {@code new} y la cachea por sesión.
 */
public final class PaginaProximamente implements PantallaModulo {

    static final String TITULO = "Esta sección estará disponible pronto";

    private final PaginaMenu pagina;
    private StackPane vista;

    public PaginaProximamente(PaginaMenu pagina) {
        this.pagina = pagina;
    }

    @Override
    public PaginaMenu pagina() {
        return pagina;
    }

    @Override
    public Node vista() {
        if (vista == null) {
            EstadoVacio vacio = EstadoVacio.sinDatos(pagina.icono(), TITULO,
                    "«" + pagina.titulo() + "» se habilitará en una próxima etapa del sistema.", null);
            vista = new StackPane(vacio);
            vista.setAlignment(Pos.CENTER);
            vista.getStyleClass().add("dm-pagina-proximamente");
        }
        return vista;
    }
}
