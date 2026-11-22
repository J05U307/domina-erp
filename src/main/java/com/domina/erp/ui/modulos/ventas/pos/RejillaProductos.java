package com.domina.erp.ui.modulos.ventas.pos;

import com.domina.erp.ui.componentes.bloques.Tarjeta;
import com.domina.erp.ui.componentes.complejos.CuadriculaTarjetas;
import com.domina.erp.ui.componentes.entradas.CampoBusqueda;
import com.domina.erp.ui.componentes.estados.EstadoVacio;
import com.domina.erp.ui.infra.Formato;
import com.domina.erp.ui.tema.Iconos;
import com.domina.erp.ui.tema.Movimiento;
import com.domina.erp.ui.tema.Tokens;
import javafx.beans.value.ChangeListener;
import javafx.geometry.Bounds;
import javafx.geometry.Insets;
import javafx.geometry.Orientation;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.OverrunStyle;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import org.kordamp.ikonli.Ikon;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Rejilla de productos del punto de venta (doc 12 · 07 §8.4): buscador local
 * (producto, variante o categoría; sin espera), pestañas por categoría
 * ("Todos" + categorías) y tarjetas grandes con ícono por categoría, nombre y
 * precio (o rango "S/ 8.50 – 10.50").
 *
 * <p>Clic o Enter en una tarjeta: si el producto tiene una variante se
 * entrega al instante; si tiene varias, se abre un popover anclado a la
 * tarjeta con un botón grande por variante (↑/↓, 1–9, Enter, Esc). Flechas
 * mueven el foco entre tarjetas; ↓ desde el buscador entra a la rejilla y
 * Enter en el buscador elige el único resultado.</p>
 *
 * <pre>{@code
 * RejillaProductos rejilla = new RejillaProductos().alElegir(carrito::agregar);
 * rejilla.setProductos(productos);
 * Atajos.registrar("F3", rejilla::enfocarBusqueda);
 * }</pre>
 *
 * <p>El popover vive en una capa propia del componente (no es una ventana
 * aparte), así se recorta al área de la rejilla y sale en las capturas.</p>
 */
public final class RejillaProductos {

    private static final Logger log = LoggerFactory.getLogger(RejillaProductos.class);

    static final double ANCHO_MINIMO_TARJETA = 172;
    static final double ALTO_TARJETA = 144;
    static final double HUECO = Tokens.ESPACIO_MD;

    private final CampoBusqueda busqueda = new CampoBusqueda("Buscar producto, variante o categoría (F3)").sinEspera();
    private final FlowPane pestanas = new FlowPane(Tokens.ESPACIO_SM, Tokens.ESPACIO_SM);
    private final ToggleGroup grupo = new ToggleGroup();
    private final Malla malla = new Malla();
    private final ScrollPane scroll = new ScrollPane(malla);
    private final StackPane zona = new StackPane();
    private final Pane capa = new Pane();
    private final StackPane raiz = new StackPane();
    private final Map<ProductoPos, Tarjeta> tarjetas = new LinkedHashMap<>();

    private List<ProductoPos> productos = List.of();
    private List<ProductoPos> visibles = List.of();
    private String categoria = LogicaRejilla.TODAS;
    private Consumer<VariantePos> alElegir = v -> { };
    private Function<String, Ikon> iconoCategoria = LogicaRejilla::iconoCategoria;

    private VBox popover;
    private Tarjeta tarjetaPopover;
    private ChangeListener<Node> vigilanteFoco;
    private boolean construyendoPestanas;

