package com.domina.erp.ui.componentes.overlays;

import com.domina.erp.ui.app.RaizApp;
import com.domina.erp.ui.componentes.basicos.Boton;
import com.domina.erp.ui.infra.Hilos;
import com.domina.erp.ui.tema.Duraciones;
import com.domina.erp.ui.tema.Iconos;
import com.domina.erp.ui.tema.Tokens;
import javafx.animation.FadeTransition;
import javafx.animation.Interpolator;
import javafx.animation.ParallelTransition;
import javafx.animation.ScaleTransition;
import javafx.animation.TranslateTransition;
import javafx.event.EventHandler;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextArea;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.util.Duration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Base común de {@link Modal} y {@link Drawer}: cabecera (título, subtítulo y
 * X), cuerpo con scroll, pie fijo, velo, animación, foco y cierre.
 *
 * <p>Cada overlay abierto es un hijo propio de {@code RaizApp.capaModal()}
 * (velo + caja), de modo que se pueden apilar. Los métodos públicos pueden
 * llamarse desde cualquier hilo.</p>
 *
 * @param <S> tipo concreto, para el encadenamiento fluido
 */
public abstract class OverlayBase<S extends OverlayBase<S>> {

    private static final Logger log = LoggerFactory.getLogger(OverlayBase.class);

    private String titulo;
    private String subtitulo;
    private Node insignia;
    private final List<Node> accionesExtra = new ArrayList<>();
    private EventHandler<? super KeyEvent> filtroTeclas;
    private Label lblTitulo;
    private Label lblSubtitulo;
    private Node contenido;
    private final List<Node> pie = new ArrayList<>();
    private double ancho;
    private boolean persistente;
    private Runnable alCerrar;
    private Consumer<Runnable> antesDeCerrar;
    private Runnable focoInicial;

    private final StackPane raiz = new StackPane();
    private VBox caja;
    private boolean abierto;
    private boolean cerrando;

    // Estado manejado por PilaOverlays.
    Node focoPrevio;
    Node ultimoFoco;

    protected OverlayBase(String titulo, double anchoPorDefecto) {
        this.titulo = titulo;
        this.ancho = anchoPorDefecto;
    }

    /** {@code true} si se ancla a la derecha a alto completo. */
    abstract boolean esDrawer();

    @SuppressWarnings("unchecked")
    private S self() {
        return (S) this;
    }

    // -------------------------------------------------------- configuración

    public S subtitulo(String texto) {
        this.subtitulo = texto;
        return self();
    }

    public S contenido(Node nodo) {
        this.contenido = nodo;
        return self();
    }

    /** Nodo junto al título (p. ej. un {@code Badge} de estado). */
    public S insignia(Node nodo) {
        this.insignia = nodo;
        return self();
    }

    /** Botones en la cabecera, a la izquierda de la X (p. ej. flechas anterior/siguiente). */
    public S accionesEnCabecera(Node... nodos) {
        accionesExtra.clear();
        accionesExtra.addAll(List.of(nodos));
        return self();
    }

    /**
     * Filtro de teclado del overlay: recibe las teclas pulsadas con el foco dentro de él antes que
     * sus controles (p. ej. ← / → para pasar de registro). Si las consume, no llegan a los controles.
     */
    public S filtroTeclas(EventHandler<? super KeyEvent> filtro) {
        this.filtroTeclas = filtro;
        return self();
    }

    /** Cambia título y subtítulo con el overlay abierto (p. ej. al pasar al registro siguiente). */
    public void cambiarCabecera(String nuevoTitulo, String nuevoSubtitulo) {
        Hilos.enUi(() -> {
            this.titulo = nuevoTitulo;
            this.subtitulo = nuevoSubtitulo;
            if (lblTitulo != null) {
                lblTitulo.setText(nuevoTitulo);
            }
            if (caja != null) {
                caja.setAccessibleText(nuevoTitulo);
            }
            if (lblSubtitulo != null) {
                boolean hay = nuevoSubtitulo != null && !nuevoSubtitulo.isBlank();
                lblSubtitulo.setText(hay ? nuevoSubtitulo : "");
                lblSubtitulo.setVisible(hay);
                lblSubtitulo.setManaged(hay);
            }
        });
    }

    /** Botones del pie (alineados a la derecha, en el orden dado). */
    public S pie(Node... botones) {
        pie.clear();
        pie.addAll(List.of(botones));
        return self();
    }

    public S ancho(double valor) {
        this.ancho = valor;
        return self();
    }

    /** No se cierra con Esc ni con clic en el velo (sí con la X o por código). */
    public S persistente() {
        this.persistente = true;
        return self();
    }

