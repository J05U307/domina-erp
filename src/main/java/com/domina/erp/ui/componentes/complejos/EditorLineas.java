package com.domina.erp.ui.componentes.complejos;

import com.domina.erp.shared.exception.DetalleError;
import com.domina.erp.shared.exception.NegocioException;
import com.domina.erp.ui.componentes.basicos.Boton;
import com.domina.erp.ui.componentes.basicos.Tamano;
import com.domina.erp.ui.componentes.basicos.Tono;
import com.domina.erp.ui.componentes.bloques.Alerta;
import com.domina.erp.ui.componentes.entradas.CampoCantidad;
import com.domina.erp.ui.componentes.entradas.CampoMoneda;
import com.domina.erp.ui.componentes.entradas.ComboBuscable;
import com.domina.erp.ui.componentes.entradas.Entrada;
import com.domina.erp.ui.componentes.estados.EstadoVacio;
import com.domina.erp.ui.componentes.overlays.Toasts;
import com.domina.erp.ui.infra.Formato;
import com.domina.erp.ui.tema.Iconos;
import com.domina.erp.ui.tema.Movimiento;
import com.domina.erp.ui.tema.Tokens;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ListChangeListener;
import javafx.collections.ObservableList;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.css.PseudoClass;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.Tooltip;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;
import java.util.function.Function;

/**
 * Tabla editable para los detalles de un documento (receta, compra, venta,
 * pagos). Es dueña de su propia {@link ObservableList}.
 *
 * <p><b>Setters inmutables.</b> Como {@code T} suele ser un {@code record},
 * los setters son {@code BiFunction<T, V, T>}: reciben la línea y el valor
 * nuevo y devuelven la línea resultante, que reemplaza a la anterior en la
 * lista. Con un bean mutable basta {@code (l, v) -> { l.setCantidad(v); return l; }}.
 *
 * <p><b>Teclado.</b> Clic (o foco) en una celda editable abre su campo
 * ({@link CampoCantidad}, {@link CampoMoneda} o {@link ComboBuscable});
 * Enter o Tab confirman y pasan a la siguiente celda editable
 * (Mayús+Tab retrocede), Esc cancela.
 *
 * <pre>{@code
 * EditorLineas<LineaReceta> editor = new EditorLineas<LineaReceta>()
 *     .texto("Insumo", LineaReceta::insumo)
 *     .cantidadEditable("Cantidad", LineaReceta::cantidad,
 *         (l, v) -> l.conCantidad(v), LineaReceta::unidad)
 *     .conStepper(LineaReceta::cantidad, (l, v) -> l.conCantidad(v))
 *     .agregarCon(comboInsumos, i -> new LineaReceta(i, BigDecimal.ONE))
 *     .unico(l -> l.idInsumo())
 *     .totales(ls -> List.of(new EditorLineas.Total("Costo", Formato.moneda(costo(ls)))))
 *     .vacio("Sin insumos", "Agrega el primer insumo con el buscador.");
 * if (editor.validar(l -> l.cantidad().signum() > 0 ? null : "Cantidad mayor a 0")) { ... }
 * }</pre>
 */
public final class EditorLineas<T> {

    /** Un total de la fila fija de abajo (p. ej. "Subtotal", "S/ 12.50"). */
    public record Total(String etiqueta, String valor) {
    }

    private static final PseudoClass ERROR = PseudoClass.getPseudoClass("error");
    private static final double ALTO_FILA = 46;
    private static final double ALTO_CABECERA = 40;
    private static final double ALTO_VACIO = 190;
    private static final String EDITABLE = "dm-editable";

    private final ObservableList<T> lineas = FXCollections.observableArrayList();
    private final TableView<T> tabla = new TableView<>(lineas);
    private final TableColumn<T, Void> colPapelera = new TableColumn<>();
    private final Map<Integer, String> errores = new HashMap<>();
    private final List<Runnable> oyentes = new ArrayList<>();
    private final Alerta alerta = Alerta.de(Tono.PELIGRO);
    private final HBox barra = new HBox(Tokens.ESPACIO_SM);
    private final HBox totalesCaja = new HBox(Tokens.ESPACIO_XL);
    private final VBox raiz = new VBox(Tokens.ESPACIO_SM);

