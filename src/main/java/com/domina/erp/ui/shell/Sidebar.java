package com.domina.erp.ui.shell;

import com.domina.erp.ui.infra.Preferencias;
import com.domina.erp.ui.tema.Iconos;
import com.domina.erp.ui.tema.Movimiento;
import com.domina.erp.ui.tema.Tokens;
import javafx.css.PseudoClass;
import javafx.geometry.Bounds;
import javafx.geometry.Pos;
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
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Barra lateral del shell (doc 12 · 07 §1, 09-3 tarea 2.3).
 *
 * <ul>
 *   <li>Arriba: logo + "Domina" (solo logo si está colapsada).</li>
 *   <li>Inicio suelto; luego un grupo-acordeón por módulo con las páginas
 *       visibles para el rol ({@link EstructuraMenu}).</li>
 *   <li>Ítem activo con pseudo-clase {@code :activo} y un único indicador
 *       lateral que se desliza ({@link Movimiento#deslizarY}).</li>
 *   <li>Abajo: estado de caja (oculto hasta la etapa 9) y "Colapsar".
 *       Colapsada mide {@link Tokens#ANCHO_SIDEBAR_COLAPSADO} px, solo íconos
 *       con tooltip y los grupos se ven como separadores. El estado se guarda
 *       en {@link Preferencias}.</li>
 * </ul>
 */
public final class Sidebar extends VBox {

    private static final PseudoClass ACTIVO = PseudoClass.getPseudoClass("activo");
    private static final PseudoClass COLAPSADA = PseudoClass.getPseudoClass("colapsada");
    private static final PseudoClass ABIERTO = PseudoClass.getPseudoClass("abierto");
    private static final double ANCHO_INDICADOR = 3;

    private final Consumer<PaginaMenu> alElegir;
    private final Map<PaginaMenu, Button> items = new EnumMap<>(PaginaMenu.class);
    private final List<Grupo> grupos = new ArrayList<>();
    private final Region indicador = new Region();
    private final CapaItems capa;
    private final Label nombre = new Label("Domina");
    private final Button colapsar = new Button();
    private final HBox estadoCaja = new HBox();
    private PaginaMenu activa;
    private boolean colapsada;
    private boolean deslizando;

    public Sidebar(String rol, Consumer<PaginaMenu> alElegir) {
        this.alElegir = alElegir;
        getStyleClass().add("dm-sidebar");
        setFillWidth(true);

        // Marca
        HBox marca = new HBox(Tokens.ESPACIO_SM);
        marca.getStyleClass().add("dm-sidebar__marca");
        marca.setAlignment(Pos.CENTER_LEFT);
        ImageView logo = logo();
        if (logo != null) {
            marca.getChildren().add(logo);
        }
        nombre.getStyleClass().add("dm-sidebar__nombre");
        marca.getChildren().add(nombre);

        // Ítems
        VBox lista = new VBox(2);
        lista.getStyleClass().add("dm-sidebar__lista");
        if (PaginaMenu.INICIO.visiblePara(rol)) {
            lista.getChildren().add(crearItem(PaginaMenu.INICIO));
        }
        for (EstructuraMenu.Grupo g : EstructuraMenu.gruposPara(rol)) {
            Grupo grupo = new Grupo(g);
            grupos.add(grupo);
            lista.getChildren().add(grupo);
        }
        indicador.getStyleClass().add("dm-sidebar__indicador");
        indicador.setManaged(false);
        indicador.setVisible(false);
        capa = new CapaItems(lista);

        ScrollPane scroll = new ScrollPane(capa);
        scroll.getStyleClass().add("dm-sidebar__scroll");
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        VBox.setVgrow(scroll, Priority.ALWAYS);

        // Pie
        // ETAPA 9: indicador "Caja abierta" (punto verde) para el cajero.
        estadoCaja.getStyleClass().add("dm-sidebar__caja");
        estadoCaja.setVisible(false);
        estadoCaja.setManaged(false);

        colapsar.getStyleClass().add("dm-sidebar__colapsar");
        colapsar.setMaxWidth(Double.MAX_VALUE);
        colapsar.setAlignment(Pos.CENTER_LEFT);
        colapsar.setOnAction(e -> alternarColapso());
        VBox pie = new VBox(Tokens.ESPACIO_XS, estadoCaja, colapsar);
        pie.getStyleClass().add("dm-sidebar__pie");

        getChildren().addAll(marca, scroll, pie);

        Rectangle recorte = new Rectangle();
        recorte.widthProperty().bind(widthProperty());
        recorte.heightProperty().bind(heightProperty());
        setClip(recorte);

        aplicarColapso(Preferencias.get().isSidebarColapsado(), false);
    }

    /** Marca la página activa y desliza el indicador hasta ella. */
    public void marcarActiva(PaginaMenu pagina) {
        if (activa != null && items.containsKey(activa)) {
            items.get(activa).pseudoClassStateChanged(ACTIVO, false);
        }
        activa = pagina;
        Button item = pagina == null ? null : items.get(pagina);
        if (item == null) {
            indicador.setVisible(false);
            return;
        }
        item.pseudoClassStateChanged(ACTIVO, true);
        for (Grupo g : grupos) {
            if (g.contiene(pagina) && !g.abierto) {
                g.abrir(true);
            }
        }
        boolean primeraVez = !indicador.isVisible();
        capa.requestLayout();
        capa.layout();
        Double y = yDe(item);
        if (y == null) {
            indicador.setVisible(false);
            return;
        }
        indicador.setVisible(true);
        if (primeraVez) {
            Movimiento.detener(indicador);
            indicador.setTranslateY(y);
            return;
        }
        deslizando = true;
        Movimiento.deslizarY(indicador, y, () -> deslizando = false);
    }

    public boolean estaColapsada() {
        return colapsada;
    }

    /** Alterna colapsada/expandida, con animación del ancho, y lo recuerda. */
    public void alternarColapso() {
        aplicarColapso(!colapsada, true);
        Preferencias.get().setSidebarColapsado(colapsada);
    }

    // ------------------------------------------------------------ interno

    private void aplicarColapso(boolean valor, boolean animar) {
        colapsada = valor;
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
        nombre.setManaged(!valor);
        ContentDisplay modo = valor ? ContentDisplay.GRAPHIC_ONLY : ContentDisplay.LEFT;
        items.forEach((p, b) -> {
            b.setContentDisplay(modo);
            b.setTooltip(valor ? tooltip(p.titulo()) : null);
        });
        grupos.forEach(g -> g.colapsar(valor));
        colapsar.setText(valor ? "" : "Colapsar");
        colapsar.setGraphic(Iconos.crear(valor ? Iconos.EXPANDIR : Iconos.COLAPSAR, Tokens.ICONO_MD));
        colapsar.setContentDisplay(modo);
        colapsar.setTooltip(valor ? tooltip("Expandir menú") : null);
        capa.requestLayout();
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

    /** Y del ítem en coordenadas de la capa, o {@code null} si no se ve (grupo cerrado). */
    private Double yDe(Button item) {
        for (javafx.scene.Node n = item; n != null && n != capa; n = n.getParent()) {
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

    /** Contenedor de los ítems con el indicador lateral encima, que reubica tras cada layout. */
    private final class CapaItems extends StackPane {

        CapaItems(VBox lista) {
            getChildren().addAll(lista, indicador);
            setAlignment(Pos.TOP_LEFT);
        }

        @Override
        protected void layoutChildren() {
            super.layoutChildren();
            Button item = activa == null ? null : items.get(activa);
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
        private final Region separador = new Region();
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
            separador.getStyleClass().add("dm-sidebar__separador");
            separador.setVisible(false);
            separador.setManaged(false);
            for (PaginaMenu p : datos.paginas()) {
                contenido.getChildren().add(crearItem(p));
            }
            getChildren().addAll(cabecera, separador, contenido);
        }

        boolean contiene(PaginaMenu p) {
            return datos.paginas().contains(p);
        }

        void abrir(boolean valor) {
            abierto = valor;
            cabecera.pseudoClassStateChanged(ABIERTO, valor);
            boolean mostrar = valor || colapsada;
            boolean estabaOculto = !contenido.isVisible();
            contenido.setVisible(mostrar);
            contenido.setManaged(mostrar);
            if (mostrar && estabaOculto) {
                Movimiento.entrar(contenido);
            }
            capa.requestLayout();
        }

        /** Colapsada: la cabecera se vuelve separador y los ítems se muestran siempre. */
        void colapsar(boolean valor) {
            cabecera.setVisible(!valor);
            cabecera.setManaged(!valor);
            separador.setVisible(valor);
            separador.setManaged(valor);
            boolean mostrar = valor || abierto;
            contenido.setVisible(mostrar);
            contenido.setManaged(mostrar);
        }
    }

    /** Solo para pruebas o depuración: si el ítem de la página existe en el sidebar. */
    boolean tieneItem(PaginaMenu pagina) {
        return items.containsKey(pagina);
    }
}
