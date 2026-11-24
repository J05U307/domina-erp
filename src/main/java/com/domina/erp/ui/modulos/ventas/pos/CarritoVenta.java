package com.domina.erp.ui.modulos.ventas.pos;

import com.domina.erp.ui.componentes.basicos.Badge;
import com.domina.erp.ui.componentes.basicos.Boton;
import com.domina.erp.ui.componentes.basicos.Tamano;
import com.domina.erp.ui.componentes.basicos.Tono;
import com.domina.erp.ui.componentes.estados.EstadoVacio;
import com.domina.erp.ui.infra.Formato;
import com.domina.erp.ui.tema.Iconos;
import com.domina.erp.ui.tema.Movimiento;
import com.domina.erp.ui.tema.Tokens;
import javafx.beans.property.ReadOnlyIntegerProperty;
import javafx.beans.property.ReadOnlyIntegerWrapper;
import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ListChangeListener;
import javafx.collections.ObservableList;
import javafx.css.PseudoClass;
import javafx.geometry.Bounds;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.control.TextFormatter;
import javafx.scene.control.TextInputControl;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Panel "Venta en curso" del POS (doc 12 · 07 §8.4). Muestra las líneas
 * (producto + variante, stepper − / cantidad entera / +, precio, subtotal y
 * papelera), el contador de ítems, el total grande (cuenta con
 * {@link Movimiento#contar}) y el botón <b>Cobrar (F2)</b> a todo el ancho.
 * Hay una ranura arriba para el selector de cliente ({@link #setCliente}).
 *
 * <p>Teclado (con el foco en el carrito): ↑/↓ eligen la línea, {@code +} y
 * {@code −} cambian su cantidad, Supr la quita. La pantalla puede
 * reenviar esas teclas con {@link #sumarSeleccionada(int)} y
 * {@link #quitarSeleccionada()}.</p>
 *
 * <pre>{@code
 * CarritoVenta carrito = new CarritoVenta();
 * rejilla.alElegir(carrito::agregar);
 * carrito.setCliente(comboClientes.nodo());
 * carrito.alCobrar(this::abrirCobro);
 * carrito.setCobrarDeshabilitado(!cajaAbierta, "Abre la caja para vender");
 * List<CambioPrecio> cambios = carrito.actualizarPrecios(vigentes);
 * }</pre>
 *
 * <p>El carrito vive en memoria (decisión 1): {@link #lineas()} es la lista
 * observable que la pantalla respalda en el archivo local y restaura con
 * {@code lineas().setAll(...)}.</p>
 */
public final class CarritoVenta {

    private static final PseudoClass SELECCIONADA = PseudoClass.getPseudoClass("seleccionada");

    private final ObservableList<LineaCarrito> lineas = FXCollections.observableArrayList();
    private final ReadOnlyObjectWrapper<BigDecimal> total = new ReadOnlyObjectWrapper<>(BigDecimal.ZERO);
    private final ReadOnlyIntegerWrapper unidades = new ReadOnlyIntegerWrapper(0);
    private final ReadOnlyIntegerWrapper seleccion = new ReadOnlyIntegerWrapper(-1);

    private final VBox raiz = new VBox();
    private final StackPane ranuraCliente = new StackPane();
    private final VBox filas = new VBox();
    private final ScrollPane scroll = new ScrollPane(filas);
    private final StackPane zona = new StackPane();
    private final EstadoVacio vacio = EstadoVacio.sinDatos(Iconos.POS, "Aún no hay productos",
            "Agrega productos desde la izquierda: haz clic en una tarjeta o búscalos con F3.", null);
    private final Badge contador = Badge.de("0 ítems", Tono.NEUTRO);
    private final Label lblTotal = new Label(Formato.moneda(BigDecimal.ZERO));
    private final Boton cobrar = Boton.primario("Cobrar  (F2)", Iconos.EFECTIVO);
    private final Label motivo = new Label();
    private final Map<Long, Fila> filasPorVariante = new HashMap<>();

    private Runnable alCobrar = () -> { };
    private boolean cobrarBloqueado;
    private BigDecimal totalMostrado = BigDecimal.ZERO;
    private long ultimaTocada = -1;
    private boolean pulsarUltima;

    public CarritoVenta() {
        raiz.getStyleClass().add("dm-pos-carrito");
        raiz.setFocusTraversable(true);
        raiz.setMinWidth(320);

        Label titulo = new Label("Venta en curso");
        titulo.getStyleClass().add("dm-pos-carrito__titulo");
        Region espacio = new Region();
        HBox.setHgrow(espacio, Priority.ALWAYS);
        HBox cabecera = new HBox(Tokens.ESPACIO_SM, titulo, espacio, contador);
        cabecera.setAlignment(Pos.CENTER_LEFT);
        cabecera.getStyleClass().add("dm-pos-carrito__cabecera");

        ranuraCliente.getStyleClass().add("dm-pos-carrito__cliente");
        ranuraCliente.setAlignment(Pos.CENTER_LEFT);
        mostrarRanura(false);

        filas.getStyleClass().add("dm-pos-carrito__filas");
        filas.setFillWidth(true);
        scroll.getStyleClass().add("dm-pos-carrito__scroll");
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setMinHeight(0);
        vacio.getStyleClass().add("dm-pos-carrito__vacio");
        zona.getStyleClass().add("dm-pos-carrito__zona");
        zona.setMinHeight(0);
        VBox.setVgrow(zona, Priority.ALWAYS);

        Label etiquetaTotal = new Label("Total");
        etiquetaTotal.getStyleClass().add("dm-pos-carrito__total-etiqueta");
        lblTotal.getStyleClass().add("dm-pos-carrito__total");
        lblTotal.setMinWidth(Region.USE_PREF_SIZE);
        Region espacioTotal = new Region();
        HBox.setHgrow(espacioTotal, Priority.ALWAYS);
        HBox filaTotal = new HBox(Tokens.ESPACIO_SM, etiquetaTotal, espacioTotal, lblTotal);
        filaTotal.setAlignment(Pos.BASELINE_LEFT);

        cobrar.tamano(Tamano.LG).atajo("F2");
        cobrar.getStyleClass().add("dm-pos-carrito__cobrar");
        cobrar.setMaxWidth(Double.MAX_VALUE);
        cobrar.alPulsar(this::solicitarCobro);

        motivo.getStyleClass().add("dm-pos-carrito__motivo");
        motivo.setGraphic(Iconos.crear(Iconos.BLOQUEADO, Tokens.ICONO_SM));
        motivo.setWrapText(true);
        motivo.setMaxWidth(Double.MAX_VALUE);
        motivo.setVisible(false);
        motivo.setManaged(false);

        VBox pie = new VBox(Tokens.ESPACIO_MD, filaTotal, cobrar, motivo);
        pie.getStyleClass().add("dm-pos-carrito__pie");

        raiz.getChildren().addAll(cabecera, ranuraCliente, zona, pie);

        lineas.addListener((ListChangeListener<LineaCarrito>) c -> sincronizar());
        raiz.addEventFilter(KeyEvent.KEY_PRESSED, this::teclaPresionada);
        raiz.addEventFilter(KeyEvent.KEY_TYPED, this::teclaEscrita);
        raiz.addEventHandler(MouseEvent.MOUSE_PRESSED, e -> {
            if (!(e.getTarget() instanceof TextInputControl) && !esDentroDeBoton(e.getTarget())) {
                raiz.requestFocus();
            }
        });
        sincronizar();
    }

    // ------------------------------------------------------------ API

    /** Agrega una unidad de la variante (suma a su línea si ya está) y la deja seleccionada. */
    public void agregar(VariantePos variante) {
        if (variante == null) {
            return;
        }
        List<LineaCarrito> nuevas = LogicaCarrito.agregar(lineas, variante);
        ultimaTocada = variante.id();
        pulsarUltima = true;
        int i = LogicaCarrito.indiceDe(nuevas, variante);
        aplicar(nuevas);
        seleccionar(i);
    }

    public void quitar(LineaCarrito linea) {
        int i = lineas.indexOf(linea);
        if (i >= 0) {
            quitar(i);
        }
    }

    public void quitar(int indice) {
        if (indice < 0 || indice >= lineas.size()) {
            return;
        }
        VariantePos variante = lineas.get(indice).variante();
        Fila f = filasPorVariante.get(variante.id());
        Runnable quitarDeVerdad = () -> {
            int actual = LogicaCarrito.indiceDe(lineas, variante);
            if (actual >= 0) {
                lineas.remove(actual);
                seleccionar(lineas.isEmpty() ? -1 : Math.min(actual, lineas.size() - 1));
            }
        };
        if (f != null) {
            f.setMouseTransparent(true);
            Movimiento.salir(f, quitarDeVerdad);
        } else {
            quitarDeVerdad.run();
        }
    }

    /** Cambia la cantidad de la línea (entera ≥ 1; valores menores se ignoran). */
    public void cambiarCantidad(LineaCarrito linea, int cantidad) {
        int i = indiceDe(linea);
        if (i < 0 || cantidad < 1 || lineas.get(i).cantidad() == cantidad) {
            if (i >= 0) {
                filasPorVariante.get(lineas.get(i).variante().id()).mostrar(lineas.get(i));
            }
            return;
        }
        ultimaTocada = lineas.get(i).variante().id();
        pulsarUltima = false;
        lineas.set(i, lineas.get(i).conCantidad(cantidad));
        seleccionar(i);
    }

    /** Suma {@code delta} a la cantidad de la línea seleccionada (mínimo 1). */
    public void sumarSeleccionada(int delta) {
        int i = seleccion.get();
        if (i >= 0 && i < lineas.size()) {
            LineaCarrito l = lineas.get(i);
            int nueva = Math.max(1, l.cantidad() + delta);
            if (nueva != l.cantidad()) {
                cambiarCantidad(l, nueva);
                Fila f = filasPorVariante.get(l.variante().id());
                if (f != null) {
                    Movimiento.pulso(f.cantidad);
                }
            }
        }
    }

    public void quitarSeleccionada() {
        quitar(seleccion.get());
    }

    /** Vacía el carrito (nueva venta). */
    public void limpiar() {
        lineas.clear();
        seleccionar(-1);
    }

    /** Lista observable de líneas (se puede restaurar con {@code setAll}). */
    public ObservableList<LineaCarrito> lineas() {
        return lineas;
    }

    public ReadOnlyObjectProperty<BigDecimal> totalProperty() {
        return total.getReadOnlyProperty();
    }

    public BigDecimal total() {
        return total.get();
    }

    /** Σ cantidades. */
    public ReadOnlyIntegerProperty unidadesProperty() {
        return unidades.getReadOnlyProperty();
    }

    /** Índice de la línea seleccionada ({@code -1} si no hay). */
    public ReadOnlyIntegerProperty seleccionProperty() {
        return seleccion.getReadOnlyProperty();
    }

    public void seleccionar(int indice) {
        int i = indice < 0 || indice >= lineas.size() ? -1 : indice;
        seleccion.set(i);
        for (int k = 0; k < lineas.size(); k++) {
            Fila f = filasPorVariante.get(lineas.get(k).variante().id());
            if (f != null) {
                f.pseudoClassStateChanged(SELECCIONADA, k == i);
            }
        }
        if (i >= 0) {
            Fila f = filasPorVariante.get(lineas.get(i).variante().id());
            if (f != null) {
                asegurarVisible(f);
            }
        }
    }

    /** Qué hacer al pulsar Cobrar (o F2 vía {@link #solicitarCobro()}). */
    public CarritoVenta alCobrar(Runnable accion) {
        this.alCobrar = accion == null ? () -> { } : accion;
        return this;
    }

    /** Pulsa Cobrar si está habilitado (para el atajo F2 de la pantalla). */
    public void solicitarCobro() {
        if (!cobrar.isDisabled() && !lineas.isEmpty() && !cobrarBloqueado) {
            alCobrar.run();
        }
    }

    /**
     * Deshabilita Cobrar por un motivo externo (p. ej. caja cerrada) y lo
     * muestra como texto bajo el botón. Con el carrito vacío Cobrar también
     * queda deshabilitado, pero sin motivo (lo dice el estado vacío).
     */
    public void setCobrarDeshabilitado(boolean deshabilitado, String textoMotivo) {
        cobrarBloqueado = deshabilitado;
        boolean conMotivo = deshabilitado && textoMotivo != null && !textoMotivo.isBlank();
        motivo.setText(conMotivo ? textoMotivo : "");
        motivo.setVisible(conMotivo);
        motivo.setManaged(conMotivo);
        actualizarCobrar();
    }

    public boolean cobrarHabilitado() {
        return !cobrar.isDisabled();
    }

    /**
     * Aplica los precios vigentes (id variante → precio) y devuelve las
     * líneas cuyo precio cambió, para avisar con un toast. No pide confirmación.
     */
    public List<CambioPrecio> actualizarPrecios(Map<Long, BigDecimal> vigentes) {
        if (vigentes == null || vigentes.isEmpty()) {
            return List.of();
        }
        List<CambioPrecio> cambios = LogicaCarrito.cambios(lineas, vigentes);
        if (!cambios.isEmpty()) {
            int sel = seleccion.get();
            aplicar(LogicaCarrito.conPrecios(lineas, vigentes));
            seleccionar(sel);
            for (CambioPrecio c : cambios) {
                Fila f = filasPorVariante.get(c.variante().id());
                if (f != null) {
                    Movimiento.resaltar(f);
                }
            }
        }
        return cambios;
    }

    /** Pone el selector de cliente (u otro nodo) en la ranura bajo el título; {@code null} la oculta. */
    public void setCliente(Node nodo) {
        if (nodo == null) {
            ranuraCliente.getChildren().clear();
            mostrarRanura(false);
        } else {
            ranuraCliente.getChildren().setAll(nodo);
            mostrarRanura(true);
        }
    }

    /** Foco al carrito (para usar ↑/↓, +/− y Supr). */
    public void enfocar() {
        raiz.requestFocus();
        if (seleccion.get() < 0 && !lineas.isEmpty()) {
            seleccionar(lineas.size() - 1);
        }
    }

    public Boton botonCobrar() {
        return cobrar;
    }

    public Node nodo() {
        return raiz;
    }

    // ------------------------------------------------------ internos

    private void aplicar(List<LineaCarrito> nuevas) {
        lineas.setAll(nuevas);
    }

    private int indiceDe(LineaCarrito linea) {
        if (linea == null) {
            return -1;
        }
        return LogicaCarrito.indiceDe(lineas, linea.variante());
    }

    private void mostrarRanura(boolean visible) {
        ranuraCliente.setVisible(visible);
        ranuraCliente.setManaged(visible);
    }

    /** Reconcilia las filas con la lista (reutiliza las filas para no perder el foco). */
    private void sincronizar() {
        List<Node> orden = new ArrayList<>(lineas.size());
        Map<Long, Fila> vivas = new HashMap<>();
        Fila nueva = null;
        for (LineaCarrito l : lineas) {
            Fila f = filasPorVariante.get(l.variante().id());
            if (f == null) {
                f = new Fila();
                if (l.variante().id() == ultimaTocada) {
                    nueva = f;
                }
            }
            f.mostrar(l);
            vivas.put(l.variante().id(), f);
            orden.add(f);
        }
        filasPorVariante.clear();
        filasPorVariante.putAll(vivas);
        if (!filas.getChildren().equals(orden)) {
            filas.getChildren().setAll(orden);
        }
        if (nueva != null) {
            Movimiento.entrar(nueva);
        } else if (pulsarUltima && filasPorVariante.get(ultimaTocada) != null) {
            Movimiento.pulso(filasPorVariante.get(ultimaTocada).cantidad);
        }
        pulsarUltima = false;

        zona.getChildren().setAll(lineas.isEmpty() ? vacio : scroll);

        BigDecimal nuevoTotal = LogicaCarrito.total(lineas);
        if (nuevoTotal.compareTo(totalMostrado) != 0) {
            Movimiento.contar(lblTotal, totalMostrado, nuevoTotal, Formato::moneda);
            totalMostrado = nuevoTotal;
        } else {
            lblTotal.setText(Formato.moneda(nuevoTotal));
        }
        total.set(nuevoTotal);
        int n = LogicaCarrito.unidades(lineas);
        unidades.set(n);
        contador.setText(n == 1 ? "1 ítem" : n + " ítems");
        contador.setTono(n == 0 ? Tono.NEUTRO : Tono.PRIMARIO);
        if (seleccion.get() >= lineas.size()) {
            seleccion.set(lineas.isEmpty() ? -1 : lineas.size() - 1);
        }
        actualizarCobrar();
    }

    private void actualizarCobrar() {
        cobrar.setDisable(cobrarBloqueado || lineas.isEmpty());
    }

    private void asegurarVisible(Node fila) {
        raiz.applyCss();
        raiz.layout();
        double alto = filas.getHeight();
        double visible = scroll.getViewportBounds().getHeight();
        if (alto <= visible || visible <= 0) {
            return;
        }
        Bounds b = fila.getBoundsInParent();
        double arriba = scroll.getVvalue() * (alto - visible);
        if (b.getMinY() < arriba) {
            scroll.setVvalue(b.getMinY() / (alto - visible));
        } else if (b.getMaxY() > arriba + visible) {
            scroll.setVvalue((b.getMaxY() - visible) / (alto - visible));
        }
    }

    private void teclaPresionada(KeyEvent e) {
        boolean enTexto = e.getTarget() instanceof TextInputControl;
        switch (e.getCode()) {
            case UP -> {
                if (!lineas.isEmpty()) {
                    seleccionar(Math.max(0, seleccion.get() < 0 ? lineas.size() - 1 : seleccion.get() - 1));
                    e.consume();
                }
            }
            case DOWN -> {
                if (!lineas.isEmpty()) {
                    seleccionar(Math.min(lineas.size() - 1, seleccion.get() + 1));
                    e.consume();
                }
            }
            case DELETE -> {
                if (!enTexto && seleccion.get() >= 0) {
                    quitarSeleccionada();
                    e.consume();
                }
            }
            default -> { }
        }
    }

    private void teclaEscrita(KeyEvent e) {
        String c = e.getCharacter();
        if ("+".equals(c)) {
            sumarSeleccionada(1);
            e.consume();
        } else if ("-".equals(c)) {
            sumarSeleccionada(-1);
            e.consume();
        }
    }

    private static boolean esDentroDeBoton(Object objetivo) {
        for (Node n = objetivo instanceof Node nodo ? nodo : null; n != null; n = n.getParent()) {
            if (n instanceof javafx.scene.control.ButtonBase) {
                return true;
            }
        }
        return false;
    }

    /** Fila de una línea: nombre y precio unitario, stepper, subtotal y papelera. */
    private final class Fila extends HBox {
        private final Label nombre = new Label();
        private final Label unitario = new Label();
        private final TextField cantidad = new TextField();
        private final Boton menos = Boton.icono(Iconos.MENOS, "Quitar uno · −");
        private final Boton mas = Boton.icono(Iconos.MAS, "Agregar uno · +");
        private final Label subtotal = new Label();
        private final Boton papelera = Boton.icono(Iconos.ELIMINAR, "Quitar del carrito · Supr");
        private LineaCarrito linea;

        Fila() {
            getStyleClass().add("dm-pos-linea");
            setAlignment(Pos.CENTER_LEFT);
            setSpacing(Tokens.ESPACIO_SM);

            nombre.getStyleClass().add("dm-pos-linea__nombre");
            nombre.setWrapText(true);
            unitario.getStyleClass().add("dm-pos-linea__unitario");
            VBox textos = new VBox(2, nombre, unitario);
            textos.setMinWidth(0);
            textos.setAlignment(Pos.CENTER_LEFT);
            HBox.setHgrow(textos, Priority.ALWAYS);
            textos.setMaxWidth(Double.MAX_VALUE);

            cantidad.getStyleClass().addAll("dm-campo", "dm-pos-linea__cantidad");
            cantidad.setPrefColumnCount(2);
            cantidad.setAlignment(Pos.CENTER);
            cantidad.setTextFormatter(new TextFormatter<String>(c ->
                    c.getControlNewText().matches("\\d{0,4}") ? c : null));
            cantidad.setOnAction(e -> confirmarCantidad());
            cantidad.focusedProperty().addListener((o, a, enfocado) -> {
                if (enfocado) {
                    seleccionar(lineas.indexOf(linea));
                    cantidad.selectAll();
                } else {
                    confirmarCantidad();
                }
            });
            cantidad.addEventHandler(KeyEvent.KEY_PRESSED, e -> {
                if (e.getCode() == KeyCode.ESCAPE) {
                    mostrar(linea);
                    raiz.requestFocus();
                    e.consume();
                }
            });
            for (Boton b : List.of(menos, mas, papelera)) {
                b.tamano(Tamano.SM);
                b.setFocusTraversable(false);
            }
            menos.getStyleClass().add("dm-pos-linea__paso");
            mas.getStyleClass().add("dm-pos-linea__paso");
            menos.alPulsar(() -> pasar(-1));
            mas.alPulsar(() -> pasar(1));
            papelera.getStyleClass().add("dm-pos-linea__papelera");
            papelera.alPulsar(() -> quitar(linea));
            HBox stepper = new HBox(2, menos, cantidad, mas);
            stepper.setAlignment(Pos.CENTER);
            stepper.getStyleClass().add("dm-pos-linea__stepper");
            stepper.setMinWidth(Region.USE_PREF_SIZE);

            subtotal.getStyleClass().add("dm-pos-linea__subtotal");
            subtotal.setMinWidth(Region.USE_PREF_SIZE);
            subtotal.setPrefWidth(84);
            subtotal.setAlignment(Pos.CENTER_RIGHT);

            getChildren().addAll(textos, stepper, subtotal, papelera);
            setOnMouseClicked(e -> seleccionar(lineas.indexOf(linea)));
        }

        void mostrar(LineaCarrito l) {
            linea = l;
            nombre.setText(l.variante().nombreCompleto());
            unitario.setText(Formato.moneda(l.precio()) + " c/u");
            if (!cantidad.isFocused() || !String.valueOf(l.cantidad()).equals(cantidad.getText())) {
                cantidad.setText(String.valueOf(l.cantidad()));
            }
            subtotal.setText(Formato.moneda(l.subtotal()));
            menos.setDisable(l.cantidad() <= 1);
            setAccessibleText(l.variante().nombreCompleto() + ", " + l.cantidad() + " por "
                    + Formato.moneda(l.precio()));
        }

        private void pasar(int delta) {
            int i = lineas.indexOf(linea);
            if (i >= 0) {
                seleccionar(i);
                sumarSeleccionada(delta);
            }
        }

        private void confirmarCantidad() {
            if (linea == null || !lineas.contains(linea)) {
                return;
            }
            Integer v = LogicaCarrito.parsearCantidad(cantidad.getText());
            if (v == null) {
                mostrar(linea);
                Movimiento.sacudir(cantidad);
            } else {
                cambiarCantidad(linea, v);
            }
        }
    }
}
