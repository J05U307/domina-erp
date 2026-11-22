package com.domina.erp.ui.componentes.tabla;

import com.domina.erp.ui.componentes.basicos.Boton;
import com.domina.erp.ui.componentes.bloques.BarraFiltros;
import com.domina.erp.ui.componentes.bloques.EstadoPaginacion;
import com.domina.erp.ui.componentes.bloques.Filtros;
import com.domina.erp.ui.componentes.bloques.Paginador;
import com.domina.erp.ui.componentes.estados.EstadoError;
import com.domina.erp.ui.componentes.estados.EstadoVacio;
import com.domina.erp.ui.componentes.estados.Esqueleto;
import com.domina.erp.ui.componentes.overlays.MenuAcciones;
import com.domina.erp.ui.componentes.overlays.Toasts;
import com.domina.erp.ui.componentes.tabla.celdas.CeldaAcciones;
import com.domina.erp.ui.infra.Permisos;
import com.domina.erp.ui.infra.Tarea;
import com.domina.erp.ui.infra.Tareas;
import com.domina.erp.ui.tema.Iconos;
import com.domina.erp.ui.tema.Movimiento;
import javafx.application.Platform;
import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.css.PseudoClass;
import javafx.event.EventTarget;
import javafx.geometry.Bounds;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.ButtonBase;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.SelectionMode;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.skin.VirtualFlow;
import javafx.scene.input.ContextMenuEvent;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Rectangle;
import org.kordamp.ikonli.Ikon;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.BiPredicate;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * Tabla única de la app (doc 12 · 06): mismo estilo, estados, acciones por
 * fila, búsqueda y paginación en todas las pantallas. Lo que cambia entre
 * tablas son las columnas y las acciones.
 *
 * <pre>{@code
 * TablaDatos<InsumoResponse> tabla = TablaDatos.<InsumoResponse>nueva()
 *     .columnas(c -> c
 *         .dobleLinea("Insumo", InsumoResponse::nombre, InsumoResponse::descripcion).principal()
 *         .texto("Unidad", i -> i.unidadBase().simbolo()).ancho(80)
 *         .stock("Stock", InsumoResponse::stockActual, InsumoResponse::stockMinimo, i -> i.unidadBase().simbolo())
 *         .cantidad("Mínimo", InsumoResponse::stockMinimo, i -> i.unidadBase().simbolo()).prioridad(2)
 *         .estado("Estado", InsumoResponse::estado))
 *     .accionPrincipal(AccionFila.editar(this::editar))
 *     .accionContextual(AccionFila.<InsumoResponse>nueva("Merma / ajuste", Iconos.MERMA).roles(Roles.ALMACEN).ejecutar(this::irAMerma))
 *     .acciones(AccionFila.<InsumoResponse>nueva("Ver kardex", Iconos.KARDEX).ejecutar(this::verKardex),
 *               AccionFila.cambiarEstadoPorId(InsumoResponse::estado, InsumoResponse::id, ctrl::cambiarEstado))
 *     .escritura(Roles.ALMACEN)
 *     .origen(OrigenServidor.de((filtros, pageable) -> ctrl.listar(aFiltro(filtros), pageable)))
 *     .id(InsumoResponse::id)
 *     .sustantivo("insumo", "insumos")
 *     .vacio("Aún no hay insumos", "Registra el primero para controlar su stock.", botonNuevo)
 *     .conectar(barraFiltros, paginador);
 * pagina.alOcultar(tabla::cancelar);
 * }</pre>
 *
 * <h2>Comportamiento</h2>
 * <ul>
 *   <li><b>Origen local</b> ({@link OrigenLocal}): carga una vez con
 *       {@link Tareas}, filtra con {@code FilteredList} (búsqueda con
 *       {@link FiltroTexto} sobre {@link #busquedaPor}, o sobre las columnas
 *       de texto si no se indica, + {@link #filtroLocal}) y ordena con
 *       {@code SortedList}. Contador: "12 categorías" / "3 de 12 categorías".</li>
 *   <li><b>Origen servidor</b> ({@link OrigenServidor}): al cambiar filtros
 *       cancela la consulta anterior, vuelve a la página 1 y consulta; al
 *       cambiar de página consulta. El total va al {@link Paginador} y al
 *       contador ("134 insumos"). Sin paginador pide la primera página de
 *       {@value #TAMANO_SIN_PAGINADOR}.</li>
 *   <li><b>Estados</b>: primera carga → esqueleto; recargas → los datos se
 *       quedan y aparece una línea de progreso arriba; vacío sin filtros →
 *       {@link #vacio}; vacío con filtros → "sin resultados" con "Limpiar
 *       filtros"; error → {@link EstadoError} con "Reintentar" (si ya había
 *       datos, se conservan y sale un toast con "Reintentar").</li>
 *   <li><b>Acciones</b>: columna fija a la derecha con hasta 2 botones de
 *       ícono (principal y contextual) + "⋯" con el resto. Se resuelven por
 *       rol ({@link Permisos#permite}) y escritura ({@link #escritura}); si
 *       ninguna aplica, la columna no se agrega. Doble clic / Enter →
 *       principal; clic derecho o tecla de menú → todas; cualquier tecla que
 *       sea el {@code atajo()} de una acción (Supr → cambiar estado) la ejecuta.</li>
 *   <li><b>Sin acciones</b>: clic o Enter en una fila → {@link #alSeleccionarFila}.</li>
 *   <li><b>Prioridad de columnas</b>: {@link PrioridadColumnas} según el ancho.</li>
 *   <li><b>Alto</b>: mide su contenido (encabezado + filas, o el estado
 *       vacío/esqueleto/error) y no se estira más allá; si las filas no caben
 *       en el espacio disponible, el contenedor la encoge y aparece el scroll.</li>
 * </ul>
 *
 * <p>Cambios respecto del plan (doc 09-2 §1.9): {@code recargarYResaltar(Object id)}
 * se llama {@link #recargarYResaltarId(Object)} porque {@link #recargarYResaltar(Object)}
 * (de {@link ContextoAccion}, recibe la fila) tiene la misma firma borrada;
 * {@code vacio(...)} recibe título/texto/botón (o un nodo); el ordenamiento en
 * servidor se activa por columna con {@code ConfigColumnas.ordenServidor(propiedad)};
 * no existe la clase {@code Consulta} (se usan {@link Filtros} + {@link Pageable}).
 * La transición CSS del hover no se usa: JavaFX 23 no interpola
 * {@code -fx-background-color}.
 */
public final class TablaDatos<T> implements ContextoAccion<T> {

    /** Tamaño de página cuando la tabla de servidor no tiene {@link Paginador}. */
    public static final int TAMANO_SIN_PAGINADOR = 100;

    private static final PseudoClass INACTIVA = PseudoClass.getPseudoClass("inactiva");
    private static final double ALTO_FILA = 44;
    private static final double ALTO_FILA_DOBLE = 54;
    private static final double RADIO = 14;

    /** Alto mínimo para el estado vacío/esqueleto/error y para encoger una tabla larga. */
    private static final double ALTO_MINIMO = 160;

    /**
     * Nunca pide más alto mínimo que su contenido: con 1–2 filas mide exactamente encabezado +
     * filas (sin hueco debajo); con muchas, puede encogerse hasta {@link #ALTO_MINIMO} con scroll.
     */
    private final VBox raiz = new VBox() {
        @Override
        protected double computeMinHeight(double ancho) {
            return Math.min(ALTO_MINIMO, computePrefHeight(ancho));
        }
    };
    private final StackPane cuerpo = new StackPane();
    private final TableView<T> tabla = new TablaAjustada<>();
    private final ProgressBar progreso = new ProgressBar(ProgressBar.INDETERMINATE_PROGRESS);
    private final ObservableList<T> fuente = FXCollections.observableArrayList();
    private final FilteredList<T> filtrada = new FilteredList<>(fuente);
    private final SortedList<T> ordenada = new SortedList<>(filtrada);
    private final ObservableList<T> pagina = FXCollections.observableArrayList();
    private final ConfigColumnas<T> columnas = new ConfigColumnas<>();
    private final Map<TableColumn<T, ?>, ConfigColumnas.Definicion<T>> definicionPorColumna = new HashMap<>();
    private final List<AccionFila<T>> otras = new ArrayList<>();
    private final List<Function<T, String>> camposBusqueda = new ArrayList<>();
    private final Map<String, BiPredicate<T, Object>> filtrosLocales = new LinkedHashMap<>();

    private AccionFila<T> principal;
    private AccionFila<T> contextual;
    private String[] rolesEscritura;
    private OrigenDatos<T> origen;
    private Function<T, Object> id;
    private Node vacio;
    private String singular = "registro";
    private String plural = "registros";
    private Predicate<T> inactiva;
    private Consumer<T> alSeleccionar;
    private Consumer<List<T>> alCargar = l -> { };
    private BarraFiltros barra;
    private Paginador paginador;

    private ConjuntoAcciones<T> acciones = ConjuntoAcciones.resolver(null, null, List.of(), true, r -> true);
    private boolean construida;
    private boolean conectada;
    private boolean cargando;
    private boolean cargadaUnaVez;
    private boolean conError;
    private String mensajeError;
    private long totalServidor;
    private Tarea<?> tarea;
    private Object idPendiente;
    private ContextMenu menuAbierto;
    private int prioridadAplicada = -1;
    private Sort ultimoOrden = Sort.unsorted();

    private TablaDatos() {
        raiz.getStyleClass().add("dm-tabla");
        raiz.setMaxHeight(Region.USE_PREF_SIZE);
        cuerpo.getStyleClass().add("dm-tabla__cuerpo");
        cuerpo.setMinHeight(0);
        tabla.setMinHeight(0);
        VBox.setVgrow(cuerpo, Priority.ALWAYS);
        Rectangle recorte = new Rectangle();
        recorte.setArcWidth(RADIO * 2 - 2);
        recorte.setArcHeight(RADIO * 2 - 2);
        recorte.widthProperty().bind(cuerpo.widthProperty());
        recorte.heightProperty().bind(cuerpo.heightProperty());
        cuerpo.setClip(recorte);

        tabla.getStyleClass().add("dm-tabla__vista");
        tabla.getSelectionModel().setSelectionMode(SelectionMode.SINGLE);
        tabla.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        tabla.setPlaceholder(new Region());

        progreso.getStyleClass().add("dm-tabla__progreso");
        progreso.setMaxWidth(Double.MAX_VALUE);
        progreso.setMouseTransparent(true);
        progreso.setVisible(false);
        StackPane.setAlignment(progreso, Pos.TOP_CENTER);

        tabla.itemsProperty().addListener((o, a, b) -> {
            if (b != null) {
                b.addListener((javafx.collections.ListChangeListener<T>) c -> tabla.requestLayout());
            }
            tabla.requestLayout();
        });
        tabla.placeholderProperty().addListener((o, a, b) -> tabla.requestLayout());

        cuerpo.getChildren().addAll(tabla, progreso);
        raiz.getChildren().add(cuerpo);
    }

    public static <T> TablaDatos<T> nueva() {
        return new TablaDatos<>();
    }

    // ===== Configuración =====

    public TablaDatos<T> columnas(Consumer<ConfigColumnas<T>> config) {
        config.accept(columnas);
        return this;
    }

    /** Primer botón de ícono; también doble clic y Enter. */
    public TablaDatos<T> accionPrincipal(AccionFila<T> accion) {
        this.principal = accion;
        return this;
    }

    /** Segundo botón de ícono (la segunda acción más útil de esta tabla). */
    public TablaDatos<T> accionContextual(AccionFila<T> accion) {
        this.contextual = accion;
        return this;
    }

    /** Resto de acciones: van al menú "⋯" (las de peligro al final). */
    @SafeVarargs
    public final TablaDatos<T> acciones(AccionFila<T>... resto) {
        otras.addAll(Arrays.stream(resto).filter(Objects::nonNull).toList());
        return this;
    }

    /**
     * Roles con permiso de escritura en esta pantalla. Sin él, "Editar" pasa
     * a "Ver" y se ocultan las acciones que requieren escritura. Si no se
     * llama, cualquiera con sesión puede escribir.
     */
    public TablaDatos<T> escritura(String... roles) {
        this.rolesEscritura = roles == null ? new String[0] : roles;
        return this;
    }

    public TablaDatos<T> origen(OrigenDatos<T> origenDatos) {
        this.origen = Objects.requireNonNull(origenDatos, "origen");
        return this;
    }

    /** Campos en los que busca el texto de la barra (solo origen local). */
    @SafeVarargs
    public final TablaDatos<T> busquedaPor(Function<T, String>... campos) {
        camposBusqueda.addAll(Arrays.asList(campos));
        return this;
    }

    /**
     * Filtro en memoria para la clave de la {@link BarraFiltros} (solo origen
     * local). Se ignora cuando el valor es {@code null} o {@code false}.
     */
    public TablaDatos<T> filtroLocal(String clave, BiPredicate<T, Object> filtro) {
        filtrosLocales.put(clave, filtro);
        return this;
    }

    /** Identificador estable de la fila (para conservar selección y resaltar). */
    public TablaDatos<T> id(Function<T, ?> fn) {
        this.id = fn == null ? null : t -> fn.apply(t);
        return this;
    }

    /** Estado vacío cuando no hay registros (sin filtros). */
    public TablaDatos<T> vacio(String titulo, String texto, Boton accion) {
        this.vacio = EstadoVacio.sinDatos(titulo, texto, accion);
        return this;
    }

    public TablaDatos<T> vacio(Ikon icono, String titulo, String texto, Boton accion) {
        this.vacio = EstadoVacio.sinDatos(icono, titulo, texto, accion);
        return this;
    }

    /** Estado vacío propio (p. ej. un {@link EstadoVacio} ya armado). */
    public TablaDatos<T> vacio(Node estado) {
        this.vacio = estado;
        return this;
    }

    /** Para el contador: "1 categoría", "12 categorías". */
    public TablaDatos<T> sustantivo(String singularTexto, String pluralTexto) {
        this.singular = singularTexto;
        this.plural = pluralTexto;
        return this;
    }

    /**
     * Filas con texto apagado. Por defecto, las que tienen la primera columna
     * {@code estado} en {@code INACTIVO}.
     */
    public TablaDatos<T> filaInactivaSi(Predicate<T> condicion) {
        this.inactiva = condicion;
        return this;
    }

    /** Tablas sin acciones: clic (o Enter) en una fila (p. ej. abrir detalle en un drawer). */
    public TablaDatos<T> alSeleccionarFila(Consumer<T> accion) {
        this.alSeleccionar = accion;
        return this;
    }

    /** Tras cada carga correcta, con lo cargado (local: todo; servidor: la página). */
    public TablaDatos<T> alCargar(Consumer<List<T>> oyente) {
        this.alCargar = oyente == null ? l -> { } : oyente;
        return this;
    }

    /** Conecta barra y paginador (ambos opcionales) y hace la primera carga. */
    public TablaDatos<T> conectar(BarraFiltros barraFiltros, Paginador paginadorTabla) {
        asegurarConstruida();
        if (conectada) {
            throw new IllegalStateException("La tabla ya está conectada");
        }
        conectada = true;
        this.barra = barraFiltros;
        this.paginador = paginadorTabla;
        if (barra != null) {
            barra.alCambiar(f -> alCambiarFiltros());
        }
        if (paginador != null) {
            paginador.alCambiar(e -> {
                if (origen instanceof OrigenServidor<T>) {
                    recargar();
                }
            });
            boolean servidor = origen instanceof OrigenServidor<T>;
            paginador.setVisible(servidor);
            paginador.setManaged(servidor);
        }
        aplicarFiltroLocal();
        recargar();
        return this;
    }

    public TablaDatos<T> conectar(BarraFiltros barraFiltros) {
        return conectar(barraFiltros, null);
    }

    /** Sin barra ni paginador: solo hace la primera carga. */
    public TablaDatos<T> conectar() {
        return conectar(null, null);
    }

    // ===== Operaciones =====

    /** Vuelve a cargar (local) o consultar la página actual (servidor). */
    @Override
    public void recargar() {
        asegurarConstruida();
        if (origen == null) {
            throw new IllegalStateException("TablaDatos sin origen: llama a origen(...)");
        }
        if (origen instanceof OrigenServidor<T> s) {
            consultar(s);
        } else if (origen instanceof OrigenLocal<T> l) {
            cargar(l);
        }
    }

    /** Recarga y resalta la fila de ese registro (la usa {@code AccionFila.cambiarEstado}). */
    @Override
    public void recargarYResaltar(T item) {
        recargarYResaltarId(item == null ? null : idDe(item));
    }

    /** Recarga y, al terminar, hace scroll a la fila con ese id y la resalta. */
    public void recargarYResaltarId(Object idFila) {
        idPendiente = idFila;
        recargar();
    }

    /** Cancela la carga en curso (llamar desde {@code alOcultar} de la página). */
    public void cancelar() {
        if (tarea != null) {
            tarea.cancelar();
            tarea = null;
        }
        if (menuAbierto != null) {
            menuAbierto.hide();
        }
        cargando = false;
        progreso.setVisible(false);
        if (barra != null) {
            barra.setBuscando(false);
        }
    }

    /** Fila seleccionada (solo lectura). */
    public ReadOnlyObjectProperty<T> seleccionProperty() {
        return tabla.getSelectionModel().selectedItemProperty();
    }

    public T seleccion() {
        return tabla.getSelectionModel().getSelectedItem();
    }

    /** Filas que se ven ahora (filtradas y ordenadas en local; la página en servidor). */
    public List<T> elementos() {
        return List.copyOf(tabla.getItems());
    }

    /** Lleva el foco a la tabla (p. ej. tras Ctrl+F y Abajo). */
    public void enfocar() {
        tabla.requestFocus();
        if (tabla.getSelectionModel().isEmpty() && !tabla.getItems().isEmpty()) {
            tabla.getSelectionModel().selectFirst();
        }
    }

    public Node nodo() {
        asegurarConstruida();
        return raiz;
    }

    // ===== Construcción =====

    private void asegurarConstruida() {
        if (construida) {
            return;
        }
        construida = true;
        if (inactiva == null) {
            inactiva = columnas.inactivaPorDefecto();
        }
        if (camposBusqueda.isEmpty()) {
            camposBusqueda.addAll(columnas.textosBusqueda());
        }
        boolean puedeEscribir = rolesEscritura == null || Permisos.permite(rolesEscritura);
        acciones = ConjuntoAcciones.resolver(principal, contextual, otras, puedeEscribir, Permisos::permite);
        boolean servidor = origen instanceof OrigenServidor<T>;

        for (ConfigColumnas.Definicion<T> d : columnas.definiciones()) {
            TableColumn<T, T> col = d.crear();
            col.setSortable(servidor ? d.ordenServidor != null : d.ordenable);
            definicionPorColumna.put(col, d);
            tabla.getColumns().add(col);
        }
        if (!acciones.vacio()) {
            tabla.getColumns().add(columnaAcciones());
        }
        tabla.setFixedCellSize(columnas.conDosLineas() ? ALTO_FILA_DOBLE : ALTO_FILA);
        tabla.setRowFactory(t -> new Fila());

        if (servidor) {
            tabla.setItems(pagina);
            tabla.setSortPolicy(t -> {
                if (conectada && !ordenServidor().equals(ultimoOrden)) {
                    if (paginador != null) {
                        paginador.reiniciar();
                    }
                    recargar();
                }
                return true;
            });
        } else {
            ordenada.comparatorProperty().bind(tabla.comparatorProperty());
            tabla.setItems(ordenada);
            filtrada.predicateProperty().addListener((o, a, b) -> actualizarEstado());
        }
        tabla.addEventFilter(KeyEvent.KEY_PRESSED, this::alPulsarTecla);
        tabla.setOnContextMenuRequested(this::menuPorTeclado);
        tabla.widthProperty().addListener((o, a, w) -> aplicarPrioridades(w.doubleValue()));
        actualizarEstado();
    }

    private TableColumn<T, T> columnaAcciones() {
        TableColumn<T, T> col = new TableColumn<>("");
        col.getStyleClass().addAll("dm-col", "dm-col--acciones");
        double ancho = CeldaAcciones.anchoPara(acciones.huecos());
        col.setMinWidth(ancho);
        col.setPrefWidth(ancho);
        col.setMaxWidth(ancho);
        col.setResizable(false);
        col.setSortable(false);
        col.setReorderable(false);
        col.setCellValueFactory(f -> new javafx.beans.property.ReadOnlyObjectWrapper<>(f.getValue()));
        boolean p = acciones.principal() != null;
        boolean c = acciones.contextual() != null;
        boolean m = !acciones.otras().isEmpty();
        col.setCellFactory(x -> new CeldaAcciones<>(acciones::paraFila, this, p, c, m));
        return col;
    }

    private void aplicarPrioridades(double ancho) {
        int max = PrioridadColumnas.prioridadMaxima(ancho);
        if (max == prioridadAplicada) {
            return;
        }
        prioridadAplicada = max;
        definicionPorColumna.forEach((col, d) -> col.setVisible(PrioridadColumnas.visible(d.prioridad, ancho)));
    }

    // ===== Carga =====

    private void cargar(OrigenLocal<T> local) {
        cancelarTarea();
        iniciarCarga();
        Object seleccionPrevia = idDe(seleccion());
        tarea = Tareas.ejecutar(local::cargar, lista -> {
            fuente.setAll(lista);
            terminarCarga(seleccionPrevia);
            alCargar.accept(new ArrayList<>(fuente));
        }, this::alFallar);
    }

    private void consultar(OrigenServidor<T> servidor) {
        cancelarTarea();
        iniciarCarga();
        if (barra != null) {
            barra.setBuscando(true);
        }
        Filtros filtros = barra == null ? Filtros.VACIO : barra.valores();
        Pageable pageable = pageable();
        ultimoOrden = pageable.getSort();
        Object seleccionPrevia = idDe(seleccion());
        tarea = Tareas.ejecutar(() -> servidor.consultar(filtros, pageable), page -> {
            List<T> contenido = page == null ? List.of() : page.getContent();
            totalServidor = page == null ? 0 : page.getTotalElements();
            if (paginador != null) {
                paginador.setTotal(totalServidor);
            }
            if (contenido.isEmpty() && totalServidor > 0 && pageable.getPageNumber() > 0) {
                // La página quedó fuera de rango (p. ej. tras desactivar el último): el
                // paginador ya se movió a la última válida; se consulta de nuevo.
                tarea = null;
                consultar(servidor);
                return;
            }
            pagina.setAll(contenido);
            if (barra != null) {
                barra.setBuscando(false);
            }
            terminarCarga(seleccionPrevia);
            alCargar.accept(new ArrayList<>(contenido));
        }, this::alFallar);
    }

    private Pageable pageable() {
        EstadoPaginacion e = paginador != null ? paginador.estado() : EstadoPaginacion.inicial(TAMANO_SIN_PAGINADOR);
        return PageRequest.of(e.pagina(), e.tamano(), ordenServidor());
    }

    private Sort ordenServidor() {
        List<Sort.Order> orden = new ArrayList<>();
        for (TableColumn<T, ?> col : tabla.getSortOrder()) {
            ConfigColumnas.Definicion<T> d = definicionPorColumna.get(col);
            if (d != null && d.ordenServidor != null) {
                orden.add(col.getSortType() == TableColumn.SortType.DESCENDING
                        ? Sort.Order.desc(d.ordenServidor) : Sort.Order.asc(d.ordenServidor));
            }
        }
        return orden.isEmpty() ? Sort.unsorted() : Sort.by(orden);
    }

    private void iniciarCarga() {
        cargando = true;
        progreso.setVisible(cargadaUnaVez);
        actualizarEstado();
    }

    private void terminarCarga(Object seleccionPrevia) {
        tarea = null;
        cargando = false;
        cargadaUnaVez = true;
        conError = false;
        progreso.setVisible(false);
        actualizarEstado();
        if (seleccionPrevia != null) {
            int i = indiceDe(seleccionPrevia);
            if (i >= 0) {
                tabla.getSelectionModel().clearAndSelect(i);
            }
        }
        if (idPendiente != null) {
            Object resaltar = idPendiente;
            idPendiente = null;
            resaltarFila(resaltar);
        }
    }

    private void alFallar(Throwable error) {
        tarea = null;
        cargando = false;
        idPendiente = null;
        progreso.setVisible(false);
        if (barra != null) {
            barra.setBuscando(false);
        }
        mensajeError = error == null ? null : error.getMessage();
        if (cargadaUnaVez && !tabla.getItems().isEmpty()) {
            Toasts.error("No se pudo actualizar la lista"
                    + (mensajeError == null || mensajeError.isBlank() ? "" : ": " + mensajeError))
                    .accion("Reintentar", this::recargar);
            actualizarEstado();
            return;
        }
        conError = true;
        fuente.clear();
        pagina.clear();
        actualizarEstado();
    }

    private void cancelarTarea() {
        if (tarea != null) {
            tarea.cancelar();
            tarea = null;
        }
    }

    // ===== Filtros y estados =====

    private void alCambiarFiltros() {
        if (origen instanceof OrigenServidor<T>) {
            if (paginador != null) {
                paginador.reiniciar();
            }
            recargar();
        } else {
            aplicarFiltroLocal();
        }
    }

    private void aplicarFiltroLocal() {
        if (origen instanceof OrigenServidor<T>) {
            return;
        }
        Filtros f = barra == null ? Filtros.VACIO : barra.valores();
        filtrada.setPredicate(PredicadoLocal.de(f, camposBusqueda, filtrosLocales));
    }

    private void actualizarEstado() {
        if (!construida) {
            return;
        }
        boolean servidor = origen instanceof OrigenServidor<T>;
        boolean primera = cargando && !cargadaUnaVez;
        boolean hayFiltros = barra != null && barra.hayFiltrosActivos();
        EstadoVista e = servidor
                ? EstadoVista.servidor(primera, conError, totalServidor, hayFiltros)
                : EstadoVista.local(primera, conError, fuente.size(), filtrada.size());
        tabla.setPlaceholder(switch (e) {
            case ESQUELETO -> Esqueleto.tabla(8, Math.max(2, Math.min(5, columnas.definiciones().size())));
            case ERROR -> new EstadoError(mensajeError, this::recargar);
            case VACIO -> vacio != null ? vacio
                    : EstadoVacio.sinDatos(Iconos.INSUMO, "Aún no hay " + plural, null, null);
            case SIN_RESULTADOS -> EstadoVacio.sinResultados(
                    barra == null ? null : barra.valores().texto(), barra == null ? null : barra::limpiar);
            case DATOS -> new Region();
        });
        if (barra != null) {
            if (e == EstadoVista.ESQUELETO || e == EstadoVista.ERROR) {
                barra.setContador("");
            } else {
                barra.setContador(servidor
                        ? TextoContador.servidor(totalServidor, singular, plural)
                        : TextoContador.local(filtrada.size(), fuente.size(), singular, plural));
            }
        }
    }

    // ===== Resaltar =====

    private void resaltarFila(Object clave) {
        int indice = indiceDe(clave);
        if (indice < 0) {
            return;
        }
        tabla.getSelectionModel().clearAndSelect(indice);
        VirtualFlow<?> flujo = tabla.lookup(".virtual-flow") instanceof VirtualFlow<?> vf ? vf : null;
        if (flujo != null) {
            flujo.scrollTo(indice);
        } else {
            tabla.scrollTo(indice);
        }
        Platform.runLater(() -> {
            tabla.applyCss();
            tabla.layout();
            for (Node n : tabla.lookupAll(".table-row-cell")) {
                if (n instanceof TableRow<?> fila && fila.getIndex() == indice && !fila.isEmpty()) {
                    Movimiento.resaltar(fila);
                }
            }
        });
    }

    private int indiceDe(Object clave) {
        if (clave == null) {
            return -1;
        }
        List<T> items = tabla.getItems();
        for (int i = 0; i < items.size(); i++) {
            if (Objects.equals(clave, idDe(items.get(i)))) {
                return i;
            }
        }
        return -1;
    }

    private Object idDe(T item) {
        if (item == null) {
            return null;
        }
        return id == null ? item : id.apply(item);
    }

    // ===== Interacción =====

    private boolean hayAcciones() {
        return !acciones.vacio();
    }

    private void ejecutarPrincipal(T item) {
        if (item == null) {
            return;
        }
        if (!hayAcciones()) {
            if (alSeleccionar != null) {
                alSeleccionar.accept(item);
            }
            return;
        }
        AccionFila<T> p = acciones.paraFila(item).principal();
        if (p != null) {
            p.ejecutar(item, this);
        }
    }

    private void alPulsarTecla(KeyEvent e) {
        T item = seleccion();
        if (item == null || tabla.getEditingCell() != null
                || e.isControlDown() || e.isAltDown() || e.isMetaDown()) {
            return;
        }
        if (e.getCode() == KeyCode.ENTER) {
            ejecutarPrincipal(item);
            e.consume();
            return;
        }
        acciones.paraFila(item).conAtajo(e.getCode()).ifPresent(a -> {
            a.ejecutar(item, this);
            e.consume();
        });
    }

    private void mostrarMenu(T item, Node ancla, double x, double y) {
        BotonesFila<T> b = acciones.paraFila(item);
        if (b.vacio()) {
            return;
        }
        if (menuAbierto != null) {
            menuAbierto.hide();
        }
        menuAbierto = MenuAcciones.crear(b.todas(), item, this);
        menuAbierto.show(ancla, x, y);
    }

    private void menuPorTeclado(ContextMenuEvent e) {
        if (!e.isKeyboardTrigger()) {
            return;
        }
        T item = seleccion();
        if (item == null) {
            return;
        }
        int indice = tabla.getSelectionModel().getSelectedIndex();
        Node ancla = tabla;
        for (Node n : tabla.lookupAll(".table-row-cell")) {
            if (n instanceof TableRow<?> fila && fila.getIndex() == indice) {
                ancla = fila;
            }
        }
        Bounds b = ancla.localToScreen(ancla.getBoundsInLocal());
        if (b != null) {
            mostrarMenu(item, ancla, b.getMinX() + 24, b.getMaxY());
        }
        e.consume();
    }

    private static boolean desdeBoton(EventTarget destino) {
        Node n = destino instanceof Node nodo ? nodo : null;
        while (n != null) {
            if (n instanceof ButtonBase) {
                return true;
            }
            if (n instanceof TableRow<?>) {
                return false;
            }
            n = n.getParent();
        }
        return false;
    }

    /** Fila con pseudo-clase {@code :inactiva}, doble clic y menú contextual. */
    private final class Fila extends TableRow<T> {

        Fila() {
            getStyleClass().add("dm-tabla__fila");
            addEventHandler(MouseEvent.MOUSE_CLICKED, this::alClic);
            setOnContextMenuRequested(e -> {
                if (isEmpty() || getItem() == null || !hayAcciones()) {
                    return;
                }
                tabla.getSelectionModel().clearAndSelect(getIndex());
                mostrarMenu(getItem(), this, e.getScreenX(), e.getScreenY());
                e.consume();
            });
        }

        private void alClic(MouseEvent e) {
            if (isEmpty() || getItem() == null || e.getButton() != MouseButton.PRIMARY || desdeBoton(e.getTarget())) {
                return;
            }
            if (hayAcciones()) {
                if (e.getClickCount() == 2) {
                    ejecutarPrincipal(getItem());
                }
            } else if (e.getClickCount() == 1 && alSeleccionar != null) {
                alSeleccionar.accept(getItem());
            }
        }

        @Override
        protected void updateItem(T item, boolean vacia) {
            super.updateItem(item, vacia);
            pseudoClassStateChanged(INACTIVA, !vacia && item != null && inactiva != null && inactiva.test(item));
        }
    }

    /**
     * {@code TableView} cuyo alto preferido es el de su contenido: encabezado
     * + filas (alto fijo), o el placeholder (vacío, esqueleto, error) si no hay
     * filas. Así la tarjeta de la tabla no deja espacio vacío debajo.
     */
    private static final class TablaAjustada<T> extends TableView<T> {

        @Override
        protected double computePrefHeight(double ancho) {
            Node encabezado = lookup(".column-header-background");
            double alto = encabezado == null ? 0 : encabezado.prefHeight(-1);
            int filas = getItems() == null ? 0 : getItems().size();
            if (filas > 0 && getFixedCellSize() > 0) {
                alto += filas * getFixedCellSize();
            } else if (filas == 0 && getPlaceholder() != null) {
                Node region = lookup(".placeholder");   // contenedor del skin, con su padding
                alto += (region != null ? region : getPlaceholder()).prefHeight(ancho);
            }
            return snappedTopInset() + alto + snappedBottomInset();
        }
    }
}
