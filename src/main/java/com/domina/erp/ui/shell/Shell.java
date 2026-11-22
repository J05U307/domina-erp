package com.domina.erp.ui.shell;

import com.domina.erp.seguridad.controller.UsuarioController;
import com.domina.erp.seguridad.dto.UsuarioSesionResponse;
import com.domina.erp.ui.componentes.complejos.PaletaComandos;
import com.domina.erp.ui.infra.Navegador;
import com.domina.erp.ui.tema.Movimiento;
import com.domina.erp.ui.tema.Tokens;
import javafx.beans.value.ChangeListener;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.StackPane;
import org.springframework.context.ApplicationContext;

/**
 * Marco de la app tras el login (doc 12 · 07 §1): {@link Sidebar} a la
 * izquierda, {@link Topbar} arriba y el área de contenido ({@code StackPane}
 * con padding XL y fondo {@code -dm-fondo}). Lo crea el {@link Navegador} en
 * {@code abrirShell()} y se descarta al cerrar sesión; no es un bean.
 *
 * <p>Sidebar y breadcrumb siguen a {@link Navegador#paginaActualProperty()}.</p>
 */
public final class Shell extends BorderPane {

    private final Sidebar sidebar;
    private final Topbar topbar;
    private final StackPane contenido = new StackPane();
    private final ChangeListener<PaginaMenu> alCambiarPagina;
    private final Navegador navegador;

    public Shell(UsuarioSesionResponse usuario, Navegador navegador, ApplicationContext ctx) {
        this.navegador = navegador;
        getStyleClass().add("dm-shell");

        Runnable cambiarPassword = ModalCambiarPassword.disponiblePara(usuario.rol())
                ? () -> ModalCambiarPassword.abrir(ctx.getBean(UsuarioController.class), usuario.id())
                : null;
        MenuUsuario menu = new MenuUsuario(usuario, cambiarPassword, navegador::cerrarSesion);

        sidebar = new Sidebar(usuario.rol(), navegador::ir);
        topbar = new Topbar(() -> ctx.getBean(PaletaComandos.class).abrir(), menu);

        contenido.getStyleClass().add("dm-shell__contenido");
        contenido.setPadding(new Insets(Tokens.ESPACIO_XL));

        setLeft(sidebar);
        setTop(topbar);
        setCenter(contenido);

        alCambiarPagina = (o, antes, ahora) -> {
            if (ahora != null) {
                sidebar.marcarActiva(ahora);
                topbar.mostrarPagina(ahora);
            }
        };
        navegador.paginaActualProperty().addListener(alCambiarPagina);
        // Al salir de la escena (cerrar sesión), dejar de escuchar al Navegador.
        sceneProperty().addListener((o, antes, ahora) -> {
            if (ahora == null) {
                navegador.paginaActualProperty().removeListener(alCambiarPagina);
            }
        });
    }

    /** Reemplaza la página visible; entra con fade + sube 8 px (doc 03 §4). */
    public void mostrarPagina(Node vista) {
        contenido.getChildren().forEach(Movimiento::detener);
        contenido.getChildren().setAll(vista);
        Movimiento.entrar(vista);
    }

    public Sidebar sidebar() {
        return sidebar;
    }

    public Topbar topbar() {
        return topbar;
    }

    Navegador navegador() {
        return navegador;
    }
}
