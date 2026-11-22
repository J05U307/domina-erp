package com.domina.erp.ui.componentes.tabla.celdas;

import com.domina.erp.ui.componentes.basicos.Boton;
import com.domina.erp.ui.componentes.overlays.MenuAcciones;
import com.domina.erp.ui.componentes.tabla.AccionFila;
import com.domina.erp.ui.componentes.tabla.BotonesFila;
import com.domina.erp.ui.componentes.tabla.ContextoAccion;
import com.domina.erp.ui.componentes.tabla.TipoAccion;
import com.domina.erp.ui.tema.Iconos;
import com.domina.erp.ui.tema.Tokens;
import javafx.geometry.Pos;
import javafx.geometry.Side;
import javafx.scene.control.ContextMenu;
import javafx.scene.layout.HBox;

import java.util.function.Function;

/**
 * Columna "Acciones": hasta 2 botones de ícono (principal y contextual, con
 * tooltip) y "⋯" con el resto en un {@link MenuAcciones}. Los huecos se
 * mantienen aunque una fila no tenga alguna acción, para que los íconos
 * queden alineados entre filas.
 */
public class CeldaAcciones<T> extends CeldaBase<T> {

    /** Ancho de un botón de ícono + separación (px). */
    public static final double ANCHO_BOTON = 34;

    private final Function<T, BotonesFila<T>> calcular;
    private final ContextoAccion<T> contexto;
    private final Boton principal = Boton.icono(Iconos.EDITAR, "");
    private final Boton contextual = Boton.icono(Iconos.EDITAR, "");
    private final Boton mas = Boton.icono(Iconos.MAS_OPCIONES, "Más acciones");
    private final HBox caja = new HBox(Tokens.ESPACIO_XS);
    private ContextMenu menu;

    /**
     * @param conPrincipal  reserva el hueco del botón principal
     * @param conContextual reserva el hueco del botón contextual
     * @param conMenu       reserva el hueco de "⋯"
     */
    public CeldaAcciones(Function<T, BotonesFila<T>> calcular, ContextoAccion<T> contexto,
                         boolean conPrincipal, boolean conContextual, boolean conMenu) {
        this.calcular = calcular;
        this.contexto = contexto;
        getStyleClass().add("dm-celda--acciones");
        caja.setAlignment(Pos.CENTER_RIGHT);
        caja.getStyleClass().add("dm-celda__acciones");
        for (Boton b : new Boton[]{principal, contextual, mas}) {
            b.getStyleClass().add("dm-celda__boton");
            b.setFocusTraversable(false);
        }
        if (conPrincipal) {
            caja.getChildren().add(principal);
        }
        if (conContextual) {
            caja.getChildren().add(contextual);
        }
        if (conMenu) {
            caja.getChildren().add(mas);
        }
    }

    @Override
    protected void mostrar(T item) {
        BotonesFila<T> b = calcular.apply(item);
        configurar(principal, b.principal(), item);
        configurar(contextual, b.contextual(), item);
        boolean hayMenu = !b.menu().isEmpty();
        mas.setVisible(hayMenu);
        mas.setOnAction(e -> {
            if (menu != null) {
                menu.hide();
            }
            getTableView().getSelectionModel().select(getIndex());
            menu = MenuAcciones.crear(b.menu(), item, contexto);
            menu.show(mas, Side.BOTTOM, 0, 4);
        });
        soloGrafico();
        setGraphic(caja);
    }

    private void configurar(Boton boton, AccionFila<T> accion, T item) {
        if (accion == null) {
            boton.setVisible(false);
            boton.setOnAction(null);
            return;
        }
        boton.setVisible(true);
        boton.setGraphic(Iconos.crear(accion.icono(item), Tokens.ICONO_SM));
        String texto = accion.texto(item);
        boton.tooltip(texto);
        boton.setAccessibleText(texto);
        boton.setDisable(!accion.habilitadaPara(item));
        boton.getStyleClass().remove("dm-celda__boton--peligro");
        if (accion.tipo() == TipoAccion.PELIGRO) {
            boton.getStyleClass().add("dm-celda__boton--peligro");
        }
        boton.setOnAction(e -> {
            getTableView().getSelectionModel().select(getIndex());
            accion.ejecutar(item, contexto);
        });
    }

    /** Ancho fijo de la columna para esa cantidad de botones. */
    public static double anchoPara(int huecos) {
        return Math.max(56, huecos * ANCHO_BOTON + 24);
    }
}