    private Function<T, Object> clave;
    private Function<T, String> validadorLinea;
    private Function<List<T>, List<Total>> calculadorTotales;
    private boolean soloLectura;
    private int filasMaximas;

    public EditorLineas() {
        raiz.getStyleClass().add("dm-editor-lineas");
        tabla.getStyleClass().add("dm-editor-lineas__tabla");
        tabla.setEditable(true);
        tabla.setFixedCellSize(ALTO_FILA);
        tabla.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        tabla.setMinHeight(170);
        tabla.setPrefHeight(300);
        tabla.setPlaceholder(EstadoVacio.sinDatos("Sin líneas", "Agrega la primera con el buscador de arriba.", null));
        tabla.setRowFactory(tv -> new FilaEditor());

        colPapelera.setSortable(false);
        colPapelera.setResizable(false);
        colPapelera.setMinWidth(56);
        colPapelera.setMaxWidth(56);
        colPapelera.setCellFactory(c -> new CeldaPapelera());
        tabla.getColumns().add(colPapelera);

        barra.setAlignment(Pos.CENTER_LEFT);
        barra.getStyleClass().add("dm-editor-lineas__barra");
        barra.setVisible(false);
        barra.setManaged(false);

        totalesCaja.getStyleClass().add("dm-editor-lineas__totales");
        totalesCaja.setAlignment(Pos.CENTER_RIGHT);
        totalesCaja.setVisible(false);
        totalesCaja.setManaged(false);

        VBox.setVgrow(tabla, Priority.ALWAYS);
        raiz.getChildren().addAll(alerta, barra, tabla, totalesCaja);

        lineas.addListener((ListChangeListener<T>) this::alCambiarLista);
    }

    // ---------------------------------------------------------------- columnas

    /** Columna de texto de solo lectura. */
    public EditorLineas<T> texto(String titulo, Function<T, String> getter) {
        TableColumn<T, String> c = columna(titulo, getter, 220);
        c.setCellFactory(col -> new CeldaTexto<>(s -> s == null ? "" : s, Pos.CENTER_LEFT));
        return agregar(c);
    }

    /** Columna de cantidad con su unidad ("250 g") de solo lectura. */
    public EditorLineas<T> cantidad(String titulo, Function<T, BigDecimal> getter, Function<T, String> unidad) {
        TableColumn<T, BigDecimal> c = columna(titulo, getter, 130);
        c.setCellFactory(col -> new CeldaTextoLinea(
                (v, l) -> Formato.cantidad(v, unidad == null ? null : unidad.apply(l))));
        return agregar(c);
    }

    /** Columna de monto ("S/ 12.50") de solo lectura; sirve también para subtotales calculados. */
    public EditorLineas<T> moneda(String titulo, Function<T, BigDecimal> getter) {
        TableColumn<T, BigDecimal> c = columna(titulo, getter, 120);
        c.setCellFactory(col -> new CeldaTexto<>(Formato::moneda, Pos.CENTER_RIGHT));
        return agregar(c);
    }

    /** Cantidad editable en la celda con {@link CampoCantidad}; {@code unidad} da el símbolo de cada línea. */
    public EditorLineas<T> cantidadEditable(String titulo, Function<T, BigDecimal> getter,
                                            BiFunction<T, BigDecimal, T> setter, Function<T, String> unidad) {
        TableColumn<T, BigDecimal> c = columna(titulo, getter, 150);
        c.setCellFactory(col -> new CeldaEditable<BigDecimal>(
                linea -> {
                    CampoCantidad campo = new CampoCantidad();
                    campo.setUnidad(unidad == null ? null : unidad.apply(linea));
                    return campo;
                },
                (v, l) -> Formato.cantidad(v, unidad == null ? null : unidad.apply(l)),
                Pos.CENTER_RIGHT, true));
        return agregarEditable(c, setter);
    }

