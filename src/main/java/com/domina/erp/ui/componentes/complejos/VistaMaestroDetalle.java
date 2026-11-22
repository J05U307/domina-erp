package com.domina.erp.ui.componentes.complejos;

import com.domina.erp.ui.componentes.basicos.Boton;
import com.domina.erp.ui.componentes.entradas.CampoBusqueda;
import com.domina.erp.ui.componentes.estados.EstadoError;
import com.domina.erp.ui.componentes.estados.EstadoVacio;
import com.domina.erp.ui.componentes.estados.Esqueleto;
import com.domina.erp.ui.componentes.tabla.FiltroTexto;
import com.domina.erp.ui.infra.Tarea;
import com.domina.erp.ui.infra.Tareas;
import com.domina.erp.ui.tema.Iconos;
import com.domina.erp.ui.tema.Movimiento;
import com.domina.erp.ui.tema.Tokens;
import javafx.application.Platform;
import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.SplitPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Rectangle;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.BiFunction;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Lista a la izquierda (buscador, filtros, lista, "Cargar más") y detalle a
 * la derecha, que se vuelve a crear al seleccionar y entra con animación.
 * Sin selección muestra un {@link EstadoVacio} ("Elige un elemento").
 *
 * <p>Origen local ({@link #origenLocal}, la búsqueda filtra en memoria con
 * {@link FiltroTexto}) o servidor ({@link #origenServidor}, se pide la página
 * 0 con el texto buscado y "Cargar más" agrega las siguientes). Toda carga
 * va por {@link Tareas} y cancela la anterior.
 *
 * <p>Cambios sin guardar en el detalle: {@link #confirmarCambio} veta el
 * cambio de selección hecho por el usuario hasta que la pantalla confirme
 * (p. ej. "Guardar / Descartar / Seguir editando"), y
 * {@link #conservarDetalleSi} evita que una recarga (F5, filtros, guardar)
 * rehaga el detalle mientras tenga cambios.</p>
 *
 * <pre>{@code
 * VistaMaestroDetalle<ProductoResponse> vista = new VistaMaestroDetalle<ProductoResponse>()
 *     .celda(p -> new Label(p.nombre()))
 *     .id(ProductoResponse::id)
 *     .busquedaPor(ProductoResponse::nombre)
 *     .origenLocal(() -> ctrl.listar())
 *     .detalle(p -> new PanelProducto(p).nodo())
 *     .sinSeleccion("Elige un producto", "Verás sus variantes y su receta.");
 * vista.recargar();
 * }</pre>
 */
public final class VistaMaestroDetalle<M> {

    public static final double ANCHO_LISTA = 340;
    public static final double ANCHO_MINIMO_LISTA = 280;
    private static final int TAMANO_PAGINA = 30;
    private static final double ALTO_FILA_INICIAL = 48;
    private static final double RADIO_LISTA = 10;

    private final SplitPane split = new SplitPane();
    private final CampoBusqueda busqueda = new CampoBusqueda("Buscar…");
    private final StackPane zonaFiltros = new StackPane();
    private final ObservableList<M> items = FXCollections.observableArrayList();
    private final ListView<M> lista = new ListView<>(items);
    private final StackPane centroLista = new StackPane();
    private final Boton botonMas = Boton.secundario("Cargar más", Iconos.CHEVRON_ABAJO);
    private final StackPane zonaPie = new StackPane();
    private final StackPane zonaDetalle = new StackPane();
    private final CargaPaginada<M> paginada = new CargaPaginada<>(TAMANO_PAGINA);

    private Function<M, Node> celda = m -> new Label(String.valueOf(m));
    private Function<M, Node> detalle;
    private Function<M, Object> id;
    private Supplier<List<M>> origenLocal;
    private BiFunction<String, Pageable, Page<M>> origenServidor;
    private List<Function<M, String>> camposBusqueda = new ArrayList<>();
    private List<M> todos = List.of();
    private String tituloVacio = "Aún no hay elementos";
    private String textoVacio = null;
    private String tituloSinSeleccion = "Elige un elemento";
    private String textoSinSeleccion = "El detalle aparecerá aquí.";
    private Tarea<?> cargaEnCurso;
    private Object idPorSeleccionar;
    private boolean ajustandoSeleccion;
    private boolean anchoAplicado;
    private double altoFila = ALTO_FILA_INICIAL;
    private Consumer<Runnable> confirmarCambio;
    private BooleanSupplier conservarDetalle = () -> false;
    private M mostrado;

    public VistaMaestroDetalle() {
        split.getStyleClass().add("dm-maestro-detalle");

        busqueda.control().getStyleClass().add("dm-maestro-detalle__busqueda");
        zonaFiltros.getStyleClass().add("dm-maestro-detalle__filtros");
        zonaFiltros.setVisible(false);
        zonaFiltros.setManaged(false);

        lista.getStyleClass().add("dm-maestro-detalle__lista");
        lista.setCellFactory(v -> new CeldaMaestro());
        lista.setFixedCellSize(-1);
        // La lista mide sus filas (no se estira con pocos elementos); con muchas,
        // la columna llega al alto disponible y la lista hace scroll.
        lista.setMinHeight(ALTO_FILA_INICIAL + 2);
        items.addListener((javafx.collections.ListChangeListener<M>) c -> ajustarAltoLista());
        lista.insetsProperty().addListener((o, a, b) -> ajustarAltoLista());
        ajustarAltoLista();
        // Esquinas redondeadas (radio md): el fondo de las celdas y la barra de scroll no se salen.
        Rectangle recorte = new Rectangle();
        recorte.setArcWidth(2 * RADIO_LISTA);
        recorte.setArcHeight(2 * RADIO_LISTA);
        recorte.widthProperty().bind(lista.widthProperty());
        recorte.heightProperty().bind(lista.heightProperty());
        lista.setClip(recorte);
        centroLista.getChildren().add(lista);
        VBox.setVgrow(centroLista, Priority.ALWAYS);

        botonMas.anchoCompleto();
        botonMas.alPulsar(this::cargarMas);
        botonMas.setVisible(false);
        botonMas.setManaged(false);
        zonaPie.setVisible(false);
        zonaPie.setManaged(false);

        VBox izquierda = new VBox(Tokens.ESPACIO_SM, busqueda.nodo(), zonaFiltros, centroLista, botonMas, zonaPie);
        izquierda.getStyleClass().add("dm-maestro-detalle__izquierda");
        izquierda.setPadding(new Insets(Tokens.ESPACIO_MD));
        izquierda.setMaxHeight(Region.USE_PREF_SIZE);
        // Columna transparente: el panel blanco mide su contenido y no llega al fondo si sobra alto.
        VBox columna = new VBox(izquierda);
        columna.getStyleClass().add("dm-maestro-detalle__columna");
        columna.setFillWidth(true);
        columna.setMinWidth(ANCHO_MINIMO_LISTA);
        columna.setPrefWidth(ANCHO_LISTA);

        zonaDetalle.getStyleClass().add("dm-maestro-detalle__derecha");
        zonaDetalle.setMinWidth(320);
        split.getItems().addAll(columna, zonaDetalle);
        SplitPane.setResizableWithParent(columna, false);
        split.widthProperty().addListener((o, a, ancho) -> fijarAncho(ancho.doubleValue()));

        busqueda.textoBuscadoProperty().addListener((o, a, texto) -> alBuscar());
        lista.getSelectionModel().selectedItemProperty().addListener((o, a, elegido) -> {
            if (ajustandoSeleccion) {
                return;
            }
            if (confirmarCambio != null && mostrado != null && !mismoId(mostrado, elegido)) {
                vetarCambio(mostrado, elegido);
                return;
            }
            mostrarDetalle(elegido);
        });
        mostrarDetalle(null);
    }

    // ---------------------------------------------------------------- configuración

    /** Cómo se dibuja cada elemento en la lista. */
    public VistaMaestroDetalle<M> celda(Function<M, Node> fabrica) {
        this.celda = fabrica;
        lista.refresh();
        return this;
    }

    /** Panel de la derecha; se vuelve a crear cada vez que se selecciona un elemento. */
    public VistaMaestroDetalle<M> detalle(Function<M, Node> fabrica) {
        this.detalle = fabrica;
        return this;
    }

    /** Identificador de cada elemento (para conservar la selección al recargar). */
    public VistaMaestroDetalle<M> id(Function<M, Object> fn) {
        this.id = fn;
        return this;
    }

    /** Campos de texto contra los que filtra el origen local. */
    @SafeVarargs
    public final VistaMaestroDetalle<M> busquedaPor(Function<M, String>... campos) {
        this.camposBusqueda = new ArrayList<>(List.of(campos));
        return this;
    }

    public VistaMaestroDetalle<M> placeholderBusqueda(String texto) {
        busqueda.control().setPromptText(texto);
        return this;
    }

    /** Origen en memoria: se carga una vez y la búsqueda filtra sin ir al servidor. */
    public VistaMaestroDetalle<M> origenLocal(Supplier<List<M>> origen) {
        this.origenLocal = origen;
        this.origenServidor = null;
        busqueda.sinEspera();
        return this;
    }

    /** Origen servidor: {@code (textoBuscado, pagina) -> Page}; incluye "Cargar más". */
    public VistaMaestroDetalle<M> origenServidor(BiFunction<String, Pageable, Page<M>> origen) {
        this.origenServidor = origen;
        this.origenLocal = null;
        return this;
    }

    /** Estado vacío de la lista (sin elementos). */
    public VistaMaestroDetalle<M> vacio(String titulo, String texto) {
        this.tituloVacio = titulo;
        this.textoVacio = texto;
        return this;
    }

    /** Texto del panel derecho sin selección. */
    public VistaMaestroDetalle<M> sinSeleccion(String titulo, String texto) {
        this.tituloSinSeleccion = titulo;
        this.textoSinSeleccion = texto;
        if (lista.getSelectionModel().getSelectedItem() == null) {
            mostrarDetalle(null);
        }
        return this;
    }

    /**
     * Pregunta antes de cambiar de elemento: al elegir otro, la selección
     * vuelve al actual y se llama a {@code confirmar} con la acción que hace
     * el cambio; la pantalla la ejecuta (tras guardar o descartar) o no
     * (seguir editando). Si no hay nada que preguntar, debe ejecutarla ya.
     */
    public VistaMaestroDetalle<M> confirmarCambio(Consumer<Runnable> confirmar) {
        this.confirmarCambio = confirmar;
        return this;
    }

    /**
     * Mientras {@code condicion} sea verdadera, una recarga no rehace el
     * detalle mostrado (aunque cambien los datos de la lista), para no perder
     * lo que se está editando.
     */
    public VistaMaestroDetalle<M> conservarDetalleSi(BooleanSupplier condicion) {
        this.conservarDetalle = condicion == null ? () -> false : condicion;
        return this;
    }

    /** Zona entre el buscador y la lista para chips o combos de filtro. */
    public VistaMaestroDetalle<M> setFiltros(Node filtros) {
        zonaFiltros.getChildren().setAll(filtros);
        zonaFiltros.setVisible(filtros != null);
        zonaFiltros.setManaged(filtros != null);
        return this;
    }

    /** Zona bajo la lista (p. ej. el botón "Nuevo producto"). */
    public VistaMaestroDetalle<M> setPie(Node pie) {
        zonaPie.getChildren().setAll(pie);
        zonaPie.setVisible(pie != null);
        zonaPie.setManaged(pie != null);
        return this;
    }

    // ---------------------------------------------------------------- carga

    /** Vuelve a cargar conservando la selección si el elemento sigue existiendo. */
    public void recargar() {
        idPorSeleccionar = idSeleccionado();
        cargar();
    }

    /** Recarga y selecciona el elemento con ese id (p. ej. el recién creado). */
    public void recargarYSeleccionar(Object idElemento) {
        idPorSeleccionar = idElemento;
        cargar();
    }

    /** Selecciona el elemento visible con ese id, si existe. */
    public void seleccionar(Object idElemento) {
        if (id == null) {
            return;
        }
        for (M m : items) {
            if (Objects.equals(id.apply(m), idElemento)) {
                lista.getSelectionModel().select(m);
                mostrarEnLista(m);
                return;
            }
        }
    }

    public void limpiarSeleccion() {
        lista.getSelectionModel().clearSelection();
    }

    public ReadOnlyObjectProperty<M> seleccionProperty() {
        return lista.getSelectionModel().selectedItemProperty();
    }

    public M seleccion() {
        return lista.getSelectionModel().getSelectedItem();
    }

    private void cargar() {
        cancelar();
        mostrarEstado(Esqueleto.lineas(8));
        busqueda.buscandoProperty().set(true);
        if (origenServidor != null) {
            paginada.reiniciar();
            pedirPagina(false);
        } else if (origenLocal != null) {
            cargaEnCurso = Tareas.ejecutar(origenLocal::get, datos -> {
                busqueda.buscandoProperty().set(false);
                todos = datos == null ? List.of() : datos;
                aplicarFiltroLocal();
            }, this::alFallar);
        }
    }

    private void cargarMas() {
        if (origenServidor == null || !paginada.hayMas()) {
            return;
        }
        idPorSeleccionar = idSeleccionado();
        cancelar();
        botonMas.cargando(true);
        pedirPagina(true);
    }

    private void pedirPagina(boolean agregando) {
        int pagina = paginada.paginaAPedir();
        String texto = busqueda.textoBuscado();
        cargaEnCurso = Tareas.ejecutar(
                () -> origenServidor.apply(texto, PageRequest.of(pagina, paginada.tamano())),
                resultado -> {
                    busqueda.buscandoProperty().set(false);
                    botonMas.cargando(false);
                    if (!paginada.aplicar(pagina, resultado.getContent(), resultado.hasNext())) {
                        return;
                    }
                    publicar(paginada.elementos(), agregando);
                    botonMas.setVisible(paginada.hayMas());
                    botonMas.setManaged(paginada.hayMas());
                },
                e -> {
                    botonMas.cargando(false);
                    if (agregando) {
                        busqueda.buscandoProperty().set(false);
                        com.domina.erp.ui.infra.Errores.mostrar(e);
                    } else {
                        alFallar(e);
                    }
                });
    }

    private void alFallar(Throwable error) {
        busqueda.buscandoProperty().set(false);
        String mensaje = Tareas.desenvolver(error).getMessage();
        mostrarEstado(new EstadoError(mensaje, this::recargar));
        botonMas.setVisible(false);
        botonMas.setManaged(false);
    }

    /** Cancela la carga en curso (llamar desde {@code alOcultar} de la página). */
    public void cancelar() {
        if (cargaEnCurso != null) {
            cargaEnCurso.cancelar();
            cargaEnCurso = null;
        }
        botonMas.cargando(false);
    }

    private void alBuscar() {
        if (origenServidor != null) {
            idPorSeleccionar = idSeleccionado();
            cargar();
        } else if (origenLocal != null) {
            idPorSeleccionar = idSeleccionado();
            aplicarFiltroLocal();
        }
    }

    private void aplicarFiltroLocal() {
        String q = busqueda.textoBuscado();
        List<M> filtrados = new ArrayList<>();
        for (M m : todos) {
            if (camposBusqueda.isEmpty() || FiltroTexto.coincide(q,
                    camposBusqueda.stream().map(f -> f.apply(m)).toArray(String[]::new))) {
                filtrados.add(m);
            }
        }
        botonMas.setVisible(false);
        botonMas.setManaged(false);
        publicar(filtrados, false);
    }

    /** Pone los elementos en la lista, restaura la selección y elige el estado a mostrar. */
    private void publicar(List<M> datos, boolean mantenerDetalle) {
        ajustandoSeleccion = true;
        M anterior = lista.getSelectionModel().getSelectedItem();
        items.setAll(datos);
        M elegido = null;
        if (idPorSeleccionar != null && id != null) {
            for (M m : datos) {
                if (Objects.equals(id.apply(m), idPorSeleccionar)) {
                    elegido = m;
                    break;
                }
            }
        }
        if (elegido != null) {
            lista.getSelectionModel().select(elegido);
            mostrarEnLista(elegido);
        } else {
            lista.getSelectionModel().clearSelection();
        }
        ajustandoSeleccion = false;
        idPorSeleccionar = null;
        // Se rehace el detalle solo si cambió el elemento (o su contenido tras recargar),
        // salvo que tenga cambios sin guardar: entonces se conserva tal cual.
        boolean igual = mantenerDetalle && elegido != null && elegido == anterior;
        boolean conservar = mostrado != null && conservarDetalle.getAsBoolean();
        if (conservar) {
            seleccionarSinDetalle(mostrado);
        } else if (!igual && (elegido != null || anterior != null)) {
            mostrarDetalle(elegido);
        }
        if (datos.isEmpty()) {
            String q = busqueda.textoBuscado();
            mostrarEstado(q == null || q.isBlank()
                    ? EstadoVacio.sinDatos(tituloVacio, textoVacio, null)
                    : EstadoVacio.sinResultados(q, busqueda::limpiar));
        } else {
            mostrarEstado(lista);
        }
    }

    private Object idSeleccionado() {
        M m = lista.getSelectionModel().getSelectedItem();
        return m == null || id == null ? null : id.apply(m);
    }

    private void mostrarEstado(Node nodo) {
        if (centroLista.getChildren().size() != 1 || centroLista.getChildren().get(0) != nodo) {
            centroLista.getChildren().setAll(nodo);
        }
    }

    private boolean mismoId(M a, M b) {
        if (a == null || b == null) {
            return a == b;
        }
        return id == null ? a == b : Objects.equals(id.apply(a), id.apply(b));
    }

    /** Devuelve la selección al elemento mostrado y pide confirmación para pasar a {@code elegido}. */
    private void vetarCambio(M actual, M elegido) {
        // No se cambia la selección dentro de su propio aviso: se hace en el siguiente ciclo.
        Platform.runLater(() -> {
            seleccionarSinDetalle(actual);
            confirmarCambio.accept(() -> {
                if (elegido == null) {
                    ajustandoSeleccion = true;
                    lista.getSelectionModel().clearSelection();
                    ajustandoSeleccion = false;
                    mostrarDetalle(null);
                    return;
                }
                M vigente = buscarPorId(elegido);
                if (vigente == null) {
                    return;
                }
                seleccionarSinDetalle(vigente);
                mostrarEnLista(vigente);
                mostrarDetalle(vigente);
            });
        });
    }

    /** El elemento de la lista con el mismo id ({@code null} si ya no está). */
    private M buscarPorId(M m) {
        for (M x : items) {
            if (mismoId(x, m)) {
                return x;
            }
        }
        return null;
    }

    private void seleccionarSinDetalle(M m) {
        ajustandoSeleccion = true;
        try {
            M vigente = m == null ? null : buscarPorId(m);
            if (vigente == null) {
                lista.getSelectionModel().clearSelection();
            } else {
                lista.getSelectionModel().select(vigente);
            }
        } finally {
            ajustandoSeleccion = false;
        }
    }

    private void mostrarDetalle(M elegido) {
        mostrado = elegido == null || detalle == null ? null : elegido;
        Node contenido;
        if (elegido == null || detalle == null) {
            contenido = EstadoVacio.sinDatos(Iconos.OJO, tituloSinSeleccion, textoSinSeleccion, null);
        } else {
            contenido = detalle.apply(elegido);
        }
        zonaDetalle.getChildren().setAll(contenido);
        Movimiento.entrar(contenido);
    }

    /** Alto preferido de la lista = filas visibles × alto de fila (medido en las celdas). */
    private void ajustarAltoLista() {
        Insets in = lista.getInsets();
        double bordes = in == null ? 2 : in.getTop() + in.getBottom();
        lista.setPrefHeight(Math.max(1, items.size()) * altoFila + Math.max(2, bordes));
    }

    private void fijarAncho(double total) {
        if (anchoAplicado || total <= 0) {
            return;
        }
        anchoAplicado = true;
        split.setDividerPositions(Math.min(0.6, ANCHO_LISTA / total));
        Platform.runLater(() -> split.setDividerPositions(Math.min(0.6, ANCHO_LISTA / split.getWidth())));
    }

    public Node nodo() {
        return split;
    }

    public SplitPane split() {
        return split;
    }

    public CampoBusqueda campoBusqueda() {
        return busqueda;
    }

    // ---------------------------------------------------------------- celda

    private final class CeldaMaestro extends ListCell<M> {
        CeldaMaestro() {
            getStyleClass().add("dm-maestro-detalle__celda");
            heightProperty().addListener((o, a, alto) -> {
                double h = alto.doubleValue();
                if (!isEmpty() && getItem() != null && h > altoFila + 0.5) {
                    altoFila = h;
                    // Alto fijo = el medido: las celdas vacías no miden 0 y el VirtualFlow no avisa
                    // "index exceeds maxCellCount" al rellenar el hueco tras una recarga.
                    lista.setFixedCellSize(altoFila);
                    ajustarAltoLista();
                }
            });
        }

        @Override
        protected void updateItem(M item, boolean vacia) {
            super.updateItem(item, vacia);
            setText(null);
            setGraphic(vacia || item == null ? null : celda.apply(item));
        }

        /**
         * Las celdas vacías miden lo mismo que una fila: con alto 0 el
         * {@code VirtualFlow} no avanza al rellenar el hueco y avisa
         * "index exceeds maxCellCount".
         */
        @Override
        protected double computePrefHeight(double ancho) {
            if (isEmpty() || getItem() == null) {
                return altoFila;
            }
            return super.computePrefHeight(ancho);
        }
    }

    /**
     * Desplaza la lista lo mínimo para que el elemento se vea.
     * {@code ListView.scrollTo} lo pone ARRIBA del todo: como la lista mide
     * justo sus filas, los elementos anteriores quedaban fuera de la vista y
     * parecía que se habían borrado.
     */
    private void mostrarEnLista(M elemento) {
        int i = lista.getItems().indexOf(elemento);
        if (i < 0) {
            return;
        }
        if (lista.lookup(".virtual-flow") instanceof javafx.scene.control.skin.VirtualFlow<?> flujo) {
            flujo.scrollTo(i);
        } else {
            lista.scrollTo(i);
        }
    }

}
