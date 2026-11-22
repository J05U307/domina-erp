package com.domina.erp.ui.componentes.overlays;

import com.domina.erp.ui.componentes.basicos.Boton;
import com.domina.erp.ui.componentes.basicos.Tamano;
import com.domina.erp.ui.componentes.estados.EstadoError;
import com.domina.erp.ui.infra.Tarea;
import com.domina.erp.ui.infra.Tareas;
import com.domina.erp.ui.tema.Iconos;
import com.domina.erp.ui.tema.Tokens;
import javafx.animation.PauseTransition;
import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.geometry.Bounds;
import javafx.geometry.Dimension2D;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.ScrollPane;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.ScrollEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.shape.Rectangle;
import javafx.util.Duration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.concurrent.Callable;

/**
 * Vista previa de un PDF o una imagen sobre fondo oscuro neutro, con zoom
 * (−, %, +, Ajustar; {@code Ctrl}+rueda; {@code Ctrl +/−/0}), arrastre para
 * mover y, en PDF, navegación "1 / N" ({@code RePág/AvPág}). Las páginas se
 * renderizan en segundo plano a ~1.5× del zoom. La usa {@link VisorDocumento};
 * también se puede embeber.
 *
 * <pre>{@code
 * LienzoDocumento l = new LienzoDocumento();
 * l.cargar(() -> almacen.obtener(clave));
 * ...
 * l.liberar();   // al cerrar
 * }</pre>
 */
public final class LienzoDocumento extends StackPane {

    private static final Logger log = LoggerFactory.getLogger(LienzoDocumento.class);
    private static final double MARGEN = Tokens.ESPACIO_XL;

    private final ScrollPane scroll = new ScrollPane();
    private final StackPane marco = new StackPane();
    private final StackPane hoja = new StackPane();
    private final ImageView vista = new ImageView();
    private final HBox herramientas = new HBox(Tokens.ESPACIO_XS);
    private final HBox grupoPaginas = new HBox(Tokens.ESPACIO_XS);
    private final Label lblPagina = new Label();
    private final Label lblZoom = new Label();
    private final Boton anterior = herramienta(Iconos.FLECHA_IZQ, "Página anterior (RePág)");
    private final Boton siguiente = herramienta(Iconos.FLECHA_DER, "Página siguiente (AvPág)");
    private final Boton alejar = herramienta(Iconos.ZOOM_MENOS, "Alejar (Ctrl −)");
    private final Boton acercar = herramienta(Iconos.ZOOM_MAS, "Acercar (Ctrl +)");
    private final Boton ajustar = Boton.fantasma("Ajustar", Iconos.AJUSTAR).tamano(Tamano.SM);
    private final StackPane capaEstado = new StackPane();
    private final PauseTransition esperaRender = new PauseTransition(Duration.millis(140));
    private final ReadOnlyObjectWrapper<Path> archivo = new ReadOnlyObjectWrapper<>();

    private FuenteDocumento fuente;
    private Tarea<?> carga;
    private Tarea<?> render;
    private int pagina;
    private int paginaRenderizada = -1;
    private double escalaRenderizada;
    private double zoom = 1;
    private boolean ajustado = true;