    /** Monto editable en la celda con {@link CampoMoneda}. */
    public EditorLineas<T> monedaEditable(String titulo, Function<T, BigDecimal> getter,
                                          BiFunction<T, BigDecimal, T> setter) {
        TableColumn<T, BigDecimal> c = columna(titulo, getter, 140);
        c.setCellFactory(col -> new CeldaEditable<BigDecimal>(
                linea -> new CampoMoneda(), (v, l) -> Formato.moneda(v), Pos.CENTER_RIGHT, true));
        return agregarEditable(c, setter);
    }

    /** Elección editable en la celda con {@link ComboBuscable}; muestra {@code String.valueOf}. */
    public <V> EditorLineas<T> comboEditable(String titulo, Function<T, V> getter,
                                             BiFunction<T, V, T> setter, List<V> opciones) {
        return comboEditable(titulo, getter, setter, opciones, String::valueOf);
    }

    public <V> EditorLineas<T> comboEditable(String titulo, Function<T, V> getter,
                                             BiFunction<T, V, T> setter, List<V> opciones,
                                             Function<V, String> texto) {
        TableColumn<T, V> c = columna(titulo, getter, 180);
        c.setCellFactory(col -> new CeldaEditable<V>(
                linea -> new ComboBuscable<V>().texto(texto).items(opciones),
                (v, l) -> v == null ? "" : texto.apply(v), Pos.CENTER_LEFT, false));
        return agregarEditable(c, setter);
    }

    /**
     * Como {@link #comboEditable(String, Function, BiFunction, List, Function)}, pero
     * las opciones dependen de la línea (p. ej. solo las unidades de la misma
     * magnitud que el insumo de esa fila).
     */
    public <V> EditorLineas<T> comboEditablePorLinea(String titulo, Function<T, V> getter,
                                                     BiFunction<T, V, T> setter,
                                                     Function<T, List<V>> opcionesDeLinea,
                                                     Function<V, String> texto) {
        TableColumn<T, V> c = columna(titulo, getter, 140);
        c.setCellFactory(col -> new CeldaEditable<V>(
                linea -> new ComboBuscable<V>().texto(texto).items(opcionesDeLinea.apply(linea)),
                (v, l) -> v == null ? "" : texto.apply(v), Pos.CENTER_LEFT, false));
        return agregarEditable(c, setter);
    }

    /** Botones − / + por fila (paso 1, no baja de 0). */
    public EditorLineas<T> conStepper(Function<T, BigDecimal> getter, BiFunction<T, BigDecimal, T> setter) {
        return conStepper(getter, setter, BigDecimal.ONE);
    }

    public EditorLineas<T> conStepper(Function<T, BigDecimal> getter, BiFunction<T, BigDecimal, T> setter,
                                      BigDecimal paso) {
        TableColumn<T, BigDecimal> c = columna("", getter, 96);
        c.setResizable(false);
        c.setMinWidth(96);
        c.setMaxWidth(96);
        c.setCellFactory(col -> new CeldaStepper(getter, setter, paso));
        return agregar(c);
    }

    private <V> TableColumn<T, V> columna(String titulo, Function<T, V> getter, double ancho) {
        TableColumn<T, V> c = new TableColumn<>(titulo);
        c.setCellValueFactory(d -> new ReadOnlyObjectWrapper<>(getter.apply(d.getValue())));
        c.setSortable(false);
        c.setEditable(false);
        c.setPrefWidth(ancho);
        return c;
    }

    private EditorLineas<T> agregar(TableColumn<T, ?> c) {
        tabla.getColumns().add(tabla.getColumns().size() - 1, c);
        return this;
    }

    private <V> EditorLineas<T> agregarEditable(TableColumn<T, V> c, BiFunction<T, V, T> setter) {
        c.setEditable(true);
        c.getProperties().put(EDITABLE, Boolean.TRUE);
        c.setOnEditCommit(e -> {
            int fila = e.getTablePosition().getRow();
            if (fila < 0 || fila >= lineas.size()) {
                return;
            }
            T nueva = setter.apply(lineas.get(fila), e.getNewValue());
            if (nueva != null) {
                lineas.set(fila, nueva);
            }
        });
        return agregar(c);
    }

