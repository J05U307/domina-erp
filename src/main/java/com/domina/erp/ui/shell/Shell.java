package com.domina.erp.ui.shell;

import com.domina.erp.caja.dto.EstadoCajaResponse;
import com.domina.erp.seguridad.controller.UsuarioController;
import com.domina.erp.seguridad.dto.UsuarioSesionResponse;
import com.domina.erp.ui.componentes.complejos.PaletaComandos;
import com.domina.erp.ui.infra.Atajos;
import com.domina.erp.ui.infra.Navegador;
import com.domina.erp.ui.modulos.caja.EstadoCajaObservable;
import com.domina.erp.ui.modulos.caja.LogicaCaja;
import com.domina.erp.ui.tema.Movimiento;
import com.domina.erp.ui.tema.Tokens;
import javafx.beans.value.ChangeListener;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import org.springframework.context.ApplicationContext;

import java.time.LocalDate;
import java.util.function.Consumer;

/**
 * Marco de la app tras el login (doc 12 · 07 §1). Lo crea el
 * {@link Navegador} en {@code abrirShell()} y se descarta al cerrar sesión;
 * no es un bean.
 *
 * <pre>
 * ┌────────┬──────────────────────────────────────────┐
 * │        │ Topbar: [≡]            [Buscar] [☾] [👤] │
 * │Sidebar ├──────────────────────────────────────────┤
 * │ (todo  │  ⌂ Inventario ▾ › Insumos   (Migas)      │
 * │ el     │  ┌ página ─────────────────────────────┐ │
 * │ alto)  │  │                                     │ │
 * └────────┴──────────────────────────────────────────┘
 * </pre>
 *
 * <p>Es un {@link StackPane}: debajo el marco ({@code BorderPane} con el
 * sidebar a la izquierda y, al centro, topbar + contenido) y encima una capa
 * flotante transparente al mouse donde {@link ControlGlobos} pone los globos
 * del sidebar colapsado y del breadcrumb. Sidebar y breadcrumb siguen a
 * {@link Navegador#paginaActualProperty()}. {@code Ctrl+B} colapsa/expande el
 * menú.</p>
 */
public final class Shell extends StackPane {

    private final Sidebar sidebar;
    private final Topbar topbar;
    private final Migas migas;
    private final StackPane contenido = new StackPane();
    private final ControlGlobos globos;
    private final ChangeListener<PaginaMenu> alCambiarPagina;
    private final Navegador navegador;

    public Shell(UsuarioSesionResponse usuario, Navegador navegador, ApplicationContext ctx) {
        this(usuario, navegador, navegador::ir, () -> ctx.getBean(PaletaComandos.class).abrir(),
                ModalCambiarPassword.disponiblePara(usuario.rol())
                        ? () -> ModalCambiarPassword.abrir(ctx.getBean(UsuarioController.class), usuario.id())
                        : null);
        if (PaginaMenu.CAJA_APERTURA.visiblePara(usuario.rol())) {
            conectarCaja(ctx.getBean(EstadoCajaObservable.class));
        }
    }

    /** Constructor con las acciones ya resueltas (lo usan las pruebas sin Spring). */
    Shell(UsuarioSesionResponse usuario, Navegador navegador, Consumer<PaginaMenu> ir, Runnable abrirPaleta,
          Runnable cambiarPassword) {
        this.navegador = navegador;
        getStyleClass().add("dm-shell");

        MenuUsuario menu = new MenuUsuario(usuario, cambiarPassword,
                navegador == null ? () -> { } : navegador::cerrarSesion);

        Pane capaFlotante = new Pane();
        capaFlotante.getStyleClass().add("dm-shell__flotante");
        globos = new ControlGlobos(capaFlotante);

        sidebar = new Sidebar(usuario.rol(), ir);
        sidebar.usarGlobos(globos);
        topbar = new Topbar(abrirPaleta, sidebar::alternarColapso, menu);
        topbar.mostrarColapso(sidebar.estaColapsada());
        sidebar.colapsadaProperty().addListener((o, a, b) -> topbar.mostrarColapso(b));
        migas = new Migas(usuario.rol(), ir);
        migas.usarGlobos(globos);

        contenido.getStyleClass().add("dm-shell__pagina");
        VBox.setVgrow(contenido, Priority.ALWAYS);
        VBox area = new VBox(Tokens.ESPACIO_LG, migas, contenido);
        area.getStyleClass().add("dm-shell__contenido");
        area.setPadding(new Insets(Tokens.ESPACIO_LG, Tokens.ESPACIO_XL, Tokens.ESPACIO_XL, Tokens.ESPACIO_XL));

        VBox derecha = new VBox(topbar, area);
        VBox.setVgrow(area, Priority.ALWAYS);
        BorderPane marco = new BorderPane();
        marco.getStyleClass().add("dm-shell__marco");
        marco.setLeft(sidebar);
        marco.setCenter(derecha);

        getChildren().addAll(marco, capaFlotante);

        alCambiarPagina = (o, antes, ahora) -> mostrarUbicacion(ahora);
        if (navegador != null) {
            navegador.paginaActualProperty().addListener(alCambiarPagina);
        }
        sceneProperty().addListener((o, antes, ahora) -> {
            if (ahora == null) {
                // Al salir de la escena (cerrar sesión), dejar de escuchar al Navegador.
                if (navegador != null) {
                    navegador.paginaActualProperty().removeListener(alCambiarPagina);
                }
                globos.cerrar();
            } else {
                Atajos.de(ahora).registrarGlobal(Atajos.ctrl(KeyCode.B), () -> {
                    if (sidebar.getScene() != null) {
                        sidebar.alternarColapso();
                    }
                });
            }
        });
    }

    /**
     * El indicador de caja del sidebar sigue al {@link EstadoCajaObservable}
     * (consulta inicial ahora; luego lo actualizan Caja e Inicio al publicar).
     * Deja de escucharlo al salir de la escena (cerrar sesión).
     */
    void conectarCaja(EstadoCajaObservable observable) {
        ChangeListener<EstadoCajaResponse> alCambiar =
                (o, antes, ahora) -> sidebar.mostrarCaja(LogicaCaja.indicador(ahora, LocalDate.now()));
        observable.estadoProperty().addListener(alCambiar);
        sceneProperty().addListener((o, antes, ahora) -> {
            if (ahora == null && antes != null) {
                observable.estadoProperty().removeListener(alCambiar);
            }
        });
        observable.limpiar();
        observable.refrescar();
    }

    /** Reemplaza la página visible; entra con fade + sube 8 px (doc 03 §4). */
    public void mostrarPagina(Node vista) {
        contenido.getChildren().forEach(Movimiento::detener);
        contenido.getChildren().setAll(vista);
        Movimiento.entrar(vista);
    }

    /** Sidebar y breadcrumb muestran la página (lo llama el listener del Navegador). */
    void mostrarUbicacion(PaginaMenu pagina) {
        if (pagina != null) {
            sidebar.marcarActiva(pagina);
            migas.mostrar(pagina);
        }
    }

    public Sidebar sidebar() {
        return sidebar;
    }

    public Topbar topbar() {
        return topbar;
    }

    public Migas migas() {
        return migas;
    }

    ControlGlobos globos() {
        return globos;
    }

    Navegador navegador() {
        return navegador;
    }
}