    public RejillaProductos() {
        Node campo = busqueda.nodo();
        campo.getStyleClass().add("dm-pos-rejilla__busqueda");
        if (campo instanceof Region r) {
            r.setMaxWidth(Double.MAX_VALUE);
        }
        busqueda.textoBuscadoProperty().addListener((o, a, b) -> refrescar());
        campo.addEventHandler(KeyEvent.KEY_PRESSED, this::teclaEnBusqueda);

        pestanas.getStyleClass().add("dm-pos-rejilla__pestanas");
        grupo.selectedToggleProperty().addListener((o, a, b) -> {
            if (construyendoPestanas) {
                return;
            }
            if (b == null) {
                // Siempre hay una pestaña elegida: volver a marcar la anterior.
                if (a != null) {
                    a.setSelected(true);
                }
                return;
            }
            String nuevo = (String) b.getUserData();
            if (!nuevo.equals(categoria)) {
                categoria = nuevo;
                cerrarVariantes();
                refrescar();
            }
        });
        capa.widthProperty().addListener((o, a, b) -> cerrarVariantes());
        capa.heightProperty().addListener((o, a, b) -> cerrarVariantes());

        malla.getStyleClass().add("dm-pos-rejilla__malla");
        malla.addEventFilter(KeyEvent.KEY_PRESSED, this::teclaEnMalla);
        scroll.getStyleClass().add("dm-pos-rejilla__scroll");
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setMinHeight(0);

        zona.getStyleClass().add("dm-pos-rejilla__zona");
        zona.setMinHeight(0);
        VBox.setVgrow(zona, Priority.ALWAYS);

        VBox contenido = new VBox(Tokens.ESPACIO_MD, campo, pestanas, zona);
        contenido.getStyleClass().add("dm-pos-rejilla");
        contenido.setMinSize(0, 0);

        capa.getStyleClass().add("dm-pos-rejilla__capa");
        capa.setPickOnBounds(false);
        capa.setMinSize(0, 0);
        raiz.getChildren().addAll(contenido, capa);
        raiz.setMinSize(0, 0);
        refrescar();
    }

    // ------------------------------------------------------------- API

    /** Reemplaza los productos (solo variantes activas y vendibles). Mantiene búsqueda y pestaña si existe. */
    public void setProductos(List<ProductoPos> nuevos) {
        cerrarVariantes();
        productos = nuevos == null ? List.of() : List.copyOf(nuevos);
        if (!LogicaRejilla.TODAS.equals(categoria) && !LogicaRejilla.categorias(productos).contains(categoria)) {
            categoria = LogicaRejilla.TODAS;
        }
        construirPestanas();
        tarjetas.clear();
        for (ProductoPos p : productos) {
            tarjetas.put(p, crearTarjeta(p));
        }
        refrescar();
    }

    public List<ProductoPos> productos() {
        return productos;
    }

    /** Productos visibles con la búsqueda y la pestaña actuales. */
    public List<ProductoPos> visibles() {
        return visibles;
    }

    /** Quién recibe la variante elegida (normalmente {@code carrito::agregar}). */
    public RejillaProductos alElegir(Consumer<VariantePos> accion) {
        this.alElegir = accion == null ? v -> { } : accion;
        return this;
    }

    /** Cambia cómo se elige el ícono de cada categoría (por defecto, {@link LogicaRejilla#iconoCategoria}). */
    public RejillaProductos iconoCategoria(Function<String, Ikon> funcion) {
        if (funcion != null) {
            this.iconoCategoria = funcion;
            setProductos(productos);
        }
        return this;
    }

    public void seleccionarCategoria(String nombre) {
        String valor = nombre == null ? LogicaRejilla.TODAS : nombre;
        grupo.getToggles().stream().filter(t -> valor.equals(t.getUserData())).findFirst()
                .ifPresent(t -> t.setSelected(true));
    }

    public String categoria() {
        return categoria;
    }

    /** Foco al buscador con el texto seleccionado (atajo F3). */
    public void enfocarBusqueda() {
        busqueda.enfocar();
    }

    public CampoBusqueda busqueda() {
        return busqueda;
    }

    /** Elige el producto como si se hubiera pulsado su tarjeta (abre el popover si tiene varias variantes). */
    public void pulsar(ProductoPos producto) {
        Tarjeta t = tarjetas.get(producto);
        if (t == null || producto.variantes().isEmpty()) {
            return;
        }
        if (producto.tieneVariasVariantes()) {
            abrirVariantes(producto);
        } else {
            entregar(t, producto.variantes().get(0));
        }
    }