    // ---------------------------------------------------------------- agregar líneas

    /**
     * Pone arriba un combo para agregar líneas: al elegir una opción (clic o
     * Enter) se crea la línea con {@code crearLinea}, se agrega y se enfoca su
     * primera celda editable. El combo queda vacío para la siguiente.
     */
    public <X> EditorLineas<T> agregarCon(ComboBuscable<X> combo, Function<X, T> crearLinea) {
        combo.valorProperty().addListener((o, a, elegido) -> {
            if (elegido == null) {
                return;
            }
            combo.setValor(null);
            T linea = crearLinea.apply(elegido);
            if (linea != null) {
                agregarLinea(linea);
            }
        });
        HBox.setHgrow(combo.nodo(), Priority.ALWAYS);
        if (combo.nodo() instanceof Region r) {
            r.setMaxWidth(420);
        }
        barra.getChildren().add(combo.nodo());
        barra.setVisible(!soloLectura);
        barra.setManaged(!soloLectura);
        return this;
    }

    /**
     * Evita duplicados: si ya hay una línea con la misma clave no agrega otra;
     * enfoca y resalta la existente.
     */
    public EditorLineas<T> unico(Function<T, Object> clave) {
        this.clave = clave;
        return this;
    }

    /** Agrega una línea por código (respeta {@link #unico}). */
    public void agregarLinea(T linea) {
        if (soloLectura) {
            return;
        }
        if (clave != null) {
            int existente = LogicaEditor.buscarPorClave(lineas, clave, clave.apply(linea));
            if (existente >= 0) {
                enfocarFila(existente, true);
                return;
            }
        }
        lineas.add(linea);
        int nueva = lineas.size() - 1;
        enfocarFila(nueva, true);
    }

    private void enfocarFila(int fila, boolean resaltar) {
        tabla.getSelectionModel().select(fila);
        mostrarFila(fila);
        Platform.runLater(() -> {
            if (resaltar) {
                for (Node n : tabla.lookupAll(".table-row-cell")) {
                    if (n instanceof TableRow<?> r && r.getIndex() == fila) {
                        Movimiento.resaltar(r);
                    }
                }
            }
            int col = LogicaEditor.primeraEditable(editables());
            if (col >= 0 && !soloLectura) {
                tabla.edit(fila, tabla.getColumns().get(col));
            }
        });
    }

    // ---------------------------------------------------------------- totales, validación, errores

    /** Fila fija de totales provisionales; se recalcula en cada cambio. */
    public EditorLineas<T> totales(Function<List<T>, List<Total>> calcular) {
        this.calculadorTotales = calcular;
        recalcularTotales();
        return this;
    }

    /** Define el validador por línea (mensaje de error o {@code null}) sin ejecutarlo. */
    public EditorLineas<T> validador(Function<T, String> validadorLinea) {
        this.validadorLinea = validadorLinea;
        return this;
    }

    /** Define el validador y lo ejecuta. @return {@code true} si todas las líneas son válidas. */
    public boolean validar(Function<T, String> validadorLinea) {
        this.validadorLinea = validadorLinea;
        return validar();
    }

    /**
     * Valida con el validador definido: marca las filas con error (pseudo-clase
     * {@code :error}, tooltip con el motivo) y muestra un aviso arriba.
     */
    public boolean validar() {
        errores.clear();
        if (validadorLinea != null) {
            for (int i = 0; i < lineas.size(); i++) {
                String msg = validadorLinea.apply(lineas.get(i));
                if (msg != null && !msg.isBlank()) {
                    errores.put(i, msg);
                }
            }
        }
        tabla.refresh();
        if (errores.isEmpty()) {
            alerta.ocultar();
            return true;
        }
        int n = errores.size();
        alerta.mostrar(n == 1 ? "Línea " + (errores.keySet().iterator().next() + 1) + ": " + errores.values().iterator().next()
                : "Hay " + n + " líneas con datos por corregir (pasa el mouse sobre cada una para ver el motivo).");
        Movimiento.sacudir(tabla);
        irAlPrimerError();
        return false;
    }

