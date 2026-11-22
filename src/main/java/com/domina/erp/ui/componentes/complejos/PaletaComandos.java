package com.domina.erp.ui.componentes.complejos;

import com.domina.erp.shared.session.SesionUsuario;
import com.domina.erp.ui.app.ContextoSpring;
import com.domina.erp.ui.app.RaizApp;
import com.domina.erp.ui.componentes.entradas.CampoBusqueda;
import com.domina.erp.ui.infra.Atajos;
import com.domina.erp.ui.infra.Comando;
import com.domina.erp.ui.infra.Navegador;
import com.domina.erp.ui.shell.PaginaMenu;
import com.domina.erp.ui.tema.Duraciones;
import com.domina.erp.ui.tema.Iconos;
import com.domina.erp.ui.tema.Tema;
import javafx.animation.FadeTransition;
import javafx.animation.Interpolator;
import javafx.animation.ParallelTransition;
import javafx.animation.ScaleTransition;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.util.Duration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Paleta de comandos (Ctrl+K, doc 12 · 09-3 tarea 2.4): velo + caja de 600 px
 * centrada arriba, con un {@link CampoBusqueda} y la lista de resultados.
 *
 * <p>Fuentes de comandos, en este orden: (1) "Ir a &lt;título&gt;" por cada
 * {@link PaginaMenu} visible para el rol de la sesión; (2) comandos que
 * registran las pantallas con {@link #registrar(Comando)} (estático, global
 * a la app: la pantalla debe llamar a {@link #quitarRegistrados()} al
 * ocultarse); (3) globales "Cambiar tema" y "Cerrar sesión".</p>
 *
 * <p>Teclado: ↑/↓ mueven (cíclico), Enter ejecuta, Esc o clic fuera cierra,
 * Ctrl+K también cierra. Mientras está abierta bloquea los atajos de página
 * ({@link Atajos#setBloqueado(boolean)}). El filtrado vive en
 * {@link LogicaPaleta}.</p>
 *
 * <p>Los atajos globales (Ctrl+K y Alt+←) se instalan con
 * {@link #instalarAtajosGlobales(Scene)}.</p>
 */
@Component
@Lazy
public class PaletaComandos {

    private static final Logger log = LoggerFactory.getLogger(PaletaComandos.class);
    private static final List<Comando> REGISTRADOS = new CopyOnWriteArrayList<>();
    private static final double ANCHO = 600;

    private final SesionUsuario sesion;
    private final Navegador navegador;
    private final RaizApp raiz;

    private final StackPane velo = new StackPane();
    private final VBox caja = new VBox();
    private final CampoBusqueda busqueda = new CampoBusqueda("Escribe un comando o página…").sinEspera();
    private final ListView<Comando> lista = new ListView<>();
    private final Label vacio = new Label("Sin resultados");
    private List<Comando> todos = List.of();
    private boolean abierta;
    private boolean construida;

    public PaletaComandos(SesionUsuario sesion, @Lazy Navegador navegador, @Lazy RaizApp raiz) {
        this.sesion = sesion;
        this.navegador = navegador;
        this.raiz = raiz;
    }

    /** Registra un comando de pantalla (ej. "Nuevo insumo"). Se puede llamar desde cualquier hilo. */
    public static void registrar(Comando comando) {
        if (comando != null) {
            REGISTRADOS.add(comando);
        }
    }

    /** Quita los comandos de pantalla (al ocultarse la pantalla que los registró). */
    public static void quitarRegistrados() {
        REGISTRADOS.clear();
    }

    /**
     * Instala los atajos globales en la escena: Ctrl+K abre la paleta solo si
     * hay shell ({@code paginaActual() != null}); Alt+← va atrás. Los beans
     * se resuelven al pulsar la tecla, así no se instancian antes del login.
     */
    public static void instalarAtajosGlobales(Scene escena) {
        Atajos atajos = Atajos.de(escena);
        atajos.registrarGlobal(Atajos.ctrl(KeyCode.K), () -> {
            if (ContextoSpring.bean(Navegador.class).paginaActual() != null) {
                ContextoSpring.bean(PaletaComandos.class).abrir();
            }
        });
        atajos.registrarGlobal(Atajos.alt(KeyCode.LEFT), () -> {
            Navegador nav = ContextoSpring.bean(Navegador.class);
            if (nav.paginaActual() != null) {
                nav.atras();
            }
        });
    }

    public boolean estaAbierta() {
        return abierta;
    }

    /** Abre la paleta con la búsqueda vacía. Hilo de UI. */
    public void abrir() {
        if (abierta) {
            return;
        }
        construir();
        abierta = true;
        todos = reunirComandos();
        busqueda.limpiar();
        refrescar("");

        StackPane capa = raiz.capaPaleta();
        capa.getChildren().setAll(velo);
        capa.setVisible(true);
        capa.setPickOnBounds(true);
        Atajos.de(raiz.escena()).setBloqueado(true);
        animarEntrada();
        Platform.runLater(() -> busqueda.control().requestFocus());
    }

    /** Cierra con fade; no hace nada si ya está cerrada. */
    public void cerrar() {
        cerrar(null);
    }

    private void cerrar(Runnable despues) {
        if (!abierta) {
            return;
        }
        abierta = false;
        Atajos.de(raiz.escena()).setBloqueado(false);
        Runnable fin = () -> {
            StackPane capa = raiz.capaPaleta();
            capa.getChildren().clear();
            capa.setVisible(false);
            capa.setPickOnBounds(false);
            if (despues != null) {
                despues.run();
            }
        };
        Duration d = Duraciones.rapida();
        if (d.equals(Duration.ZERO)) {
            fin.run();
            return;
        }
        FadeTransition f = new FadeTransition(d, velo);
        f.setToValue(0);
        f.setOnFinished(e -> fin.run());
        f.play();
    }

    private List<Comando> reunirComandos() {
        List<Comando> lista = new ArrayList<>();
        String rol = sesion.haySesion() ? sesion.getUsuario().rol() : null;
        for (PaginaMenu p : PaginaMenu.values()) {
            if (rol != null && p.visiblePara(rol)) {
                lista.add(new Comando("Ir a " + p.titulo(), p.modulo(), p.icono(), p.palabrasClave(),
                        () -> navegador.ir(p)));
            }
        }
        lista.addAll(REGISTRADOS);
        lista.add(new Comando("Cambiar tema", "Claro / oscuro", Iconos.LUNA,
                List.of("oscuro", "claro", "modo", "apariencia"), Tema::alternar));
        lista.add(new Comando("Cerrar sesión", "Salir de la cuenta", Iconos.SALIR,
                List.of("salir", "logout", "desconectar"), navegador::cerrarSesion));
        return lista;
    }

    private void refrescar(String texto) {
        List<Comando> resultado = LogicaPaleta.filtrar(todos, texto);
        lista.getItems().setAll(resultado);
        boolean hay = !resultado.isEmpty();
        vacio.setVisible(!hay);
        vacio.setManaged(!hay);
        lista.setVisible(hay);
        lista.setManaged(hay);
        if (hay) {
            lista.getSelectionModel().select(0);
            lista.scrollTo(0);
            double filas = Math.min(resultado.size(), 8);
            lista.setPrefHeight(filas * 46 + 8);
        }
    }

    private void ejecutarSeleccion() {
        Comando c = lista.getSelectionModel().getSelectedItem();
        if (c == null) {
            return;
        }
        cerrar(() -> {
            try {
                c.ejecutar().run();
            } catch (RuntimeException ex) {
                log.error("Falló el comando '{}'", c.titulo(), ex);
            }
        });
    }

    private void mover(int delta) {
        int n = lista.getItems().size();
        int i = LogicaPaleta.mover(lista.getSelectionModel().getSelectedIndex(), delta, n);
        if (i >= 0) {
            lista.getSelectionModel().select(i);
            lista.scrollTo(i);
        }
    }

    private void construir() {
        if (construida) {
            return;
        }
        construida = true;
        velo.getStyleClass().add("dm-paleta__velo");
        velo.setAlignment(Pos.TOP_CENTER);
        velo.setOnMouseClicked(e -> {
            if (e.getButton() == MouseButton.PRIMARY && e.getTarget() == velo) {
                cerrar();
            }
        });

        caja.getStyleClass().add("dm-paleta");
        caja.setMaxWidth(ANCHO);
        caja.setPrefWidth(ANCHO);
        caja.setMaxHeight(Region.USE_PREF_SIZE);
        StackPane.setMargin(caja, new Insets(88, 0, 0, 0));

        busqueda.control().getStyleClass().add("dm-paleta__campo");
        vacio.getStyleClass().add("dm-paleta__vacio");
        lista.getStyleClass().add("dm-paleta__lista");
        lista.setFocusTraversable(false);
        lista.setCellFactory(l -> new CeldaComando());
        lista.setOnMouseClicked(e -> {
            if (e.getButton() == MouseButton.PRIMARY && e.getClickCount() == 1
                    && lista.getSelectionModel().getSelectedItem() != null) {
                ejecutarSeleccion();
            }
        });
        Label ayuda = new Label("↑↓ navegar   ↵ ejecutar   Esc cerrar");
        ayuda.getStyleClass().add("dm-paleta__ayuda");

        caja.getChildren().addAll(busqueda.nodo(), lista, vacio, ayuda);
        velo.getChildren().setAll(caja);

        busqueda.control().textProperty().addListener((o, a, b) -> refrescar(b == null ? "" : b));
        caja.addEventFilter(KeyEvent.KEY_PRESSED, e -> {
            if (e.getCode() == KeyCode.ESCAPE) {
                cerrar();
                e.consume();
            } else if (e.getCode() == KeyCode.DOWN) {
                mover(1);
                e.consume();
            } else if (e.getCode() == KeyCode.UP) {
                mover(-1);
                e.consume();
            } else if (e.getCode() == KeyCode.ENTER) {
                ejecutarSeleccion();
                e.consume();
            } else if (e.getCode() == KeyCode.K && e.isShortcutDown()) {
                cerrar();
                e.consume();
            }
        });
    }

    private void animarEntrada() {
        Duration d = Duraciones.normal();
        velo.setOpacity(1);
        caja.setOpacity(1);
        caja.setScaleX(1);
        caja.setScaleY(1);
        if (d.equals(Duration.ZERO)) {
            return;
        }
        velo.setOpacity(0);
        caja.setScaleX(0.96);
        caja.setScaleY(0.96);
        FadeTransition fv = new FadeTransition(d, velo);
        fv.setToValue(1);
        ScaleTransition esc = new ScaleTransition(d, caja);
        esc.setToX(1);
        esc.setToY(1);
        ParallelTransition p = new ParallelTransition(fv, esc);
        p.setInterpolator(Interpolator.EASE_OUT);
        p.play();
    }

    /** Fila: ícono, título (+ subtítulo en gris). */
    private static final class CeldaComando extends ListCell<Comando> {
        @Override
        protected void updateItem(Comando c, boolean vacia) {
            super.updateItem(c, vacia);
            if (vacia || c == null) {
                setGraphic(null);
                setText(null);
                return;
            }
            Label titulo = new Label(c.titulo());
            titulo.getStyleClass().add("dm-paleta__titulo");
            Region relleno = new Region();
            HBox.setHgrow(relleno, Priority.ALWAYS);
            HBox fila = new HBox(12);
            fila.setAlignment(Pos.CENTER_LEFT);
            if (c.icono() != null) {
                fila.getChildren().add(Iconos.crear(c.icono()));
            }
            fila.getChildren().addAll(titulo, relleno);
            if (c.subtitulo() != null && !c.subtitulo().isBlank()) {
                Label sub = new Label(c.subtitulo());
                sub.getStyleClass().add("dm-paleta__subtitulo");
                fila.getChildren().add(sub);
            }
            setText(null);
            setGraphic(fila);
        }
    }
}
