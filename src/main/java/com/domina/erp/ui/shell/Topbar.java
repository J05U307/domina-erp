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
 * Barra superior del shell (doc 12 · 07 §1): breadcrumb
 * ("Inventario › Insumos") a la izquierda; a la derecha el botón tipo campo
 * "Buscar… Ctrl+K" (abre la paleta), sol/luna ({@link Tema#alternar()} con
 * {@link Movimiento#cruzarTema}) y el {@link MenuUsuario}.
 */
public final class Topbar extends HBox {

    private final Label modulo = new Label();
    private final Label separador = new Label("›");
    private final Label titulo = new Label();
    private final HBox migas;
    private final ChangeListener<Tema.Modo> alCambiarTema;

    public Topbar(Runnable abrirPaleta, MenuUsuario menuUsuario) {
        getStyleClass().add("dm-topbar");
        setAlignment(Pos.CENTER_LEFT);
        setSpacing(Tokens.ESPACIO_MD);
        setMinHeight(Tokens.ALTO_TOPBAR);
        setPrefHeight(Tokens.ALTO_TOPBAR);

        modulo.getStyleClass().add("dm-topbar__modulo");
        separador.getStyleClass().add("dm-topbar__separador");
        titulo.getStyleClass().add("dm-topbar__titulo");
        migas = new HBox(Tokens.ESPACIO_SM, modulo, separador, titulo);
        migas.setAlignment(Pos.CENTER_LEFT);
        migas.getStyleClass().add("dm-topbar__migas");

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

        getChildren().addAll(migas, espacio, buscar, tema, menuUsuario);
    }

    /** Actualiza el breadcrumb ("Inicio" va solo). */
    public void mostrarPagina(PaginaMenu pagina) {
        boolean conModulo = pagina != null && !PaginaMenu.GENERAL.equals(pagina.modulo());
        modulo.setText(conModulo ? pagina.modulo() : "");
        modulo.setVisible(conModulo);
        modulo.setManaged(conModulo);
        separador.setVisible(conModulo);
        separador.setManaged(conModulo);
        titulo.setText(pagina == null ? "" : pagina.titulo());
        migas.setAccessibleText(EstructuraMenu.migas(pagina));
        Movimiento.entrar(migas);
    }

    private static org.kordamp.ikonli.Ikon iconoTema() {
        return Tema.modo() == Tema.Modo.OSCURO ? Iconos.SOL : Iconos.LUNA;
    }
}
