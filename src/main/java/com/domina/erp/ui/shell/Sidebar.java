package com.domina.erp.ui.shell;

import com.domina.erp.ui.infra.Preferencias;
import com.domina.erp.ui.tema.Iconos;
import com.domina.erp.ui.tema.Movimiento;
import com.domina.erp.ui.tema.Tokens;
import javafx.beans.property.ReadOnlyBooleanProperty;
import javafx.beans.property.ReadOnlyBooleanWrapper;
import javafx.css.PseudoClass;
import javafx.geometry.Bounds;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ContentDisplay;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Tooltip;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Rectangle;
import javafx.util.Duration;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Barra lateral del shell (doc 12 · 07 §1, 09-3 tarea 2.3). Ocupa todo el
 * alto de la ventana; la {@link Topbar} queda a su derecha.
 *
 * <ul>
 *   <li>Arriba: logo + "Domina" (solo logo si está colapsada), del mismo alto
 *       que la topbar.</li>
 *   <li><b>Expandida</b>: Inicio suelto y un grupo-acordeón por módulo con
 *       las páginas visibles para el rol ({@link EstructuraMenu}).</li>
 *   <li><b>Colapsada</b> ({@link Tokens#ANCHO_SIDEBAR_COLAPSADO} px): Inicio
 *       y un ícono por módulo. Al pasar el mouse aparece un
 *       {@link GloboMenu} a la derecha con el nombre del módulo y sus
 *       páginas; el ícono del módulo de la página activa queda marcado.</li>
 *   <li>Ítem activo con pseudo-clase {@code :activo} y un único indicador
 *       lateral que se desliza ({@link Movimiento#deslizarY}).</li>
 *   <li>El botón para colapsar/expandir vive en la {@link Topbar} (y
 *       {@code Ctrl+B}); el estado se guarda en {@link Preferencias} y el
 *       ancho se anima con {@link Movimiento#anchura}.</li>
 *   <li>Abajo: indicador de caja ({@link #mostrarCaja}): punto verde + "Caja
 *       abierta desde 08:00", ámbar si es de otro día, gris si está cerrada;
 *       colapsada, solo el punto con tooltip. Pulsarlo lleva a Caja.</li>
 * </ul>
 *
 * <p>Sin {@link ControlGlobos} (p. ej. en pruebas) los íconos colapsados
 * usan un tooltip simple.</p>
 */
public final class Sidebar extends VBox {

    private static final PseudoClass ACTIVO = PseudoClass.getPseudoClass("activo");
    private static final PseudoClass COLAPSADA = PseudoClass.getPseudoClass("colapsada");
    private static final PseudoClass ABIERTO = PseudoClass.getPseudoClass("abierto");
    private static final double ANCHO_INDICADOR = 3;
    private static final PseudoClass CAJA_ABIERTA = PseudoClass.getPseudoClass("abierta");
    private static final PseudoClass CAJA_AVISO = PseudoClass.getPseudoClass("aviso");

    /** Estado del indicador de caja del pie: punto verde, ámbar (abierta desde otro día) o gris. */
    public enum EstadoIndicador { ABIERTA, AVISO, CERRADA }

    /**
     * Lo que muestra el indicador de caja: {@code texto} junto al punto (vista
     * expandida) y {@code tooltip} (vista colapsada: solo el punto).
     */
    public record IndicadorCaja(EstadoIndicador estado, String texto, String tooltip) {
    }

    private final Consumer<PaginaMenu> alElegir;
    private final Map<PaginaMenu, Button> items = new EnumMap<>(PaginaMenu.class);
    /** Ícono por módulo de la vista colapsada (incluye {@link PaginaMenu#GENERAL} = Inicio). */
    private final Map<String, Button> modulos = new LinkedHashMap<>();
    private final Map<String, List<PaginaMenu>> paginasModulo = new LinkedHashMap<>();
    private final List<Grupo> grupos = new ArrayList<>();
    private final Region indicador = new Region();
    private final VBox listaExpandida = new VBox(2);
    private final VBox listaColapsada = new VBox(4);
    private final CapaItems capa;
    private final Label nombre = new Label("Domina");
    private final Button estadoCaja = new Button();
    private final Region puntoCaja = new Region();
    private final Tooltip tooltipCaja = tooltip("");
    private IndicadorCaja indicadorCaja;
    private final ReadOnlyBooleanWrapper colapsada = new ReadOnlyBooleanWrapper();
    private ControlGlobos globos;
    private PaginaMenu activa;
    private boolean deslizando;

    public Sidebar(String rol, Consumer<PaginaMenu> alElegir) {
        this.alElegir = alElegir;
        getStyleClass().add("dm-sidebar");
        setFillWidth(true);

        // Marca (mismo alto que la topbar)
        HBox marca = new HBox(Tokens.ESPACIO_SM);
        marca.getStyleClass().add("dm-sidebar__marca");
        marca.setAlignment(Pos.CENTER_LEFT);
        marca.setMinHeight(Tokens.ALTO_TOPBAR);
        marca.setPrefHeight(Tokens.ALTO_TOPBAR);
        marca.setMaxHeight(Tokens.ALTO_TOPBAR);
        ImageView logo = logo();
        if (logo != null) {
            marca.getChildren().add(logo);
        }
        nombre.getStyleClass().add("dm-sidebar__nombre");
        nombre.setMinWidth(Region.USE_PREF_SIZE);
        marca.getChildren().add(nombre);

        // Vista expandida: Inicio + grupos acordeón
        listaExpandida.getStyleClass().addAll("dm-sidebar__lista", "dm-sidebar__lista--expandida");
        listaExpandida.setMinWidth(Tokens.ANCHO_SIDEBAR);
        listaExpandida.setMaxWidth(Tokens.ANCHO_SIDEBAR);
        // Vista colapsada: Inicio + un ícono por módulo
        listaColapsada.getStyleClass().addAll("dm-sidebar__lista", "dm-sidebar__lista--colapsada");
        listaColapsada.setAlignment(Pos.TOP_LEFT);

        if (PaginaMenu.INICIO.visiblePara(rol)) {
            listaExpandida.getChildren().add(crearItem(PaginaMenu.INICIO));
            listaColapsada.getChildren().add(crearModulo(PaginaMenu.GENERAL, List.of()));
            Region sep = new Region();
            sep.getStyleClass().add("dm-sidebar__separador");
            listaColapsada.getChildren().add(sep);
        }
        for (EstructuraMenu.Grupo g : EstructuraMenu.gruposPara(rol)) {
            Grupo grupo = new Grupo(g);
            grupos.add(grupo);
            listaExpandida.getChildren().add(grupo);
            listaColapsada.getChildren().add(crearModulo(g.modulo(), g.paginas()));
        }
        indicador.getStyleClass().add("dm-sidebar__indicador");
        indicador.setManaged(false);
        indicador.setVisible(false);
        capa = new CapaItems();

        ScrollPane scroll = new ScrollPane(capa);
        scroll.getStyleClass().add("dm-sidebar__scroll");
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        VBox.setVgrow(scroll, Priority.ALWAYS);
        // Al desplazar la lista, el globo quedaría desalineado.
        scroll.vvalueProperty().addListener((o, a, b) -> cerrarGlobo());

        // Pie: indicador de caja (oculto hasta que el Shell le pase un estado con mostrarCaja).
        puntoCaja.getStyleClass().add("dm-sidebar__caja-punto");
        puntoCaja.setMinSize(10, 10);
        puntoCaja.setMaxSize(10, 10);
        StackPane marcoPunto = new StackPane(puntoCaja);
        marcoPunto.setMinSize(Tokens.ICONO_MD, Tokens.ICONO_MD);
        estadoCaja.setGraphic(marcoPunto);
        estadoCaja.getStyleClass().addAll("dm-sidebar__item", "dm-sidebar__caja");
        estadoCaja.setMaxWidth(Double.MAX_VALUE);
        estadoCaja.setAlignment(Pos.CENTER_LEFT);
        estadoCaja.setGraphicTextGap(Tokens.ESPACIO_MD);
        estadoCaja.setMnemonicParsing(false);
        estadoCaja.setOnAction(e -> alElegir.accept(PaginaMenu.CAJA_APERTURA));
        estadoCaja.setTooltip(tooltipCaja);
        estadoCaja.setVisible(false);
        estadoCaja.setManaged(false);
        VBox pie = new VBox(Tokens.ESPACIO_XS, estadoCaja);
        pie.getStyleClass().add("dm-sidebar__pie");
        pie.visibleProperty().bind(estadoCaja.visibleProperty());
        pie.managedProperty().bind(estadoCaja.managedProperty());

        getChildren().addAll(marca, scroll, pie);

        Rectangle recorte = new Rectangle();
        recorte.widthProperty().bind(widthProperty());
        recorte.heightProperty().bind(heightProperty());
        setClip(recorte);

        aplicarColapso(Preferencias.get().isSidebarColapsado(), false);
    }

    /** Usa la capa flotante del shell para los globos de la vista colapsada. */
    public void usarGlobos(ControlGlobos control) {
        this.globos = control;
        modulos.values().forEach(b -> b.setTooltip(null));
    }

    /** Marca la página activa (ítem y módulo), desliza el indicador y cierra el globo. */
    public void marcarActiva(PaginaMenu pagina) {
        cerrarGlobo();
        if (activa != null) {
            Button previo = items.get(activa);
            if (previo != null) {
                previo.pseudoClassStateChanged(ACTIVO, false);
            }
            Button moduloPrevio = modulos.get(activa.modulo());
            if (moduloPrevio != null) {
                moduloPrevio.pseudoClassStateChanged(ACTIVO, false);
            }
        }
        activa = pagina;
        if (pagina == null) {
            indicador.setVisible(false);
            return;
        }
        Button item = items.get(pagina);
        if (item != null) {
            item.pseudoClassStateChanged(ACTIVO, true);
        }
        Button modulo = modulos.get(pagina.modulo());
        if (modulo != null) {
            modulo.pseudoClassStateChanged(ACTIVO, true);
        }
        for (Grupo g : grupos) {
            if (g.contiene(pagina) && !g.abierto) {
                g.abrir(true);
            }
        }
        moverIndicador(true);
    }

    /**
     * Muestra (o con {@code null} oculta) el indicador de caja del pie. Pulsarlo
     * lleva a {@link PaginaMenu#CAJA_APERTURA}. Lo alimenta el Shell solo para
     * los roles que pueden ver Caja.
     */
    public void mostrarCaja(IndicadorCaja indicador) {
        this.indicadorCaja = indicador;
        boolean hay = indicador != null;
        estadoCaja.setVisible(hay);
        estadoCaja.setManaged(hay);
        if (!hay) {
            return;
        }
        estadoCaja.setText(indicador.texto());
        estadoCaja.setAccessibleText(indicador.tooltip());
        tooltipCaja.setText(indicador.tooltip());
        puntoCaja.pseudoClassStateChanged(CAJA_ABIERTA, indicador.estado() == EstadoIndicador.ABIERTA);
        puntoCaja.pseudoClassStateChanged(CAJA_AVISO, indicador.estado() == EstadoIndicador.AVISO);
        estadoCaja.pseudoClassStateChanged(CAJA_AVISO, indicador.estado() == EstadoIndicador.AVISO);
    }

    /** Indicador de caja mostrado ahora ({@code null} = oculto). */
    public IndicadorCaja indicadorCaja() {
        return indicadorCaja;
    }

    public boolean estaColapsada() {
        return colapsada.get();
    }

    /** Colapsada/expandida (observable): la topbar cambia su ícono y tooltip. */
    public ReadOnlyBooleanProperty colapsadaProperty() {
        return colapsada.getReadOnlyProperty();
    }

    /** Alterna colapsada/expandida, con animación del ancho, y lo recuerda. */
    public void alternarColapso() {
        aplicarColapso(!colapsada.get(), true);
        Preferencias.get().setSidebarColapsado(colapsada.get());
    }

    // ------------------------------------------------------------ interno

    private void aplicarColapso(boolean valor, boolean animar) {
        cerrarGlobo();
        colapsada.set(valor);
        pseudoClassStateChanged(COLAPSADA, valor);
        double ancho = valor ? Tokens.ANCHO_SIDEBAR_COLAPSADO : Tokens.ANCHO_SIDEBAR;
        if (animar) {
            Movimiento.anchura(this, ancho);
        } else {
            setPrefWidth(ancho);
            setMinWidth(ancho);
        }
        setMaxWidth(Region.USE_PREF_SIZE);
        nombre.setVisible(!valor);
        listaExpandida.setVisible(!valor);
        listaExpandida.setManaged(!valor);
        listaColapsada.setVisible(valor);
        listaColapsada.setManaged(valor);
        estadoCaja.setContentDisplay(valor ? ContentDisplay.GRAPHIC_ONLY : ContentDisplay.LEFT);
        estadoCaja.pseudoClassStateChanged(COLAPSADA, valor);
        if (animar) {
            Movimiento.entrar(valor ? listaColapsada : listaExpandida);
        }
        moverIndicador(false);
    }

    /** Reubica el indicador en el ítem (o módulo) activo de la vista actual. */
    private void moverIndicador(boolean deslizar) {
        Button destino = itemIndicado();
        if (destino == null) {
            indicador.setVisible(false);
            return;
        }
        boolean primeraVez = !indicador.isVisible();
        capa.requestLayout();
        capa.layout();
        Double y = yDe(destino);
        if (y == null) {
            indicador.setVisible(false);
            return;
        }
        indicador.setVisible(true);
        if (primeraVez || !deslizar) {
            Movimiento.detener(indicador);
            deslizando = false;
            indicador.setTranslateY(y);
            return;
        }
        deslizando = true;
        Movimiento.deslizarY(indicador, y, () -> deslizando = false);
    }

    /** Botón que lleva el indicador: el ítem en la vista expandida, el módulo en la colapsada. */
    private Button itemIndicado() {
        if (activa == null) {
            return null;
        }
        return colapsada.get() ? modulos.get(activa.modulo()) : items.get(activa);
    }

    private Button crearItem(PaginaMenu pagina) {
        Button b = new Button(pagina.titulo(), Iconos.crear(pagina.icono(), Tokens.ICONO_MD));
        b.getStyleClass().add("dm-sidebar__item");
        b.setMaxWidth(Double.MAX_VALUE);
        b.setAlignment(Pos.CENTER_LEFT);
        b.setGraphicTextGap(Tokens.ESPACIO_MD);
        b.setMnemonicParsing(false);
        b.setOnAction(e -> alElegir.accept(pagina));
        items.put(pagina, b);
        return b;
    }

    /** Ícono de módulo de la vista colapsada: pulsar va a su primera página; hover abre el globo. */
    private Button crearModulo(String modulo, List<PaginaMenu> paginas) {
        boolean inicio = PaginaMenu.GENERAL.equals(modulo);
        String titulo = inicio ? PaginaMenu.INICIO.titulo() : modulo;
        Button b = new Button(null, Iconos.crear(EstructuraMenu.iconoModulo(modulo), Tokens.ICONO_MD));
        b.getStyleClass().addAll("dm-sidebar__item", "dm-sidebar__modulo");
        b.setContentDisplay(ContentDisplay.GRAPHIC_ONLY);
        b.setMnemonicParsing(false);
        b.setAccessibleText(titulo);
        b.setTooltip(tooltip(titulo));
        PaginaMenu destino = inicio ? PaginaMenu.INICIO : paginas.get(0);
        b.setOnAction(e -> {
            cerrarGlobo();
            alElegir.accept(destino);
        });
        b.setOnMouseEntered(e -> abrirGlobo(modulo, b));
        b.setOnMouseExited(e -> {
            if (globos != null) {
                globos.programarCierre();
            }
        });
        modulos.put(modulo, b);
        paginasModulo.put(modulo, paginas);
        return b;
    }

    private void abrirGlobo(String modulo, Button ancla) {
        if (globos == null || !colapsada.get()) {
            return;
        }
        boolean inicio = PaginaMenu.GENERAL.equals(modulo);
        String titulo = inicio ? PaginaMenu.INICIO.titulo() : modulo;
        GloboMenu globo = new GloboMenu(titulo, paginasModulo.getOrDefault(modulo, List.of()), activa,
                GloboMenu.Lado.DERECHA, p -> {
                    cerrarGlobo();
                    alElegir.accept(p);
                });
        globos.mostrar(ancla, globo);
    }

    private void cerrarGlobo() {
        if (globos != null && globos.estaAbierto() && isAncestroDe(globos.ancla())) {
            globos.cerrar();
        }
    }

    private boolean isAncestroDe(Node n) {
        for (Node p = n; p != null; p = p.getParent()) {
            if (p == this) {
                return true;
            }
        }
        return false;
    }

    /** Y del ítem en coordenadas de la capa, o {@code null} si no se ve (grupo cerrado). */
    private Double yDe(Button item) {
        for (Node n = item; n != null && n != capa; n = n.getParent()) {
            if (!n.isVisible() || !n.isManaged()) {
                return null;
            }
        }
        Bounds b = capa.sceneToLocal(item.localToScene(item.getBoundsInLocal()));
        return b == null ? null : b.getMinY();
    }

    private static Tooltip tooltip(String texto) {
        Tooltip t = new Tooltip(texto);
        t.setShowDelay(Duration.millis(300));
        return t;
    }

    private static ImageView logo() {
        InputStream in = Sidebar.class.getResourceAsStream("/ui/img/logo.png");
        if (in == null) {
            return null;
        }
        ImageView v = new ImageView(new Image(in));
        v.setFitHeight(28);
        v.setPreserveRatio(true);
        v.setSmooth(true);
        return v;
    }

    /** Contenedor de las dos vistas con el indicador lateral encima, que reubica tras cada layout. */
    private final class CapaItems extends StackPane {

        CapaItems() {
            getChildren().addAll(listaExpandida, listaColapsada, indicador);
            setAlignment(Pos.TOP_LEFT);
        }

        @Override
        protected void layoutChildren() {
            super.layoutChildren();
            Button item = itemIndicado();
            Double y = item == null ? null : yDe(item);
            if (y == null) {
                indicador.setVisible(false);
                return;
            }
            indicador.resizeRelocate(0, 0, ANCHO_INDICADOR, item.getHeight());
            indicador.setVisible(true);
            if (!deslizando) {
                indicador.setTranslateY(y);
            }
        }
    }

    /** Grupo-acordeón de un módulo: cabecera (título + chevron) e ítems. */
    private final class Grupo extends VBox {

        private final EstructuraMenu.Grupo datos;
        private final Button cabecera;
        private final VBox contenido = new VBox(2);
        private boolean abierto = true;

        Grupo(EstructuraMenu.Grupo datos) {
            this.datos = datos;
            getStyleClass().add("dm-sidebar__grupo");
            cabecera = new Button(datos.modulo().toUpperCase(), Iconos.crear(Iconos.CHEVRON_ABAJO, Tokens.ICONO_SM));
            cabecera.getStyleClass().add("dm-sidebar__grupo-titulo");
            cabecera.setContentDisplay(ContentDisplay.RIGHT);
            cabecera.setMaxWidth(Double.MAX_VALUE);
            cabecera.setAlignment(Pos.CENTER_LEFT);
            cabecera.setMnemonicParsing(false);
            cabecera.setOnAction(e -> abrir(!abierto));
            cabecera.pseudoClassStateChanged(ABIERTO, true);
            for (PaginaMenu p : datos.paginas()) {
                contenido.getChildren().add(crearItem(p));
            }
            getChildren().addAll(cabecera, contenido);
        }

        boolean contiene(PaginaMenu p) {
            return datos.paginas().contains(p);
        }

        void abrir(boolean valor) {
            abierto = valor;
            cabecera.pseudoClassStateChanged(ABIERTO, valor);
            boolean estabaOculto = !contenido.isVisible();
            contenido.setVisible(valor);
            contenido.setManaged(valor);
            if (valor && estabaOculto) {
                Movimiento.entrar(contenido);
            }
            capa.requestLayout();
        }
    }

    /** Solo para pruebas: si el ítem de la página existe en el sidebar. */
    boolean tieneItem(PaginaMenu pagina) {
        return items.containsKey(pagina);
    }

    /** Solo para pruebas: módulos de la vista colapsada, en orden ("General" = Inicio). */
    List<String> modulosColapsados() {
        return List.copyOf(modulos.keySet());
    }

    /** Solo para pruebas: si el ícono del módulo está marcado como activo. */
    boolean moduloActivo(String modulo) {
        Button b = modulos.get(modulo);
        return b != null && b.getPseudoClassStates().contains(ACTIVO);
    }

    /** Solo para pruebas: abre el globo del módulo como si el mouse entrara en su ícono. */
    void simularHover(String modulo) {
        Button b = modulos.get(modulo);
        if (b != null) {
            abrirGlobo(modulo, b);
        }
    }
}
