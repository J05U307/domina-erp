package com.domina.erp.ui.componentes.complejos;

import com.domina.erp.shared.enums.Estado;
import com.domina.erp.ui.componentes.basicos.Boton;
import com.domina.erp.ui.componentes.basicos.EstadoBadge;
import com.domina.erp.ui.componentes.bloques.BarraFiltros;
import com.domina.erp.ui.componentes.bloques.Filtros;
import com.domina.erp.ui.componentes.bloques.Seccion;
import com.domina.erp.ui.componentes.bloques.Tarjeta;
import com.domina.erp.ui.componentes.estados.EstadoError;
import com.domina.erp.ui.componentes.estados.EstadoVacio;
import com.domina.erp.ui.componentes.estados.Esqueleto;
import com.domina.erp.ui.componentes.overlays.MenuAcciones;
import com.domina.erp.ui.componentes.overlays.Toasts;
import com.domina.erp.ui.componentes.tabla.AccionFila;
import com.domina.erp.ui.componentes.tabla.BotonesFila;
import com.domina.erp.ui.componentes.tabla.ConjuntoAcciones;
import com.domina.erp.ui.componentes.tabla.ContextoAccion;
import com.domina.erp.ui.componentes.tabla.EstadoVista;
import com.domina.erp.ui.componentes.tabla.OrigenLocal;
import com.domina.erp.ui.componentes.tabla.PredicadoLocal;
import com.domina.erp.ui.componentes.tabla.TextoContador;
import com.domina.erp.ui.componentes.tabla.celdas.CeldaBase;
import com.domina.erp.ui.infra.Permisos;
import com.domina.erp.ui.infra.Tarea;
import com.domina.erp.ui.infra.Tareas;
import com.domina.erp.ui.tema.Iconos;
import com.domina.erp.ui.tema.Movimiento;
import com.domina.erp.ui.tema.Tokens;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ListChangeListener;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.css.PseudoClass;
import javafx.event.EventTarget;
import javafx.geometry.Bounds;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.geometry.Side;
import javafx.scene.Cursor;
import javafx.scene.Node;
import javafx.scene.control.ButtonBase;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.ScrollPane;
import javafx.scene.input.KeyCode;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.TilePane;
import javafx.scene.layout.VBox;
import org.kordamp.ikonli.Ikon;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.BiPredicate;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * Cuadrícula responsiva de tarjetas (roles, unidades de medida, medios de
 * pago): tarjetas de al menos {@value #ANCHO_MINIMO} px que se reparten el
 * ancho, con scroll. Reutiliza lo de {@code TablaDatos}: {@link OrigenLocal},
 * búsqueda y filtros locales de la {@link BarraFiltros}, estados (esqueleto,
 * vacío, sin resultados, error) y {@link AccionFila} (clic o Enter en la
 * tarjeta = principal; botón "⋯" en la esquina = resto; clic derecho = todas;
 * el {@code atajo()} de una acción, p. ej. Supr, la ejecuta).
 *
 * <pre>{@code
 * ListaTarjetas<UnidadMedidaResponse> lista = ListaTarjetas.<UnidadMedidaResponse>nueva()
 *     .tarjeta(this::tarjetaUnidad)                // o .porDefecto(icono, titulo, subtitulo, estado)
 *     .agruparPor(u -> Estados.texto(u.magnitud()))
 *     .accionPrincipal(AccionFila.editar(this::editar))
 *     .acciones(AccionFila.cambiarEstadoPorId(UnidadMedidaResponse::estado, UnidadMedidaResponse::id, ctrl::cambiarEstado))
 *     .origen(OrigenLocal.de(ctrl::listar))
 *     .busquedaPor(UnidadMedidaResponse::nombre, UnidadMedidaResponse::simbolo)
 *     .id(UnidadMedidaResponse::id)
 *     .sustantivo("unidad", "unidades")
 *     .conectar(barraFiltros);
 * }</pre>
 *
 * Solo admite origen local (las listas de tarjetas son cortas). Las tarjetas
 * inactivas (por defecto, si la función de estado de {@link #porDefecto}
 * devuelve {@code INACTIVO}) llevan la pseudo-clase {@code :inactiva}.
 */
public final class ListaTarjetas<T> implements ContextoAccion<T> {

    public static final double ANCHO_MINIMO = 240;
    public static final double HUECO = Tokens.ESPACIO_LG;

    private static final PseudoClass INACTIVA = PseudoClass.getPseudoClass("inactiva");
    private static final String CLAVE_ID = "dm-lista-tarjetas.id";

    private final VBox raiz = new VBox();
    private final StackPane cuerpo = new StackPane();
    private final VBox contenido = new VBox(Tokens.ESPACIO_XL);
    private final ScrollPane scroll = new ScrollPane(contenido);
    private final StackPane capaEstado = new StackPane();
    private final ProgressBar progreso = new ProgressBar(ProgressBar.INDETERMINATE_PROGRESS);
    private final ObservableList<T> fuente = FXCollections.observableArrayList();
    private final FilteredList<T> filtrada = new FilteredList<>(fuente);
    private final SortedList<T> ordenada = new SortedList<>(filtrada);
    private final List<TilePane> cuadriculas = new ArrayList<>();
    private final Map<T, Node> cache = new IdentityHashMap<>();
    private final List<AccionFila<T>> otras = new ArrayList<>();
    private final List<Function<T, String>> camposBusqueda = new ArrayList<>();
    private final Map<String, BiPredicate<T, Object>> filtrosLocales = new LinkedHashMap<>();

    private Function<T, Node> fabrica;
    private Function<T, String> grupo;
    private Comparator<String> ordenGrupos;
    private AccionFila<T> principal;
    private AccionFila<T> contextual;
    private String[] rolesEscritura;
    private OrigenLocal<T> origen;
    private Function<T, Object> id;
    private Node vacio;
    private String singular = "registro";
    private String plural = "registros";
    private Predicate<T> inactiva;
    private Consumer<T> alSeleccionar;
    private Consumer<List<T>> alCargar = l -> { };
    private BarraFiltros barra;

    private ConjuntoAcciones<T> acciones;
    private boolean construida;
    private boolean conectada;
    private boolean cargando;
    private boolean cargadaUnaVez;
    private boolean conError;
    private String mensajeError;
    private Tarea<?> tarea;
    private Object idPendiente;
    private ContextMenu menuAbierto;
    private boolean cargandoLista;

    private ListaTarjetas() {
        raiz.getStyleClass().add("dm-lista-tarjetas");
        cuerpo.getStyleClass().add("dm-lista-tarjetas__cuerpo");
        cuerpo.setMinHeight(0);
        scroll.setMinHeight(0);
        VBox.setVgrow(cuerpo, Priority.ALWAYS);
        contenido.getStyleClass().add("dm-lista-tarjetas__contenido");
        contenido.setPadding(new Insets(Tokens.ESPACIO_XS));
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.getStyleClass().add("dm-lista-tarjetas__scroll");
        capaEstado.getStyleClass().add("dm-lista-tarjetas__estado");
        progreso.getStyleClass().add("dm-tabla__progreso");
        progreso.setMaxWidth(Double.MAX_VALUE);
        progreso.setMouseTransparent(true);
        progreso.setVisible(false);
        StackPane.setAlignment(progreso, Pos.TOP_CENTER);
        cuerpo.getChildren().addAll(scroll, capaEstado, progreso);
        raiz.getChildren().add(cuerpo);
        contenido.widthProperty().addListener((o, a, w) -> ajustarAnchos());
        ordenada.addListener((ListChangeListener<T>) c -> {
            if (construida && !cargandoLista) {
                reconstruir();
            }
        });
    }

    public static <T> ListaTarjetas<T> nueva() {
        return new ListaTarjetas<>();
    }

    // ===== Configuración =====

    /** Contenido propio de cada tarjeta (se envuelve en una {@link Tarjeta} con el botón "⋯"). */
    public ListaTarjetas<T> tarjeta(Function<T, Node> contenidoTarjeta) {
        this.fabrica = contenidoTarjeta;
        return this;
    }

    /**
     * Tarjeta estándar: ícono en círculo, título, subtítulo y badge de estado
     * (cualquiera puede ser {@code null}). Si no se define
     * {@link #inactivaSi}, se toman como inactivas las de estado {@code INACTIVO}.
     */
    public ListaTarjetas<T> porDefecto(Function<T, Ikon> icono, Function<T, String> titulo,
                                       Function<T, String> subtitulo, Function<T, ? extends Enum<?>> estado) {
        this.fabrica = item -> tarjetaPorDefecto(item, icono, titulo, subtitulo, estado);
        if (estado != null && inactiva == null) {
            inactiva = t -> estado.apply(t) == Estado.INACTIVO;
        }
        if (camposBusqueda.isEmpty() && titulo != null) {
            camposBusqueda.add(titulo);
            if (subtitulo != null) {
                camposBusqueda.add(subtitulo);
            }
        }
        return this;
    }

    /** Secciones con título por grupo (en el orden en que aparecen, o según {@link #ordenGrupos}). */
    public ListaTarjetas<T> agruparPor(Function<T, String> fnGrupo) {
        this.grupo = fnGrupo;
        return this;
    }

    public ListaTarjetas<T> ordenGrupos(Comparator<String> orden) {
        this.ordenGrupos = orden;
        return this;
    }

    /** Orden de las tarjetas (por defecto, el del origen). */
    public ListaTarjetas<T> ordenarPor(Comparator<T> orden) {
        ordenada.setComparator(orden);
        return this;
    }

    /** Clic o Enter en la tarjeta. */
    public ListaTarjetas<T> accionPrincipal(AccionFila<T> accion) {
        this.principal = accion;
        return this;
    }

    /** En tarjetas no hay segundo botón: la contextual va primero en el menú "⋯". */
    public ListaTarjetas<T> accionContextual(AccionFila<T> accion) {
        this.contextual = accion;
        return this;
    }

    @SafeVarargs
    public final ListaTarjetas<T> acciones(AccionFila<T>... resto) {
        otras.addAll(Arrays.stream(resto).filter(Objects::nonNull).toList());
        return this;
    }

    /** Roles con permiso de escritura (sin él, "Editar" pasa a "Ver"). */
    public ListaTarjetas<T> escritura(String... roles) {
        this.rolesEscritura = roles == null ? new String[0] : roles;
        return this;
    }

    public ListaTarjetas<T> origen(OrigenLocal<T> origenLocal) {
        this.origen = Objects.requireNonNull(origenLocal, "origen");
        return this;
    }

    @SafeVarargs
    public final ListaTarjetas<T> busquedaPor(Function<T, String>... campos) {
        camposBusqueda.clear();
        camposBusqueda.addAll(Arrays.asList(campos));
        return this;
    }

    /** Filtro en memoria para una clave de la barra; se ignora si el valor es {@code null} o {@code false}. */
    public ListaTarjetas<T> filtroLocal(String clave, BiPredicate<T, Object> filtro) {
        filtrosLocales.put(clave, filtro);
        return this;
    }

    public ListaTarjetas<T> id(Function<T, ?> fn) {
        this.id = fn == null ? null : t -> fn.apply(t);
        return this;
    }

    public ListaTarjetas<T> vacio(String titulo, String texto, Boton accion) {
        this.vacio = EstadoVacio.sinDatos(titulo, texto, accion);
        return this;
    }

    public ListaTarjetas<T> vacio(Ikon icono, String titulo, String texto, Boton accion) {
        this.vacio = EstadoVacio.sinDatos(icono, titulo, texto, accion);
        return this;
    }

    public ListaTarjetas<T> vacio(Node estado) {
        this.vacio = estado;
        return this;
    }

    public ListaTarjetas<T> sustantivo(String singularTexto, String pluralTexto) {
        this.singular = singularTexto;
        this.plural = pluralTexto;
        return this;
    }

    /** Tarjetas con texto apagado (pseudo-clase {@code :inactiva}). */
    public ListaTarjetas<T> inactivaSi(Predicate<T> condicion) {
        this.inactiva = condicion;
        return this;
    }

    /** Sin acciones: clic o Enter en la tarjeta. */
    public ListaTarjetas<T> alSeleccionar(Consumer<T> accion) {
        this.alSeleccionar = accion;
        return this;
    }

    public ListaTarjetas<T> alCargar(Consumer<List<T>> oyente) {
        this.alCargar = oyente == null ? l -> { } : oyente;
        return this;
    }

    /** Conecta la barra (opcional) y hace la primera carga. */
    public ListaTarjetas<T> conectar(BarraFiltros barraFiltros) {
        asegurarConstruida();
        if (conectada) {
            throw new IllegalStateException("La lista ya está conectada");
        }
        conectada = true;
        this.barra = barraFiltros;
        if (barra != null) {
            barra.alCambiar(f -> aplicarFiltro());
        }
        aplicarFiltro();
        recargar();
        return this;
    }

    public ListaTarjetas<T> conectar() {
        return conectar(null);
    }

    // ===== Operaciones =====

    @Override
    public void recargar() {
        asegurarConstruida();
        if (origen == null) {
            throw new IllegalStateException("ListaTarjetas sin origen: llama a origen(...)");
        }
        cancelarTarea();
        cargando = true;
        progreso.setVisible(cargadaUnaVez);
        actualizarEstado();
        tarea = Tareas.ejecutar(origen::cargar, lista -> {
            tarea = null;
            cache.clear();
            cargando = false;
            cargadaUnaVez = true;
            conError = false;
            progreso.setVisible(false);
            cargandoLista = true;
            fuente.setAll(lista);
            cargandoLista = false;
            reconstruir();
            alCargar.accept(new ArrayList<>(fuente));
            if (idPendiente != null) {
                Object clave = idPendiente;
                idPendiente = null;
                resaltar(clave);
            }
        }, this::alFallar);
    }

    @Override
    public void recargarYResaltar(T item) {
        recargarYResaltarId(item == null ? null : idDe(item));
    }

    public void recargarYResaltarId(Object idElemento) {
        idPendiente = idElemento;
        recargar();
    }

    /** Cancela la carga en curso (desde {@code alOcultar}). */
    public void cancelar() {
        cancelarTarea();
        if (menuAbierto != null) {
            menuAbierto.hide();
        }
        cargando = false;
        progreso.setVisible(false);
    }

    /** Elementos visibles (filtrados y ordenados). */
    public List<T> elementos() {
        return List.copyOf(ordenada);
    }

    public Node nodo() {
        asegurarConstruida();
        return raiz;
    }

    // ===== Construcción y estados =====

    private void asegurarConstruida() {
        if (construida) {
            return;
        }
        construida = true;
        if (fabrica == null) {
            fabrica = item -> new Label(String.valueOf(item));
        }
        boolean puedeEscribir = rolesEscritura == null || Permisos.permite(rolesEscritura);
        // En tarjetas la contextual va al menú: se pasa como primera de "otras".
        List<AccionFila<T>> menu = new ArrayList<>();
        if (contextual != null) {
            menu.add(contextual);
        }
        menu.addAll(otras);
        acciones = ConjuntoAcciones.resolver(principal, null, menu, puedeEscribir, Permisos::permite);
        actualizarEstado();
    }

    private void aplicarFiltro() {
        Filtros f = barra == null ? Filtros.VACIO : barra.valores();
        filtrada.setPredicate(PredicadoLocal.de(f, camposBusqueda, filtrosLocales));
    }

    private void alFallar(Throwable error) {
        tarea = null;
        cargando = false;
        idPendiente = null;
        progreso.setVisible(false);
        mensajeError = error == null ? null : error.getMessage();
        if (cargadaUnaVez && !fuente.isEmpty()) {
            Toasts.error("No se pudo actualizar la lista"
                    + (mensajeError == null || mensajeError.isBlank() ? "" : ": " + mensajeError))
                    .accion("Reintentar", this::recargar);
            return;
        }
        conError = true;
        fuente.clear();
        actualizarEstado();
    }

    private void cancelarTarea() {
        if (tarea != null) {
            tarea.cancelar();
            tarea = null;
        }
    }

    private void actualizarEstado() {
        if (!construida) {
            return;
        }
        EstadoVista e = EstadoVista.local(cargando && !cargadaUnaVez, conError, fuente.size(), filtrada.size());
        Node estado = switch (e) {
            case ESQUELETO -> Esqueleto.tarjetas(6);
            case ERROR -> new EstadoError(mensajeError, this::recargar);
            case VACIO -> vacio != null ? vacio : EstadoVacio.sinDatos("Aún no hay " + plural, null, null);
            case SIN_RESULTADOS -> EstadoVacio.sinResultados(
                    barra == null ? null : barra.valores().texto(), barra == null ? null : barra::limpiar);
            case DATOS -> null;
        };
        if (estado == null) {
            capaEstado.getChildren().clear();
            capaEstado.setVisible(false);
            scroll.setVisible(true);
        } else {
            StackPane.setAlignment(estado, e == EstadoVista.ESQUELETO ? Pos.TOP_LEFT : Pos.CENTER);
            capaEstado.getChildren().setAll(estado);
            capaEstado.setVisible(true);
            scroll.setVisible(false);
        }
        if (barra != null) {
            barra.setContador(e == EstadoVista.ESQUELETO || e == EstadoVista.ERROR ? ""
                    : TextoContador.local(filtrada.size(), fuente.size(), singular, plural));
        }
    }

    private void reconstruir() {
        cuadriculas.clear();
        List<T> visibles = new ArrayList<>(ordenada);
        if (grupo == null) {
            contenido.getChildren().setAll(cuadricula(visibles));
        } else {
            Map<String, List<T>> grupos = CuadriculaTarjetas.agrupar(visibles, grupo);
            List<String> claves = new ArrayList<>(grupos.keySet());
            if (ordenGrupos != null) {
                claves.sort(ordenGrupos);
            }
            List<Node> secciones = new ArrayList<>();
            for (String g : claves) {
                Seccion s = new Seccion(g, cuadricula(grupos.get(g)));
                s.getStyleClass().add("dm-lista-tarjetas__seccion");
                secciones.add(s);
            }
            contenido.getChildren().setAll(secciones);
        }
        ajustarAnchos();
        actualizarEstado();
    }

    private TilePane cuadricula(List<T> elementos) {
        TilePane tp = new TilePane(HUECO, HUECO);
        tp.getStyleClass().add("dm-lista-tarjetas__cuadricula");
        tp.setTileAlignment(Pos.TOP_LEFT);
        tp.setPrefColumns(1);
        for (T e : elementos) {
            tp.getChildren().add(cache.computeIfAbsent(e, this::crearTarjeta));
        }
        cuadriculas.add(tp);
        return tp;
    }

    private void ajustarAnchos() {
        double ancho = contenido.getWidth() - contenido.getPadding().getLeft() - contenido.getPadding().getRight();
        double tarjeta = CuadriculaTarjetas.anchoTarjeta(ancho, ANCHO_MINIMO, HUECO);
        for (TilePane tp : cuadriculas) {
            tp.setPrefTileWidth(tarjeta);
        }
    }

    // ===== Tarjetas =====

    private Node crearTarjeta(T item) {
        BotonesFila<T> b = acciones.paraFila(item);
        StackPane capa = new StackPane(fabrica.apply(item));
        capa.setAlignment(Pos.TOP_LEFT);
        if (!b.menu().isEmpty()) {
            Boton mas = Boton.icono(Iconos.MAS_OPCIONES, "Más acciones");
            mas.getStyleClass().add("dm-lista-tarjetas__mas");
            mas.setFocusTraversable(false);
            StackPane.setAlignment(mas, Pos.TOP_RIGHT);
            mas.setOnAction(e -> abrirMenu(b.menu(), item, mas, null));
            capa.getChildren().add(mas);
        }
        Tarjeta t = new Tarjeta(capa);
        t.getStyleClass().add("dm-lista-tarjetas__tarjeta");
        t.setMaxWidth(Double.MAX_VALUE);
        t.setMaxHeight(Double.MAX_VALUE);
        t.getProperties().put(CLAVE_ID, idDe(item));
        t.pseudoClassStateChanged(INACTIVA, inactiva != null && inactiva.test(item));
        t.setFocusTraversable(true);
        boolean interactiva = b.principal() != null || (acciones.vacio() && alSeleccionar != null);
        if (interactiva) {
            t.getStyleClass().add("dm-tarjeta--interactiva");
            t.setCursor(Cursor.HAND);
        }
        t.setOnMouseClicked(e -> {
            if (e.getButton() == MouseButton.PRIMARY && e.getClickCount() == 1 && !desdeBoton(e.getTarget(), t)) {
                t.requestFocus();
                activar(item, b);
            }
        });
        t.setOnKeyPressed(e -> {
            if (e.isControlDown() || e.isAltDown() || e.isMetaDown()) {
                return;
            }
            if (e.getCode() == KeyCode.ENTER || e.getCode() == KeyCode.SPACE) {
                activar(item, b);
                e.consume();
            } else {
                b.conAtajo(e.getCode()).ifPresent(a -> {
                    a.ejecutar(item, this);
                    e.consume();
                });
            }
        });
        t.setOnContextMenuRequested(e -> {
            if (b.vacio()) {
                return;
            }
            if (e.isKeyboardTrigger()) {
                Bounds bb = t.localToScreen(t.getBoundsInLocal());
                abrirMenu(b.todas(), item, t, bb == null ? null : new double[]{bb.getMinX() + 16, bb.getMinY() + 40});
            } else {
                abrirMenu(b.todas(), item, t, new double[]{e.getScreenX(), e.getScreenY()});
            }
            e.consume();
        });
        return t;
    }

    private void activar(T item, BotonesFila<T> b) {
        if (b.principal() != null) {
            b.principal().ejecutar(item, this);
        } else if (acciones.vacio() && alSeleccionar != null) {
            alSeleccionar.accept(item);
        }
    }

    private void abrirMenu(List<AccionFila<T>> lista, T item, Node ancla, double[] pantalla) {
        if (menuAbierto != null) {
            menuAbierto.hide();
        }
        menuAbierto = MenuAcciones.crear(lista, item, this);
        if (pantalla == null) {
            menuAbierto.show(ancla, Side.BOTTOM, 0, 4);
        } else {
            menuAbierto.show(ancla, pantalla[0], pantalla[1]);
        }
    }

    private Node tarjetaPorDefecto(T item, Function<T, Ikon> icono, Function<T, String> titulo,
                                   Function<T, String> subtitulo, Function<T, ? extends Enum<?>> estado) {
        VBox caja = new VBox(Tokens.ESPACIO_SM);
        caja.getStyleClass().add("dm-tarjeta-por-defecto");
        Ikon ik = icono == null ? null : icono.apply(item);
        if (ik != null) {
            StackPane circulo = new StackPane(Iconos.crear(ik, Tokens.ICONO_MD));
            circulo.getStyleClass().add("dm-tarjeta-por-defecto__icono");
            circulo.setMinSize(40, 40);
            circulo.setMaxSize(40, 40);
            caja.getChildren().add(circulo);
        }
        if (titulo != null) {
            Label lbl = new Label(titulo.apply(item));
            lbl.getStyleClass().add("dm-tarjeta-por-defecto__titulo");
            CeldaBase.tooltipSiTrunca(lbl);
            // Deja sitio al botón "⋯" cuando no hay ícono encima.
            if (ik == null) {
                lbl.setPadding(new Insets(0, 36, 0, 0));
            }
            caja.getChildren().add(lbl);
        }
        String sub = subtitulo == null ? null : subtitulo.apply(item);
        if (sub != null && !sub.isBlank()) {
            Label lbl = new Label(sub);
            lbl.getStyleClass().add("dm-tarjeta-por-defecto__subtitulo");
            lbl.setWrapText(true);
            lbl.setMaxHeight(48);
            caja.getChildren().add(lbl);
        }
        Enum<?> est = estado == null ? null : estado.apply(item);
        if (est != null) {
            Region espacio = new Region();
            VBox.setVgrow(espacio, Priority.ALWAYS);
            EstadoBadge badge = EstadoBadge.de(est);
            caja.getChildren().addAll(espacio, badge);
        }
        return caja;
    }

    // ===== Resaltar =====

    private void resaltar(Object clave) {
        if (clave == null) {
            return;
        }
        Platform.runLater(() -> {
            raiz.applyCss();
            raiz.layout();
            for (TilePane tp : cuadriculas) {
                for (Node n : tp.getChildren()) {
                    if (Objects.equals(clave, n.getProperties().get(CLAVE_ID))) {
                        desplazarA(n);
                        n.requestFocus();
                        Movimiento.resaltar(n);
                        return;
                    }
                }
            }
        });
    }

    private void desplazarA(Node n) {
        double altoContenido = contenido.getBoundsInLocal().getHeight();
        double altoVista = scroll.getViewportBounds().getHeight();
        double sobrante = altoContenido - altoVista;
        if (sobrante <= 0) {
            return;
        }
        Bounds b = contenido.sceneToLocal(n.localToScene(n.getBoundsInLocal()));
        double arriba = scroll.getVvalue() * sobrante;
        if (b.getMinY() >= arriba && b.getMaxY() <= arriba + altoVista) {
            return;
        }
        double destino = Math.max(0, b.getMinY() - Tokens.ESPACIO_LG);
        scroll.setVvalue(Math.min(1, destino / sobrante));
    }

    private Object idDe(T item) {
        if (item == null) {
            return null;
        }
        return id == null ? item : id.apply(item);
    }

    private static boolean desdeBoton(EventTarget destino, Node limite) {
        Node n = destino instanceof Node nodo ? nodo : null;
        while (n != null && n != limite) {
            if (n instanceof ButtonBase) {
                return true;
            }
            n = n.getParent();
        }
        return false;
    }
}