    public LienzoDocumento() {
        getStyleClass().add("dm-visor__lienzo");
        setMinSize(0, 0);
        Rectangle recorte = new Rectangle();
        recorte.setArcWidth(20);
        recorte.setArcHeight(20);
        recorte.widthProperty().bind(widthProperty());
        recorte.heightProperty().bind(heightProperty());
        setClip(recorte);

        vista.setPreserveRatio(false);
        vista.setSmooth(true);
        hoja.getStyleClass().add("dm-visor__hoja");
        hoja.getChildren().add(vista);
        hoja.setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
        marco.getChildren().add(hoja);
        marco.setPadding(new Insets(MARGEN));
        marco.setAlignment(Pos.CENTER);
        marco.getStyleClass().add("dm-visor__marco");

        scroll.setContent(marco);
        scroll.getStyleClass().add("dm-visor__scroll");
        scroll.setPannable(true);
        scroll.setFitToWidth(false);
        scroll.setFitToHeight(false);
        scroll.viewportBoundsProperty().addListener((o, a, b) -> alCambiarVista(b));
        scroll.addEventFilter(ScrollEvent.SCROLL, this::alRodar);

        lblZoom.getStyleClass().add("dm-visor__zoom");
        lblZoom.setMinWidth(Region.USE_PREF_SIZE);
        lblPagina.getStyleClass().add("dm-visor__pagina");
        lblPagina.setMinWidth(Region.USE_PREF_SIZE);
        anterior.alPulsar(() -> irA(pagina - 1));
        siguiente.alPulsar(() -> irA(pagina + 1));
        alejar.alPulsar(() -> zoomManual(LogicaZoom.alejar(zoom)));
        acercar.alPulsar(() -> zoomManual(LogicaZoom.acercar(zoom)));
        ajustar.alPulsar(this::ajustar);
        ajustar.getStyleClass().add("dm-visor__herramienta");
        Region separador = new Region();
        separador.getStyleClass().add("dm-visor__separador");
        grupoPaginas.getChildren().addAll(anterior, lblPagina, siguiente, separador);
        grupoPaginas.setAlignment(Pos.CENTER);
        herramientas.getChildren().addAll(grupoPaginas, alejar, lblZoom, acercar, ajustar);
        herramientas.getStyleClass().add("dm-visor__herramientas");
        herramientas.setAlignment(Pos.CENTER);
        herramientas.setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
        StackPane.setAlignment(herramientas, Pos.BOTTOM_CENTER);
        StackPane.setMargin(herramientas, new Insets(0, 0, Tokens.ESPACIO_LG, 0));
        herramientas.setVisible(false);

        capaEstado.getStyleClass().add("dm-visor__estado");
        capaEstado.setVisible(false);

        getChildren().addAll(scroll, herramientas, capaEstado);
        esperaRender.setOnFinished(e -> renderizarSiHaceFalta());

        setFocusTraversable(true);
        addEventHandler(KeyEvent.KEY_PRESSED, this::alTeclear);
    }

    // ------------------------------------------------------------------ API

    /** Carga en segundo plano: {@code obtener} puede descargar (R2) o lanzar si no existe. */
    public void cargar(Callable<Path> obtener) {
        liberar();
        mostrarCargando();
        carga = Tareas.ejecutar(() -> {
            Path p = obtener.call();
            try {
                return new Abierto(p, FuenteDocumento.abrir(p), null);
            } catch (FuenteDocumento.FormatoNoSoportadoException ex) {
                return new Abierto(p, null, ex);   // se puede abrir con otra aplicación
            }
        }, a -> {
            if (a.fuente() == null) {
                mostrarError(a.error(), null);
            } else {
                mostrar(a.fuente());
            }
            archivo.set(a.ruta());
        }, error -> mostrarError(Tareas.desenvolver(error), () -> cargar(obtener)));
    }

    /** Muestra una fuente ya abierta (el lienzo pasa a ser su dueño y la cierra en {@link #liberar}). */
    public void mostrar(FuenteDocumento nueva) {
        cerrarFuente();
        this.fuente = nueva;
        pagina = 0;
        paginaRenderizada = -1;
        escalaRenderizada = 0;
        ajustado = true;
        capaEstado.setVisible(false);
        capaEstado.getChildren().clear();
        herramientas.setVisible(true);
        grupoPaginas.setVisible(nueva.esPdf() && nueva.paginas() > 1);
        grupoPaginas.setManaged(grupoPaginas.isVisible());
        if (!nueva.esPdf()) {
            vista.setImage(nueva instanceof FuenteDocumento.Imagen img ? img.renderizar(0, 1) : null);
            paginaRenderizada = 0;
            escalaRenderizada = Double.MAX_VALUE;
        } else {
            vista.setImage(null);
        }
        aplicarZoomAjustadoODirecto();
        actualizarControles();
        if (nueva.esPdf()) {
            renderizarSiHaceFalta();
        }
    }

    /** Cancela cargas y cierra el documento (llamar al cerrar el visor). */
    public void liberar() {
        if (carga != null) {
            carga.cancelar();
            carga = null;
        }
        if (render != null) {
            render.cancelar();
            render = null;
        }
        esperaRender.stop();
        cerrarFuente();
    }

    public ReadOnlyObjectProperty<Path> archivoProperty() {
        return archivo.getReadOnlyProperty();
    }

    /** Archivo local mostrado ({@code null} mientras carga o si falló). */
    public Path archivo() {
        return archivo.get();
    }

    public int pagina() {
        return pagina;
    }

