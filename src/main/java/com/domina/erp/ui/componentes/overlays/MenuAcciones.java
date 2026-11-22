package com.domina.erp.ui.componentes.overlays;

import com.domina.erp.ui.componentes.tabla.AccionFila;
import com.domina.erp.ui.componentes.tabla.ContextoAccion;
import com.domina.erp.ui.componentes.tabla.ResolutorAcciones;
import com.domina.erp.ui.componentes.tabla.TipoAccion;
import com.domina.erp.ui.tema.Iconos;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.MenuItem;
import javafx.scene.control.SeparatorMenuItem;

import java.util.List;

/**
 * Menú "⋯" / clic derecho a partir de una lista de {@link AccionFila}. Las
 * acciones de peligro van al final, separadas y en rojo.
 *
 * <pre>{@code
 * MenuAcciones.crear(acciones, fila, contexto).show(boton, Side.BOTTOM, 0, 0);
 * }</pre>
 */
public final class MenuAcciones {

    private MenuAcciones() {
    }

    public static <T> ContextMenu crear(List<AccionFila<T>> acciones, T item, ContextoAccion<T> contexto) {
        ContextMenu menu = new ContextMenu();
        menu.getStyleClass().add("dm-menu-acciones");
        boolean separado = false;
        for (AccionFila<T> a : ResolutorAcciones.ordenMenu(acciones)) {
            if (a.tipo() == TipoAccion.PELIGRO && !separado && !menu.getItems().isEmpty()) {
                menu.getItems().add(new SeparatorMenuItem());
                separado = true;
            }
            MenuItem mi = new MenuItem(a.texto(item), Iconos.crear(a.icono(item)));
            if (a.tipo() == TipoAccion.PELIGRO) {
                mi.getStyleClass().add("dm-menu-item--peligro");
            }
            mi.setDisable(!a.habilitadaPara(item));
            mi.setOnAction(e -> a.ejecutar(item, contexto));
            menu.getItems().add(mi);
        }
        return menu;
    }
}
