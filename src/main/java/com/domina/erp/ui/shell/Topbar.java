package com.domina.erp.ui.shell;

import com.domina.erp.ui.componentes.basicos.Boton;
import com.domina.erp.ui.tema.Iconos;
import com.domina.erp.ui.tema.Movimiento;
import com.domina.erp.ui.tema.Tema;
import com.domina.erp.ui.tema.Tokens;
import javafx.beans.value.ChangeListener;
import javafx.beans.value.WeakChangeListener;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;

/**
 * Barra superior del shell (doc 12 · 07 §1). Va a la derecha del
 * {@link Sidebar} (que ocupa todo el alto), sobre el área de contenido.
 *
 * <p>A la izquierda, el botón para colapsar/expandir el menú lateral
 * ({@code Ctrl+B}); a la derecha el botón tipo campo "Buscar… Ctrl+K" (abre la
 * paleta), sol/luna ({@link Tema#alternar()} con {@link Movimiento#cruzarTema})
 * y el {@link MenuUsuario}. El breadcrumb ya no vive aquí: va arriba del
 * contenido ({@link Migas}).</p>
 */
public final class Topbar extends HBox {

    private final Boton menuLateral;
    private final ChangeListener<Tema.Modo> alCambiarTema;

    public Topbar(Runnable abrirPaleta, Runnable alternarMenu, MenuUsuario menuUsuario) {
        getStyleClass().add("dm-topbar");
        setAlignment(Pos.CENTER_LEFT);
        setSpacing(Tokens.ESPACIO_SM);
        setMinHeight(Tokens.ALTO_TOPBAR);
        setPrefHeight(Tokens.ALTO_TOPBAR);
        setMaxHeight(Tokens.ALTO_TOPBAR);

        menuLateral = Boton.icono(Iconos.MENU_LATERAL, "Colapsar menú");
        menuLateral.getStyleClass().add("dm-topbar__menu-lateral");
        menuLateral.atajo("Ctrl+B");
        menuLateral.alPulsar(alternarMenu);

        Region espacio = new Region();
        HBox.setHgrow(espacio, Priority.ALWAYS);

        Button buscar = new Button();
        buscar.getStyleClass().add("dm-topbar__buscar");
        Label textoBuscar = new Label("Buscar…");
        textoBuscar.getStyleClass().add("dm-topbar__buscar-texto");
        Region hueco = new Region();
        HBox.setHgrow(hueco, Priority.ALWAYS);
        Label tecla = new Label("Ctrl+K");
        tecla.getStyleClass().add("dm-topbar__tecla");
        HBox contenidoBuscar = new HBox(Tokens.ESPACIO_SM, Iconos.crear(Iconos.BUSCAR, Tokens.ICONO_SM),
                textoBuscar, hueco, tecla);
        contenidoBuscar.setAlignment(Pos.CENTER_LEFT);
        buscar.setGraphic(contenidoBuscar);
        buscar.setAccessibleText("Buscar páginas y acciones (Ctrl+K)");
        buscar.setFocusTraversable(true);
        buscar.setOnAction(e -> abrirPaleta.run());

        Boton tema = Boton.icono(iconoTema(), "Cambiar tema");
        tema.getStyleClass().add("dm-topbar__tema");
        tema.alPulsar(() -> {
            if (getScene() != null) {
                Movimiento.cruzarTema(getScene(), Tema::alternar);
            } else {
                Tema.alternar();
            }
        });
        alCambiarTema = (o, a, b) -> tema.setGraphic(Iconos.crear(iconoTema(), Tokens.ICONO_SM));
        // Débil: el modo es estático y el shell se descarta al cerrar sesión.
        Tema.modoProperty().addListener(new WeakChangeListener<>(alCambiarTema));

        Region division = new Region();
        division.getStyleClass().add("dm-topbar__division");

        getChildren().addAll(menuLateral, espacio, buscar, tema, division, menuUsuario);
    }

    /** Ajusta el tooltip del botón del menú lateral al estado del sidebar. */
    public void mostrarColapso(boolean colapsada) {
        String texto = colapsada ? "Expandir menú" : "Colapsar menú";
        menuLateral.tooltip(texto);
        menuLateral.setAccessibleText(texto);
    }

    private static org.kordamp.ikonli.Ikon iconoTema() {
        return Tema.modo() == Tema.Modo.OSCURO ? Iconos.SOL : Iconos.LUNA;
    }
}