    /** Abre el popover de variantes anclado a la tarjeta del producto. */
    public void abrirVariantes(ProductoPos producto) {
        Tarjeta t = tarjetas.get(producto);
        if (t == null || t.getScene() == null) {
            log.debug("No se abre el popover de {}: la tarjeta no está en pantalla", producto.nombre());
            return;
        }
        cerrarVariantes();
        tarjetaPopover = t;
        popover = construirPopover(producto, t);
        Region velo = new Region();
        velo.getStyleClass().add("dm-pos-variantes__velo");
        velo.setManaged(false);
        velo.resizeRelocate(0, 0, capa.getWidth(), capa.getHeight());
        velo.setOnMouseClicked(e -> cerrarVariantes());
        capa.getChildren().setAll(velo, popover);
        capa.setPickOnBounds(true);
        ubicarPopover();
        Movimiento.entrar(popover);
        popover.getChildren().stream().filter(n -> n instanceof Button).findFirst().ifPresent(Node::requestFocus);
        Scene escena = raiz.getScene();
        vigilanteFoco = (o, antes, ahora) -> {
            if (ahora != null && popover != null && !esDescendiente(ahora, popover)) {
                cerrarVariantes();
            }
        };
        escena.focusOwnerProperty().addListener(vigilanteFoco);
    }

    public boolean variantesAbiertas() {
        return popover != null;
    }

    /** Cierra el popover de variantes (si está abierto) y devuelve el foco a la tarjeta. */
    public void cerrarVariantes() {
        if (popover == null) {
            return;
        }
        if (vigilanteFoco != null && raiz.getScene() != null) {
            raiz.getScene().focusOwnerProperty().removeListener(vigilanteFoco);
        }
        vigilanteFoco = null;
        popover = null;
        capa.getChildren().clear();
        capa.setPickOnBounds(false);
        Tarjeta t = tarjetaPopover;
        tarjetaPopover = null;
        if (t != null && t.getScene() != null) {
            t.requestFocus();
        }
    }

    public Node nodo() {
        return raiz;
    }

    // ------------------------------------------------------- pestañas

    private void construirPestanas() {
        construyendoPestanas = true;
        pestanas.getChildren().clear();
        grupo.getToggles().clear();
        List<String> nombres = new ArrayList<>();
        nombres.add(LogicaRejilla.TODAS);
        nombres.addAll(LogicaRejilla.categorias(productos));
        for (String nombre : nombres) {
            ToggleButton b = new ToggleButton(nombre);
            b.getStyleClass().add("dm-pos-pestana");
            b.setUserData(nombre);
            b.setToggleGroup(grupo);
            b.setFocusTraversable(false);
            if (!LogicaRejilla.TODAS.equals(nombre)) {
                b.setGraphic(Iconos.crear(iconoCategoria.apply(nombre), Tokens.ICONO_SM));
            }
            b.setSelected(nombre.equals(categoria));
            pestanas.getChildren().add(b);
        }
        construyendoPestanas = false;
    }

    // -------------------------------------------------------- tarjetas

    private Tarjeta crearTarjeta(ProductoPos p) {
        StackPane icono = new StackPane(Iconos.crear(iconoCategoria.apply(p.categoria()), Tokens.ICONO_MD));
        icono.getStyleClass().add("dm-pos-producto__icono");
        icono.setMinSize(36, 36);
        icono.setMaxSize(36, 36);

        Region espacioArriba = new Region();
        HBox.setHgrow(espacioArriba, Priority.ALWAYS);
        HBox arriba = new HBox(Tokens.ESPACIO_SM, icono, espacioArriba);
        arriba.setAlignment(Pos.TOP_LEFT);
        if (p.tieneVariasVariantes()) {
            Label n = new Label(p.variantes().size() + " opciones");
            n.getStyleClass().add("dm-pos-producto__opciones");
            arriba.getChildren().add(n);
        }

        Label nombre = new Label(p.nombre());
        nombre.getStyleClass().add("dm-pos-producto__nombre");
        nombre.setWrapText(true);
        nombre.setTextOverrun(OverrunStyle.ELLIPSIS);
        nombre.setMaxHeight(44);
        nombre.setMinHeight(Region.USE_PREF_SIZE);

        Region espacio = new Region();
        VBox.setVgrow(espacio, Priority.ALWAYS);

        Label precio = new Label(p.textoPrecio());
        precio.getStyleClass().add("dm-pos-producto__precio");

        Tarjeta t = new Tarjeta(arriba, nombre, espacio, precio);
        t.setSpacing(Tokens.ESPACIO_SM);
        t.getStyleClass().add("dm-pos-producto");
        t.interactiva(() -> pulsar(p));
        t.setAccessibleText(p.nombre() + ", " + p.textoPrecio());
        t.setUserData(p);
        return t;
    }