    /**
     * Muestra el error del backend: los detalles con índice
     * ({@code detalles[2].cantidad}) marcan esa línea; el resto va a una
     * alerta general arriba.
     */
    public void mostrarErrores(NegocioException e) {
        errores.clear();
        List<String> generales = new ArrayList<>();
        for (DetalleError d : e.getDetalles()) {
            LogicaEditor.RefLinea ref = LogicaEditor.parsearCampo(d.campo());
            if (ref != null && ref.indice() >= 0 && ref.indice() < lineas.size()) {
                String msg = d.mensaje() == null ? "Dato inválido" : d.mensaje();
                errores.merge(ref.indice(), msg, (a, b) -> a + ". " + b);
            } else {
                generales.add(d.mensaje());
            }
        }
        tabla.refresh();
        if (generales.isEmpty() && !errores.isEmpty()) {
            alerta.mostrar(LogicaEditor.textoErroresLineas(errores));
        } else if (generales.isEmpty()) {
            alerta.mostrar(e.getMessage());
        } else {
            alerta.mostrar(e.getMessage() + " " + String.join(". ", generales));
        }
        Movimiento.sacudir(tabla);
        irAlPrimerError();
    }

    /**
     * ¿El campo de un {@code DetalleError} apunta a una línea
     * ({@code detalles[2].cantidad})? Sirve para repartir los errores entre
     * el formulario de cabecera y el editor.
     */
    public static boolean esCampoDeLinea(String campo) {
        LogicaEditor.RefLinea ref = LogicaEditor.parsearCampo(campo);
        return ref != null && ref.indice() >= 0;
    }

    public void limpiarErrores() {
        errores.clear();
        alerta.ocultar();
        tabla.refresh();
    }

    private void irAlPrimerError() {
        errores.keySet().stream().min(Integer::compare).ifPresent(i -> {
            tabla.getSelectionModel().select(i);
            mostrarFila(i);
        });
    }

    // ---------------------------------------------------------------- estado

    /** Copia de las líneas actuales, en orden, para armar el request. */
    public List<T> lineas() {
        return List.copyOf(lineas);
    }

    public void setLineas(List<T> nuevas) {
        lineas.setAll(nuevas == null ? List.of() : nuevas);
    }

    /** Se llama en cada cambio (agregar, quitar, editar, {@link #setLineas}). */
    public EditorLineas<T> alCambiar(Runnable oyente) {
        oyentes.add(oyente);
        return this;
    }

    public EditorLineas<T> soloLectura(boolean valor) {
        this.soloLectura = valor;
        tabla.setEditable(!valor);
        colPapelera.setVisible(!valor);
        barra.setVisible(!valor && !barra.getChildren().isEmpty());
        barra.setManaged(barra.isVisible());
        tabla.refresh();
        return this;
    }

    public boolean esSoloLectura() {
        return soloLectura;
    }

    /** Texto del estado vacío (sin líneas). */
    public EditorLineas<T> vacio(String titulo, String texto) {
        tabla.setPlaceholder(EstadoVacio.sinDatos(titulo, texto, null));
        return this;
    }

    public EditorLineas<T> alto(double preferido) {
        tabla.setPrefHeight(preferido);
        return this;
    }

    /**
     * La tabla mide sus líneas (cabecera + filas, hasta {@code filasMaximas};
     * con más, scroll interno) y, sin líneas, el alto justo del estado vacío.
     * Así no queda hueco con una o dos líneas. Se recalcula en cada cambio.
     */
    public EditorLineas<T> altoSegunLineas(int filasMaximas) {
        this.filasMaximas = Math.max(1, filasMaximas);
        tabla.setMinHeight(Region.USE_PREF_SIZE);
        tabla.setMaxHeight(Region.USE_PREF_SIZE);
        VBox.setVgrow(tabla, Priority.NEVER);
        ajustarAlto();
        return this;
    }

    /** Alto de la tabla para {@code n} líneas (lógica pura, para pruebas). */
    static double altoPara(int n, int filasMaximas) {
        int filas = Math.min(Math.max(n, 0), filasMaximas);
        return filas == 0 ? ALTO_VACIO : ALTO_CABECERA + filas * ALTO_FILA + 2;
    }