    /** Se ejecuta una vez, cuando el overlay se cierra (por cualquier vía). */
    public S alCerrar(Runnable accion) {
        this.alCerrar = accion;
        return self();
    }

    /**
     * Intercepta los cierres del usuario (X, Esc, velo). Recibe un
     * {@code Runnable} que cierra de verdad; si no se invoca, el overlay
     * sigue abierto. {@link #cerrar()} no pasa por aquí.
     */
    public S antesDeCerrar(Consumer<Runnable> confirmarCierre) {
        this.antesDeCerrar = confirmarCierre;
        return self();
    }

    /** Nodo que recibe el foco al abrir (por defecto el primer control del cuerpo). */
    public S focoInicial(Node nodo) {
        this.focoInicial = nodo::requestFocus;
        return self();
    }

    /** Acción de foco al abrir (p. ej. {@code formulario::enfocarPrimero}). */
    public S focoInicial(Runnable accion) {
        this.focoInicial = accion;
        return self();
    }

    // -------------------------------------------------------------- estado

    /**
     * ¿Hay algún modal, drawer o confirmación abierto? Lo usa {@code Atajos}
     * para no disparar atajos de página detrás de un overlay. Solo hilo de UI.
     */
    public static boolean hayAbiertos() {
        return PilaOverlays.hayAbiertos();
    }

    public boolean estaAbierto() {
        return abierto && !cerrando;
    }

    /**
     * {@code true}: la caja ocupa casi toda la ventana (márgenes XXL) y el
     * contenido va sin ScrollPane, creciendo a todo el alto (lo usa
     * {@link VisorDocumento}). Por defecto, la caja mide su contenido.
     */
    boolean pantallaCompleta() {
        return false;
    }

    /** Botones extra en la cabecera, a la izquierda de la X (p. ej. "Abrir con…"). */
    List<Node> accionesCabecera() {
        return accionesExtra;
    }

    /** Pie vacío = sin barra inferior. */
    protected List<Node> nodosPie() {
        return pie;
    }

    // ----------------------------------------------------- abrir / cerrar

    public S abrir() {
        Hilos.enUi(() -> {
            if (abierto) {
                return;
            }
            RaizApp app = RaizApp.actual();
            if (app == null || app.escena() == null) {
                log.warn("Overlay '{}' no se abre: la aplicación no está iniciada", titulo);
                return;
            }
            construir();
            abierto = true;
            PilaOverlays.empujar(this, app);
            animarEntrada();
        });
        return self();
    }

    /** Cierra sin consultar {@code antesDeCerrar}. */
    public void cerrar() {
        Hilos.enUi(() -> {
            RaizApp app = RaizApp.actual();
            if (!abierto || cerrando || app == null) {
                return;
            }
            cerrando = true;
            PilaOverlays.sacar(this, app);
            raiz.setMouseTransparent(true);
            animarSalida(() -> app.capaModal().getChildren().remove(raiz));
            if (alCerrar != null) {
                alCerrar.run();
            }
        });
    }

    /** Cierre iniciado por el usuario: respeta {@code antesDeCerrar}. */
    void solicitarCierre() {
        if (!estaAbierto()) {
            return;
        }
        if (antesDeCerrar != null) {
            antesDeCerrar.accept(this::cerrar);
        } else {
            cerrar();
        }
    }

    boolean esPersistente() {
        return persistente;
    }

    StackPane raiz() {
        return raiz;
    }

    // ------------------------------------------------------------- foco

    void enfocarInicial() {
        if (focoInicial != null) {
            focoInicial.run();
            return;
        }
        Node cuerpo = caja.getProperties().get("dm-cuerpo") instanceof Node n ? n : caja;
        List<Node> candidatos = PilaOverlays.enfocables(cuerpo);
        if (!candidatos.isEmpty()) {
            candidatos.get(0).requestFocus();
            return;
        }
        List<Node> todos = PilaOverlays.enfocables(raiz);
        // Último: el botón principal del pie suele ser el último; la X es la primera.
        (todos.size() > 1 ? todos.get(todos.size() - 1) : raiz).requestFocus();
    }

    void devolverFoco() {
        if (ultimoFoco != null && ultimoFoco.getScene() != null && PilaOverlays.contiene(raiz, ultimoFoco)
                && !ultimoFoco.isDisabled() && ultimoFoco.isVisible()) {
            ultimoFoco.requestFocus();
        } else {
            enfocarInicial();
        }
    }

    // ------------------------------------------------------ construcción