    private void refrescar() {
        visibles = LogicaRejilla.filtrar(productos, categoria, busqueda.textoBuscado());
        List<Node> hijos = new ArrayList<>(visibles.size());
        for (ProductoPos p : visibles) {
            hijos.add(tarjetas.get(p));
        }
        malla.getChildren().setAll(hijos);
        if (productos.isEmpty()) {
            zona.getChildren().setAll(EstadoVacio.sinDatos(Iconos.PRODUCTO, "No hay productos para vender",
                    "Activa productos con variantes vendibles en Catálogo.", null));
        } else if (visibles.isEmpty()) {
            String texto = busqueda.textoBuscado();
            zona.getChildren().setAll(EstadoVacio.sinResultados(texto, () -> {
                busqueda.limpiar();
                seleccionarCategoria(LogicaRejilla.TODAS);
                busqueda.enfocar();
            }));
        } else {
            if (!zona.getChildren().contains(scroll)) {
                zona.getChildren().setAll(scroll);
            }
            scroll.setVvalue(0);
        }
    }

    private void entregar(Tarjeta t, VariantePos v) {
        Movimiento.pulso(t);
        log.debug("Elegida la variante {} ({})", v.nombreCompleto(), v.id());
        alElegir.accept(v);
    }

    // -------------------------------------------------------- popover

    private VBox construirPopover(ProductoPos p, Tarjeta t) {
        Label titulo = new Label(p.nombre());
        titulo.getStyleClass().add("dm-pos-variantes__titulo");
        Label ayuda = new Label("Elige una opción");
        ayuda.getStyleClass().add("dm-pos-variantes__ayuda");
        VBox caja = new VBox(Tokens.ESPACIO_XS, titulo, ayuda);
        caja.getStyleClass().add("dm-pos-variantes");
        caja.setManaged(false);
        caja.setFillWidth(true);
        int i = 1;
        for (VariantePos v : p.variantes()) {
            Label numero = new Label(String.valueOf(i));
            numero.getStyleClass().add("dm-pos-variante__numero");
            Label nombre = new Label(v.nombre().isEmpty() ? v.nombreCompleto() : v.nombre());
            nombre.getStyleClass().add("dm-pos-variante__nombre");
            nombre.setMinWidth(Region.USE_PREF_SIZE);
            Region espacio = new Region();
            HBox.setHgrow(espacio, Priority.ALWAYS);
            Label precio = new Label(Formato.moneda(v.precio()));
            precio.getStyleClass().add("dm-pos-variante__precio");
            precio.setMinWidth(Region.USE_PREF_SIZE);
            HBox fila = new HBox(Tokens.ESPACIO_SM, numero, nombre, espacio, precio);
            fila.setAlignment(Pos.CENTER_LEFT);

            Button b = new Button();
            b.setGraphic(fila);
            b.getStyleClass().add("dm-pos-variante");
            b.setMaxWidth(Double.MAX_VALUE);
            b.setMnemonicParsing(false);
            b.setAccessibleText(v.nombreCompleto() + ", " + Formato.moneda(v.precio()));
            b.setOnAction(e -> {
                cerrarVariantes();
                entregar(t, v);
            });
            if (i == 1) {
                VBox.setMargin(b, new Insets(Tokens.ESPACIO_XS, 0, 0, 0));
            }
            caja.getChildren().add(b);
            i++;
        }
        caja.addEventFilter(KeyEvent.KEY_PRESSED, e -> teclaEnPopover(e, caja));
        return caja;
    }