    public int paginas() {
        return fuente == null ? 0 : fuente.paginas();
    }

    public double zoom() {
        return zoom;
    }

    public void irA(int indice) {
        if (fuente == null || indice < 0 || indice >= fuente.paginas() || indice == pagina) {
            return;
        }
        pagina = indice;
        if (ajustado) {
            zoom = zoomAjustado();
        }
        aplicarTamano();
        scroll.setVvalue(0);
        actualizarControles();
        renderizarSiHaceFalta();
    }

    public void setZoom(double valor) {
        zoomManual(valor);
    }

    /** Página entera a la vista. */
    public void ajustar() {
        ajustado = true;
        zoom = zoomAjustado();
        aplicarTamano();
        actualizarControles();
        programarRender();
    }

    // ------------------------------------------------------------------ interno

    private record Abierto(Path ruta, FuenteDocumento fuente, Exception error) {
    }

    private static Boton herramienta(org.kordamp.ikonli.Ikon icono, String ayuda) {
        Boton b = Boton.icono(icono, ayuda);
        b.getStyleClass().add("dm-visor__herramienta");
        b.setFocusTraversable(false);
        return b;
    }

    private void zoomManual(double valor) {
        if (fuente == null) {
            return;
        }
        ajustado = false;
        zoom = LogicaZoom.limitar(valor);
        aplicarTamano();
        actualizarControles();
        programarRender();
    }

    private void alRodar(ScrollEvent e) {
        if (!e.isControlDown() || fuente == null) {
            return;
        }
        e.consume();
        double antesW = marco.getWidth();
        double antesH = marco.getHeight();
        double h = scroll.getHvalue();
        double v = scroll.getVvalue();
        Bounds vp = scroll.getViewportBounds();
        javafx.geometry.Point2D enVista = scroll.sceneToLocal(e.getSceneX(), e.getSceneY());
        zoomManual(LogicaZoom.rueda(zoom, e.getDeltaY()));
        marco.applyCss();
        marco.layout();
        double despuesW = marco.prefWidth(-1);
        double despuesH = marco.prefHeight(-1);
        scroll.layout();
        scroll.setHvalue(LogicaZoom.mantenerPunto(h, antesW, despuesW, vp.getWidth(), enVista.getX()));
        scroll.setVvalue(LogicaZoom.mantenerPunto(v, antesH, despuesH, vp.getHeight(), enVista.getY()));
    }

    private void alTeclear(KeyEvent e) {
        if (fuente == null) {
            return;
        }
        boolean ctrl = e.isControlDown() || e.isShortcutDown();
        KeyCode k = e.getCode();
        if (ctrl && (k == KeyCode.PLUS || k == KeyCode.EQUALS || k == KeyCode.ADD)) {
            zoomManual(LogicaZoom.acercar(zoom));
        } else if (ctrl && (k == KeyCode.MINUS || k == KeyCode.SUBTRACT)) {
            zoomManual(LogicaZoom.alejar(zoom));
        } else if (ctrl && (k == KeyCode.DIGIT0 || k == KeyCode.NUMPAD0)) {
            ajustar();
        } else if (k == KeyCode.PAGE_DOWN) {
            irA(pagina + 1);
        } else if (k == KeyCode.PAGE_UP) {
            irA(pagina - 1);
        } else {
            return;
        }
        e.consume();
    }

    private void alCambiarVista(Bounds b) {
        marco.setMinSize(b.getWidth(), b.getHeight());
        if (ajustado && fuente != null) {
            zoom = zoomAjustado();
            aplicarTamano();
            actualizarControles();
            programarRender();
        }
    }

    private void aplicarZoomAjustadoODirecto() {
        zoom = zoomAjustado();
        aplicarTamano();
    }

    private double zoomAjustado() {
        if (fuente == null) {
            return 1;
        }
        Dimension2D base = fuente.tamanoBase(pagina);
        Bounds vp = scroll.getViewportBounds();
        double vw = vp.getWidth() > 0 ? vp.getWidth() : getWidth();
        double vh = vp.getHeight() > 0 ? vp.getHeight() : getHeight();
        // Se reserva abajo el alto de la barra flotante para que no tape la página.
        return LogicaZoom.ajustar(base.getWidth(), base.getHeight(), vw, vh - reservaInferior(), MARGEN,
                fuente.esPdf() ? LogicaZoom.TOPE_AJUSTE_PDF : LogicaZoom.TOPE_AJUSTE_IMAGEN);
    }