    private void construir() {
        raiz.getStyleClass().add("dm-overlay");
        raiz.setFocusTraversable(true);

        Region velo = new Region();
        velo.getStyleClass().add("dm-overlay__velo");
        velo.setOnMouseClicked(e -> {
            if (!persistente) {
                solicitarCierre();
            }
        });

        // El modal mide lo que pide su contenido (no se estira hasta la altura
        // de la ventana); solo se limita al alto disponible y entonces hace scroll.
        if (pantallaCompleta()) {
            construirPantallaCompleta(velo);
            return;
        }
        caja = esDrawer() ? new VBox() : new VBox() {
            @Override
            protected double computeMaxHeight(double ancho) {
                double limite = raiz.getHeight() - 2 * Tokens.ESPACIO_XXL;
                double pref = prefHeight(ancho);
                return limite > 0 ? Math.min(pref, limite) : pref;
            }
        };
        caja.getStyleClass().addAll("dm-overlay__caja", esDrawer() ? "dm-drawer" : "dm-modal");
        caja.setAccessibleText(titulo);
        caja.setMinWidth(0);
        if (esDrawer()) {
            caja.setPrefWidth(ancho);
            caja.setMinWidth(Math.min(ancho, 320));
            caja.setMaxWidth(ancho);
            caja.setMaxHeight(Double.MAX_VALUE);
            StackPane.setAlignment(caja, Pos.CENTER_RIGHT);
        } else {
            caja.setPrefWidth(ancho);
            caja.setMaxWidth(ancho);
            StackPane.setAlignment(caja, Pos.CENTER);
            StackPane.setMargin(caja, new Insets(0, Tokens.ESPACIO_LG, 0, Tokens.ESPACIO_LG));
        }

        caja.getChildren().add(construirCabecera());

        VBox envoltura = new VBox();
        envoltura.getStyleClass().add("dm-overlay__contenido");
        if (contenido != null) {
            envoltura.getChildren().add(contenido);
        }
        // Alto preferido = el del contenido medido con el ancho real del cuerpo: el ScrollPane
        // lo calcula sin ancho (-1) y un texto que envuelve en varias líneas queda corto y
        // aparece una barra de scroll aunque todo quepa.
        ScrollPane scroll = new ScrollPane(envoltura) {
            @Override
            protected double computePrefHeight(double anchoDado) {
                double w = anchoDado > 0 ? anchoDado : getWidth();
                if (w <= 0) {
                    return super.computePrefHeight(anchoDado);
                }
                Insets in = getInsets();
                double util = Math.max(0, w - in.getLeft() - in.getRight());
                return snapSizeY(envoltura.prefHeight(util)) + snapSpaceY(in.getTop()) + snapSpaceY(in.getBottom());
            }
        };
        scroll.widthProperty().addListener((o, antes, ahora) -> {
            if (Math.abs(antes.doubleValue() - ahora.doubleValue()) > 0.5) {
                scroll.requestLayout();
            }
        });
        scroll.getStyleClass().add("dm-overlay__scroll");
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setMinHeight(0);
        VBox.setVgrow(scroll, Priority.ALWAYS);
        caja.getProperties().put("dm-cuerpo", envoltura);
        caja.getChildren().add(scroll);

        if (!pie.isEmpty()) {
            HBox barra = new HBox(Tokens.ESPACIO_SM);
            barra.getStyleClass().add("dm-overlay__pie");
            barra.setAlignment(Pos.CENTER_RIGHT);
            barra.getChildren().addAll(pie);
            caja.getChildren().add(barra);
        }

        // Enter activa el botón enfocado (JavaFX solo lo hace con Espacio).
        caja.addEventHandler(KeyEvent.KEY_PRESSED, e -> {
            if (e.getCode() == KeyCode.ENTER && !e.isConsumed() && !e.isControlDown()
                    && raiz.getScene() != null && raiz.getScene().getFocusOwner() instanceof Button b
                    && !(b.getParent() instanceof TextArea)) {
                e.consume();
                b.fire();
            }
        });

        if (filtroTeclas != null) {
            caja.addEventFilter(KeyEvent.KEY_PRESSED, filtroTeclas);
        }
        raiz.getChildren().addAll(velo, caja);
    }

    private void construirPantallaCompleta(Region velo) {
        double margen = Tokens.ESPACIO_XXL;
        caja = new VBox();
        caja.getStyleClass().addAll("dm-overlay__caja", "dm-modal", "dm-modal--completo");
        caja.setAccessibleText(titulo);
        caja.setMinSize(0, 0);
        caja.prefWidthProperty().bind(raiz.widthProperty().subtract(2 * margen));
        caja.prefHeightProperty().bind(raiz.heightProperty().subtract(2 * margen));
        caja.setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
        StackPane.setAlignment(caja, Pos.CENTER);
        caja.getChildren().add(construirCabecera());
        VBox envoltura = new VBox();
        envoltura.getStyleClass().addAll("dm-overlay__contenido", "dm-overlay__contenido--completo");
        if (contenido != null) {
            envoltura.getChildren().add(contenido);
            VBox.setVgrow(contenido, Priority.ALWAYS);
        }
        VBox.setVgrow(envoltura, Priority.ALWAYS);
        caja.getProperties().put("dm-cuerpo", envoltura);
        caja.getChildren().add(envoltura);
        raiz.getChildren().addAll(velo, caja);
    }