    private void ubicarPopover() {
        if (popover == null || tarjetaPopover == null) {
            return;
        }
        capa.applyCss();
        Bounds b = capa.sceneToLocal(tarjetaPopover.localToScene(tarjetaPopover.getBoundsInLocal()));
        double anchoCapa = capa.getWidth() > 0 ? capa.getWidth() : raiz.getWidth();
        double altoCapa = capa.getHeight() > 0 ? capa.getHeight() : raiz.getHeight();
        double margen = Tokens.ESPACIO_SM;
        double ancho = Math.min(Math.max(Math.max(b.getWidth(), 260), Math.ceil(popover.prefWidth(-1))),
                Math.max(200, anchoCapa - 2 * margen));
        double alto = popover.prefHeight(ancho);
        double x = Math.max(margen, Math.min(b.getMinX(), anchoCapa - ancho - margen));
        double y = b.getMaxY() + Tokens.ESPACIO_XS;
        if (y + alto > altoCapa - margen) {
            double arriba = b.getMinY() - alto - Tokens.ESPACIO_XS;
            y = arriba >= margen ? arriba : Math.max(margen, altoCapa - alto - margen);
        }
        popover.resizeRelocate(Math.round(x), Math.round(y), Math.round(ancho), Math.round(alto));
    }

    private void teclaEnPopover(KeyEvent e, VBox caja) {
        List<Button> botones = caja.getChildren().stream()
                .filter(n -> n instanceof Button).map(n -> (Button) n).toList();
        int actual = -1;
        for (int i = 0; i < botones.size(); i++) {
            if (botones.get(i).isFocused()) {
                actual = i;
            }
        }
        switch (e.getCode()) {
            case ESCAPE -> {
                cerrarVariantes();
                e.consume();
            }
            case DOWN, RIGHT -> {
                botones.get(Math.min(botones.size() - 1, actual + 1)).requestFocus();
                e.consume();
            }
            case UP, LEFT -> {
                botones.get(Math.max(0, actual - 1)).requestFocus();
                e.consume();
            }
            case ENTER, SPACE -> {
                if (actual >= 0) {
                    botones.get(actual).fire();
                    e.consume();
                }
            }
            case TAB -> {
                int siguiente = e.isShiftDown() ? actual - 1 : actual + 1;
                botones.get(Math.floorMod(siguiente, botones.size())).requestFocus();
                e.consume();
            }
            default -> {
                if (e.getCode().isDigitKey()) {
                    int n = Character.getNumericValue(e.getText().isEmpty() ? '0' : e.getText().charAt(0));
                    if (n >= 1 && n <= botones.size()) {
                        botones.get(n - 1).fire();
                        e.consume();
                    }
                }
            }
        }
    }

    private static boolean esDescendiente(Node nodo, Node ancestro) {
        for (Node n = nodo; n != null; n = n.getParent()) {
            if (n == ancestro) {
                return true;
            }
        }
        return false;
    }

    // ------------------------------------------------------- teclado

    private void teclaEnBusqueda(KeyEvent e) {
        if (e.getCode() == KeyCode.DOWN && !visibles.isEmpty()) {
            enfocarTarjeta(0);
            e.consume();
        } else if (e.getCode() == KeyCode.ENTER && !visibles.isEmpty()) {
            if (visibles.size() == 1) {
                pulsar(visibles.get(0));
            } else {
                enfocarTarjeta(0);
            }
            e.consume();
        }
    }