    private void ajustarAlto() {
        if (filasMaximas > 0) {
            tabla.setPrefHeight(altoPara(lineas.size(), filasMaximas));
        }
    }

    public Node nodo() {
        return raiz;
    }

    /** La tabla interna (para pruebas y ajustes finos). */
    public TableView<T> tabla() {
        return tabla;
    }

    // ---------------------------------------------------------------- interno

    private void alCambiarLista(ListChangeListener.Change<? extends T> cambio) {
        boolean estructural = false;
        while (cambio.next()) {
            if (cambio.wasPermutated() || (cambio.wasAdded() != cambio.wasRemoved())
                    || cambio.getAddedSize() != cambio.getRemovedSize()) {
                estructural = true;
            } else if (cambio.wasReplaced()) {
                for (int i = cambio.getFrom(); i < cambio.getTo(); i++) {
                    errores.remove(i);
                }
            }
        }
        if (estructural) {
            errores.clear();
            alerta.ocultar();
        } else if (errores.isEmpty()) {
            alerta.ocultar();
        }
        recalcularTotales();
        ajustarAlto();
        tabla.refresh();
        for (Runnable r : List.copyOf(oyentes)) {
            r.run();
        }
    }

    private void recalcularTotales() {
        totalesCaja.getChildren().clear();
        if (calculadorTotales == null) {
            totalesCaja.setVisible(false);
            totalesCaja.setManaged(false);
            return;
        }
        List<Total> totales = calculadorTotales.apply(List.copyOf(lineas));
        for (int i = 0; i < totales.size(); i++) {
            Total t = totales.get(i);
            Label etiqueta = new Label(t.etiqueta());
            etiqueta.getStyleClass().addAll("texto-muted", "texto-pequeno");
            Label valor = new Label(t.valor());
            valor.getStyleClass().add("dm-editor-lineas__total-valor");
            if (i == totales.size() - 1) {
                valor.getStyleClass().add("dm-editor-lineas__total-valor--final");
            }
            VBox caja = new VBox(2, etiqueta, valor);
            caja.setAlignment(Pos.CENTER_RIGHT);
            totalesCaja.getChildren().add(caja);
        }
        totalesCaja.setVisible(!totales.isEmpty());
        totalesCaja.setManaged(!totales.isEmpty());
    }

    /**
     * Desplaza lo mínimo para que la fila se vea. {@code TableView.scrollTo}
     * la pone ARRIBA del todo: con la tabla a la medida de sus líneas, las
     * anteriores quedaban fuera de la vista y parecía que se habían borrado.
     */
    private void mostrarFila(int fila) {
        if (tabla.lookup(".virtual-flow") instanceof javafx.scene.control.skin.VirtualFlow<?> flujo) {
            flujo.scrollTo(fila);
        } else {
            tabla.scrollTo(fila);
        }
    }

    private boolean[] editables() {
        List<TableColumn<T, ?>> cols = tabla.getColumns();
        boolean[] r = new boolean[cols.size()];
        for (int i = 0; i < r.length; i++) {
            r[i] = cols.get(i).getProperties().containsKey(EDITABLE);
        }
        return r;
    }

    private void editarSiguiente(int fila, int columna, boolean adelante) {
        int[] sig = LogicaEditor.siguiente(fila, columna, editables(), lineas.size(), adelante);
        if (sig == null) {
            tabla.requestFocus();
            return;
        }
        Platform.runLater(() -> {
            tabla.getSelectionModel().select(sig[0]);
            mostrarFila(sig[0]);
            tabla.edit(sig[0], tabla.getColumns().get(sig[1]));
        });
    }

    private void quitar(int indice) {
        if (indice < 0 || indice >= lineas.size()) {
            return;
        }
        T quitada = lineas.remove(indice);
        Toasts.info("Línea quitada").accion("Deshacer", () -> {
            if (soloLectura) {
                return;
            }
            lineas.add(Math.min(indice, lineas.size()), quitada);
        });
    }