    private Node construirCabecera() {
        VBox textos = new VBox(2);
        lblTitulo = new Label(titulo);
        lblTitulo.getStyleClass().addAll("texto-subtitulo", "dm-overlay__titulo");
        lblTitulo.setWrapText(true);
        if (insignia != null) {
            HBox filaTitulo = new HBox(Tokens.ESPACIO_SM, lblTitulo, insignia);
            filaTitulo.setAlignment(Pos.CENTER_LEFT);
            lblTitulo.setMinWidth(Region.USE_PREF_SIZE);
            textos.getChildren().add(filaTitulo);
        } else {
            textos.getChildren().add(lblTitulo);
        }
        if (subtitulo != null && !subtitulo.isBlank()) {
            lblSubtitulo = new Label(subtitulo);
            lblSubtitulo.getStyleClass().addAll("texto-muted", "dm-overlay__subtitulo");
            lblSubtitulo.setWrapText(true);
            textos.getChildren().add(lblSubtitulo);
        }
        HBox.setHgrow(textos, Priority.ALWAYS);
        textos.setMaxWidth(Double.MAX_VALUE);

        Boton cerrarX = Boton.icono(Iconos.CERRAR, "Cerrar");
        cerrarX.setFocusTraversable(false);
        cerrarX.setOnAction(e -> solicitarCierre());

        HBox cabecera = new HBox(Tokens.ESPACIO_MD, textos);
        List<Node> extra = accionesCabecera();
        if (!extra.isEmpty()) {
            HBox acciones = new HBox(Tokens.ESPACIO_SM);
            acciones.getStyleClass().add("dm-overlay__acciones-cabecera");
            acciones.setAlignment(Pos.CENTER_RIGHT);
            acciones.getChildren().addAll(extra);
            cabecera.getChildren().add(acciones);
        }
        cabecera.getChildren().add(cerrarX);
        cabecera.getStyleClass().add("dm-overlay__cabecera");
        cabecera.setAlignment(extra.isEmpty() ? Pos.TOP_LEFT : Pos.CENTER_LEFT);
        return cabecera;
    }

    // ------------------------------------------------------- animaciones

    private void animarEntrada() {
        Node velo = raiz.getChildren().get(0);
        Duration d = Duraciones.lenta();
        if (d.equals(Duration.ZERO)) {
            return;
        }
        velo.setOpacity(0);
        FadeTransition fadeVelo = new FadeTransition(d, velo);
        fadeVelo.setToValue(1);
        ParallelTransition p;
        if (esDrawer()) {
            caja.setTranslateX(ancho);
            TranslateTransition desliza = new TranslateTransition(d, caja);
            desliza.setToX(0);
            p = new ParallelTransition(fadeVelo, desliza);
        } else {
            caja.setOpacity(0);
            caja.setScaleX(0.95);
            caja.setScaleY(0.95);
            FadeTransition fade = new FadeTransition(d, caja);
            fade.setToValue(1);
            ScaleTransition escala = new ScaleTransition(d, caja);
            escala.setToX(1);
            escala.setToY(1);
            p = new ParallelTransition(fadeVelo, fade, escala);
        }
        p.setInterpolator(Interpolator.EASE_OUT);
        p.play();
    }

    private void animarSalida(Runnable alTerminar) {
        Node velo = raiz.getChildren().get(0);
        Duration d = Duraciones.rapida();
        if (d.equals(Duration.ZERO)) {
            alTerminar.run();
            return;
        }
        FadeTransition fadeVelo = new FadeTransition(d, velo);
        fadeVelo.setToValue(0);
        ParallelTransition p;
        if (esDrawer()) {
            TranslateTransition desliza = new TranslateTransition(d, caja);
            desliza.setToX(ancho);
            p = new ParallelTransition(fadeVelo, desliza);
        } else {
            FadeTransition fade = new FadeTransition(d, caja);
            fade.setToValue(0);
            ScaleTransition escala = new ScaleTransition(d, caja);
            escala.setToX(0.97);
            escala.setToY(0.97);
            p = new ParallelTransition(fadeVelo, fade, escala);
        }
        p.setInterpolator(Interpolator.EASE_IN);
        p.setOnFinished(e -> alTerminar.run());
        p.play();
    }
}