    private void teclaEnMalla(KeyEvent e) {
        List<Node> hijos = malla.getChildren();
        int actual = -1;
        for (int i = 0; i < hijos.size(); i++) {
            if (hijos.get(i).isFocused()) {
                actual = i;
            }
        }
        if (actual < 0) {
            return;
        }
        int cols = malla.columnas();
        int destino = switch (e.getCode()) {
            case RIGHT -> actual + 1;
            case LEFT -> actual - 1;
            case DOWN -> actual + cols;
            case UP -> actual - cols;
            case HOME -> 0;
            case END -> hijos.size() - 1;
            default -> Integer.MIN_VALUE;
        };
        if (destino == Integer.MIN_VALUE) {
            return;
        }
        e.consume();
        if (destino < 0) {
            if (e.getCode() == KeyCode.UP) {
                busqueda.enfocar();
            }
            return;
        }
        enfocarTarjeta(Math.min(destino, hijos.size() - 1));
    }

    private void enfocarTarjeta(int indice) {
        if (indice < 0 || indice >= malla.getChildren().size()) {
            return;
        }
        Node t = malla.getChildren().get(indice);
        t.requestFocus();
        asegurarVisible(t);
    }

    private void asegurarVisible(Node nodo) {
        double alto = malla.getHeight();
        double visible = scroll.getViewportBounds().getHeight();
        if (alto <= visible || visible <= 0) {
            return;
        }
        Bounds b = nodo.getBoundsInParent();
        double arriba = scroll.getVvalue() * (alto - visible);
        if (b.getMinY() < arriba) {
            scroll.setVvalue(b.getMinY() / (alto - visible));
        } else if (b.getMaxY() > arriba + visible) {
            scroll.setVvalue((b.getMaxY() - visible) / (alto - visible));
        }
    }

    // ------------------------------------------------------------ malla

    /**
     * Rejilla responsiva: tantas columnas como quepan con tarjetas de al
     * menos {@link #ANCHO_MINIMO_TARJETA} px; todas del mismo ancho (llenan
     * la fila) y alto fijo. El alto preferido es exactamente el de sus filas.
     */
    private static final class Malla extends Pane {
        private int columnas = 1;

        Malla() {
            setMinHeight(0);
        }

        int columnas() {
            return columnas;
        }

        @Override
        public Orientation getContentBias() {
            return Orientation.HORIZONTAL;
        }

        private double anchoUtil(double ancho) {
            Insets in = getInsets();
            double w = ancho > 0 ? ancho : getWidth();
            return Math.max(0, w - in.getLeft() - in.getRight());
        }

        @Override
        protected double computePrefWidth(double alto) {
            Insets in = getInsets();
            return ANCHO_MINIMO_TARJETA * 3 + HUECO * 2 + in.getLeft() + in.getRight();
        }

        @Override
        protected double computeMinWidth(double alto) {
            Insets in = getInsets();
            return ANCHO_MINIMO_TARJETA + in.getLeft() + in.getRight();
        }

        @Override
        protected double computePrefHeight(double ancho) {
            Insets in = getInsets();
            int n = getChildren().size();
            if (n == 0) {
                return in.getTop() + in.getBottom();
            }
            int cols = CuadriculaTarjetas.columnas(anchoUtil(ancho), ANCHO_MINIMO_TARJETA, HUECO);
            int filas = (n + cols - 1) / cols;
            return in.getTop() + in.getBottom() + filas * ALTO_TARJETA + (filas - 1) * HUECO;
        }

        @Override
        protected void layoutChildren() {
            Insets in = getInsets();
            double util = anchoUtil(getWidth());
            columnas = CuadriculaTarjetas.columnas(util, ANCHO_MINIMO_TARJETA, HUECO);
            double ancho = Math.floor((util - HUECO * (columnas - 1)) / columnas);
            int i = 0;
            for (Node hijo : getChildren()) {
                int fila = i / columnas;
                int col = i % columnas;
                hijo.resizeRelocate(in.getLeft() + col * (ancho + HUECO), in.getTop() + fila * (ALTO_TARJETA + HUECO),
                        ancho, ALTO_TARJETA);
                i++;
            }
        }

        @Override
        public void resize(double ancho, double alto) {
            boolean cambio = Math.abs(ancho - getWidth()) > 0.5;
            super.resize(ancho, alto);
            if (cambio) {
                requestLayout();
                if (getParent() != null) {
                    getParent().requestLayout();
                }
            }
        }
    }
}