    // ---------------------------------------------------------------- celdas y filas

    private final class FilaEditor extends TableRow<T> {

        @Override
        public void updateIndex(int i) {
            super.updateIndex(i);
            aplicar();
        }

        @Override
        protected void updateItem(T item, boolean vacia) {
            super.updateItem(item, vacia);
            aplicar();
        }

        private void aplicar() {
            String msg = isEmpty() ? null : errores.get(getIndex());
            pseudoClassStateChanged(ERROR, msg != null);
            setTooltip(msg == null ? null : new Tooltip(msg));
        }
    }

    /** Celda de solo lectura con formato fijo. */
    private final class CeldaTexto<V> extends TableCell<T, V> {
        private final Function<V, String> formato;

        CeldaTexto(Function<V, String> formato, Pos alineacion) {
            this.formato = formato;
            setAlignment(alineacion);
        }

        @Override
        protected void updateItem(V item, boolean vacia) {
            super.updateItem(item, vacia);
            setText(vacia ? null : formato.apply(item));
        }
    }

    /** Celda de solo lectura cuyo formato depende de la línea (cantidad con unidad). */
    private final class CeldaTextoLinea extends TableCell<T, BigDecimal> {
        private final BiFunction<BigDecimal, T, String> formato;

        CeldaTextoLinea(BiFunction<BigDecimal, T, String> formato) {
            this.formato = formato;
            setAlignment(Pos.CENTER_RIGHT);
        }

        @Override
        protected void updateItem(BigDecimal item, boolean vacia) {
            super.updateItem(item, vacia);
            T linea = getTableRow() == null ? null : getTableRow().getItem();
            setText(vacia || linea == null ? null : formato.apply(item, linea));
        }
    }

    /** Celda que al editarse muestra un {@link Entrada} (cantidad, moneda, combo). */
    private final class CeldaEditable<V> extends TableCell<T, V> {
        private final Function<T, Entrada<V>> fabrica;
        private final BiFunction<V, T, String> formato;
        private final boolean confirmaAlPerderFoco;
        private Entrada<V> editor;
        private boolean cerrando;

        CeldaEditable(Function<T, Entrada<V>> fabrica, BiFunction<V, T, String> formato,
                      Pos alineacion, boolean confirmaAlPerderFoco) {
            this.fabrica = fabrica;
            this.formato = formato;
            this.confirmaAlPerderFoco = confirmaAlPerderFoco;
            setAlignment(alineacion);
            getStyleClass().add("dm-editor-lineas__celda-editable");
            setOnMouseClicked(e -> {
                if (e.getButton() == MouseButton.PRIMARY && !isEmpty() && !isEditing() && !soloLectura
                        && getTableColumn() != null) {
                    tabla.edit(getIndex(), getTableColumn());
                }
            });
        }

        @Override
        public void startEdit() {
            if (soloLectura || isEmpty() || getTableRow() == null || getTableRow().getItem() == null) {
                return;
            }
            super.startEdit();
            if (!isEditing()) {
                return;
            }
            editor = fabrica.apply(getTableRow().getItem());
            editor.setValor(getItem());
            Node nodo = editor.nodo();
            nodo.getStyleClass().add("dm-editor-lineas__editor");
            setText(null);
            setGraphic(nodo);
            nodo.addEventFilter(KeyEvent.KEY_PRESSED, e -> {
                if (e.isConsumed() || editor == null) {
                    return;
                }
                switch (e.getCode()) {
                    case ENTER -> {
                        e.consume();
                        confirmar(true, true);
                    }
                    case TAB -> {
                        e.consume();
                        confirmar(true, !e.isShiftDown());
                    }
                    case ESCAPE -> {
                        e.consume();
                        cancelEdit();
                        tabla.requestFocus();
                    }
                    default -> { }
                }
            });
            if (confirmaAlPerderFoco) {
                nodo.focusedProperty().addListener((o, a, enfocado) -> {
                    if (!enfocado && editor != null && !cerrando) {
                        confirmar(false, true);
                    }
                });
            } else {
                editor.valorProperty().addListener((o, a, nuevo) -> {
                    if (nuevo != null && editor != null && !cerrando) {
                        confirmar(true, true);
                    }
                });
            }
            Platform.runLater(() -> {
                if (editor != null) {
                    editor.enfocar();
                }
            });
        }