    private void aplicarTamano() {
        if (fuente == null) {
            return;
        }
        Dimension2D base = fuente.tamanoBase(pagina);
        vista.setFitWidth(Math.floor(base.getWidth() * zoom));
        vista.setFitHeight(Math.floor(base.getHeight() * zoom));
        // Espacio abajo para la barra flotante.
        marco.setPadding(new Insets(MARGEN, MARGEN, MARGEN + reservaInferior(), MARGEN));
    }

    /** Alto extra bajo la página para que la barra flotante no la tape. */
    private double reservaInferior() {
        return Math.ceil(herramientas.prefHeight(-1)) + Tokens.ESPACIO_SM;
    }

    private void actualizarControles() {
        lblZoom.setText(LogicaZoom.porcentaje(zoom));
        lblPagina.setText(LogicaZoom.pagina(pagina, paginas()));
        anterior.setDisable(pagina <= 0);
        siguiente.setDisable(pagina >= paginas() - 1);
        alejar.setDisable(zoom <= LogicaZoom.MINIMO + 1e-6);
        acercar.setDisable(zoom >= LogicaZoom.MAXIMO - 1e-6);
    }

    private void programarRender() {
        if (fuente != null && fuente.esPdf()) {
            esperaRender.playFromStart();
        }
    }

    private void renderizarSiHaceFalta() {
        if (fuente == null || !fuente.esPdf()) {
            return;
        }
        Dimension2D base = fuente.tamanoBase(pagina);
        double necesaria = LogicaZoom.escalaRender(zoom, base.getWidth(), base.getHeight());
        if (paginaRenderizada == pagina && !LogicaZoom.requiereRender(escalaRenderizada, necesaria)) {
            return;
        }
        if (render != null) {
            render.cancelar();
        }
        FuenteDocumento f = fuente;
        int p = pagina;
        if (paginaRenderizada != pagina) {
            vista.setImage(null);
        }
        render = Tareas.ejecutar(() -> f.renderizar(p, necesaria), img -> {
            if (f == fuente && p == pagina) {
                vista.setImage(img);
                paginaRenderizada = p;
                escalaRenderizada = necesaria;
            }
        }, error -> {
            log.warn("No se pudo renderizar la página {}", p + 1, error);
            if (f == fuente) {
                mostrarError(Tareas.desenvolver(error), this::renderizarSiHaceFalta);
            }
        });
    }

    private void mostrarCargando() {
        archivo.set(null);
        vista.setImage(null);
        herramientas.setVisible(false);
        ProgressIndicator pi = new ProgressIndicator();
        pi.getStyleClass().add("dm-visor__cargando");
        pi.setMaxSize(48, 48);
        Label txt = new Label("Cargando documento…");
        txt.getStyleClass().add("dm-visor__texto");
        javafx.scene.layout.VBox caja = new javafx.scene.layout.VBox(Tokens.ESPACIO_MD, pi, txt);
        caja.setAlignment(Pos.CENTER);
        capaEstado.getChildren().setAll(caja);
        capaEstado.setVisible(true);
    }

    private void mostrarError(Throwable error, Runnable reintentar) {
        cerrarFuente();
        vista.setImage(null);
        herramientas.setVisible(false);
        String mensaje;
        Runnable accion = reintentar;
        if (error instanceof NoSuchFileException || error instanceof com.domina.erp.shared.archivos.ArchivoNoEncontradoException) {
            mensaje = "No se encontró el archivo. Puede que se haya movido o eliminado.";
        } else if (error instanceof FuenteDocumento.FormatoNoSoportadoException) {
            mensaje = error.getMessage() + " Prueba con «Abrir con…».";
            accion = null;
        } else {
            mensaje = error.getMessage() == null ? "No se pudo abrir el documento." : error.getMessage();
        }
        EstadoError e = new EstadoError(mensaje, accion);
        e.getStyleClass().add("dm-visor__error");
        e.setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
        capaEstado.getChildren().setAll(e);
        capaEstado.setVisible(true);
    }

    private void cerrarFuente() {
        if (fuente != null) {
            FuenteDocumento f = fuente;
            fuente = null;
            Tareas.ejecutar(() -> {
                f.close();
                return null;
            }, r -> { }, e -> { });
        }
    }
}