        private void confirmar(boolean avanzar, boolean adelante) {
            if (cerrando || editor == null) {
                return;
            }
            if (editor.textoInvalido()) {
                editor.setError(true);
                if (avanzar) {
                    Movimiento.sacudir(editor.nodo());
                    return;
                }
                cancelEdit();
                return;
            }
            V valor = editor.getValor();
            int fila = getIndex();
            int columna = tabla.getColumns().indexOf(getTableColumn());
            cerrando = true;
            try {
                commitEdit(valor);
            } finally {
                cerrando = false;
                editor = null;
            }
            if (avanzar) {
                editarSiguiente(fila, columna, adelante);
            }
        }

        @Override
        public void cancelEdit() {
            super.cancelEdit();
            editor = null;
            mostrar();
        }

        @Override
        protected void updateItem(V item, boolean vacia) {
            super.updateItem(item, vacia);
            if (vacia) {
                setText(null);
                setGraphic(null);
                return;
            }
            if (isEditing() && editor != null) {
                return;
            }
            mostrar();
        }

        private void mostrar() {
            T linea = getTableRow() == null ? null : getTableRow().getItem();
            setGraphic(null);
            setText(isEmpty() || linea == null ? null : formato.apply(getItem(), linea));
        }
    }

    /** Celda con los botones − / +. */
    private final class CeldaStepper extends TableCell<T, BigDecimal> {
        private final Function<T, BigDecimal> getter;
        private final BiFunction<T, BigDecimal, T> setter;
        private final BigDecimal paso;
        private final Boton menos = Boton.icono(Iconos.MENOS, "Disminuir").tamano(Tamano.SM);
        private final Boton mas = Boton.icono(Iconos.MAS, "Aumentar").tamano(Tamano.SM);
        private final HBox caja = new HBox(4, menos, mas);

        CeldaStepper(Function<T, BigDecimal> getter, BiFunction<T, BigDecimal, T> setter, BigDecimal paso) {
            this.getter = getter;
            this.setter = setter;
            this.paso = paso;
            caja.setAlignment(Pos.CENTER);
            menos.alPulsar(() -> mover(paso.negate()));
            mas.alPulsar(() -> mover(paso));
            setAlignment(Pos.CENTER);
        }

        private void mover(BigDecimal delta) {
            int i = getIndex();
            if (soloLectura || i < 0 || i >= lineas.size()) {
                return;
            }
            T linea = lineas.get(i);
            BigDecimal actual = getter.apply(linea) == null ? BigDecimal.ZERO : getter.apply(linea);
            BigDecimal nuevo = actual.add(delta);
            if (nuevo.signum() < 0) {
                nuevo = BigDecimal.ZERO;
            }
            T nueva = setter.apply(linea, nuevo);
            if (nueva != null) {
                lineas.set(i, nueva);
            }
        }

        @Override
        protected void updateItem(BigDecimal item, boolean vacia) {
            super.updateItem(item, vacia);
            if (vacia || soloLectura) {
                setGraphic(null);
                return;
            }
            menos.setDisable(item == null || item.signum() <= 0);
            setGraphic(caja);
        }
    }

    /** Celda con la papelera. */
    private final class CeldaPapelera extends TableCell<T, Void> {
        private final Boton boton = Boton.icono(Iconos.ELIMINAR, "Quitar línea").tamano(Tamano.SM);

        CeldaPapelera() {
            boton.getStyleClass().add("dm-editor-lineas__papelera");
            boton.alPulsar(() -> quitar(getIndex()));
            setAlignment(Pos.CENTER);
            setPadding(Insets.EMPTY);
        }

        @Override
        protected void updateItem(Void item, boolean vacia) {
            super.updateItem(item, vacia);
            setGraphic(vacia || soloLectura ? null : boton);
        }
    }
}
