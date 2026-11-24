package com.domina.erp.ui.modulos.ventas.pos;

import com.domina.erp.ui.componentes.basicos.Boton;
import com.domina.erp.ui.componentes.basicos.Estados;
import com.domina.erp.ui.componentes.basicos.Tamano;
import com.domina.erp.ui.componentes.basicos.Tono;
import com.domina.erp.ui.componentes.bloques.Alerta;
import com.domina.erp.ui.componentes.entradas.CampoMoneda;
import com.domina.erp.ui.componentes.entradas.CampoTexto;
import com.domina.erp.ui.componentes.overlays.Modal;
import com.domina.erp.ui.infra.Formato;
import com.domina.erp.ui.infra.Hilos;
import com.domina.erp.ui.tema.Iconos;
import com.domina.erp.ui.tema.Movimiento;
import com.domina.erp.ui.tema.Tokens;
import javafx.css.PseudoClass;
import javafx.geometry.HPos;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ContentDisplay;
import javafx.scene.control.Label;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import org.kordamp.ikonli.Ikon;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Modal de cobro del POS (doc 12 · 07 §8.4, decisión 7): total grande, un
 * botón por medio de pago activo, líneas de pago (pago mixto), "Monto exacto",
 * Pagado / Falta / Vuelto en vivo y <b>Confirmar venta</b>, que solo se
 * habilita cuando los pagos cuadran exactamente con el total.
 *
 * <ul>
 *   <li>Cada botón de medio agrega una línea con lo que falta. Efectivo pide
 *       además "Recibido" (para el vuelto); digital y tarjeta, un n.º de
 *       operación opcional.</li>
 *   <li>Enter confirma si cuadra; Esc cierra (salvo mientras se confirma).</li>
 *   <li>Los errores del backend se muestran dentro del modal sin cerrarlo
 *       ({@link ErrorCobro}): stock insuficiente con la lista de insumos, caja
 *       cerrada con enlace a Caja, u otro mensaje.</li>
 * </ul>
 *
 * <pre>{@code
 * new ModalCobro(carrito.total(), medios)
 *     .alConfirmar((pagos, exito, error) -> Tareas.ejecutar(
 *         () -> ventaController.registrar(armar(pagos)),
 *         r -> exito.run(),
 *         e -> error.accept(traducir(e))))
 *     .alIrACaja(() -> navegador.ir(PaginaMenu.CAJA))
 *     .alExito(r -> ExitoVenta.abrir(r.total(), r.vuelto(), this::nuevaVenta))
 *     .abrir();
 * }</pre>
 */
public final class ModalCobro {

    private static final Logger log = LoggerFactory.getLogger(ModalCobro.class);
    private static final PseudoClass SELECCIONADA = PseudoClass.getPseudoClass("seleccionada");
    private static final PseudoClass ACTIVO = PseudoClass.getPseudoClass("activo");

    /**
     * Quien registra la venta de verdad. Debe llamar a {@code alExito} o a
     * {@code alError} (desde cualquier hilo) cuando termine.
     */
    @FunctionalInterface
    public interface Confirmador {
        void confirmar(List<PagoUi> pagos, Runnable alExito, Consumer<ErrorCobro> alError);
    }

    private final BigDecimal total;
    private final List<MedioPagoPos> medios;
    private final List<LineaPago> lineas = new ArrayList<>();

    private final VBox raiz = new VBox(Tokens.ESPACIO_LG);
    private final VBox contenedorLineas = new VBox(Tokens.ESPACIO_SM);
    private final Label sinPagos = new Label("Elige un medio de pago para empezar.");
    private final Boton montoExacto = Boton.secundario("Monto exacto", Iconos.CHECK);
    private final Label lblPagado = new Label();
    private final Label lblFalta = new Label();
    private final Label etiquetaFalta = new Label("Falta");
    private final Label lblVuelto = new Label();
    private final VBox cajaFalta;
    private final VBox cajaVuelto;
    private final VBox zonaError = new VBox(Tokens.ESPACIO_SM);
    private final Boton confirmar = Boton.exito("Confirmar venta", Iconos.CHECK);
    private final Boton cancelar = Boton.fantasma("Cancelar");

    private Confirmador confirmador;
    private Consumer<ResultadoCobro> alExito = r -> { };
    private Runnable alIrACaja;
    private Runnable alCerrar;
    private Modal modal;
    private LineaPago seleccionada;
    private boolean procesando;
    private BigDecimal vueltoMostrado = BigDecimal.ZERO;

    public ModalCobro(BigDecimal total, List<MedioPagoPos> medios) {
        this.total = total == null ? BigDecimal.ZERO : total;
        this.medios = medios == null ? List.of() : List.copyOf(medios);
        raiz.getStyleClass().add("dm-pos-cobro");

        // Total arriba
        Label etiquetaTotal = new Label("Total a cobrar");
        etiquetaTotal.getStyleClass().add("dm-pos-cobro__total-etiqueta");
        Label lblTotal = new Label(Formato.moneda(this.total));
        lblTotal.getStyleClass().add("dm-pos-cobro__total");
        VBox bandaTotal = new VBox(2, etiquetaTotal, lblTotal);
        bandaTotal.setAlignment(Pos.CENTER);
        bandaTotal.getStyleClass().add("dm-pos-cobro__banda");

        // Medios de pago
        // Hasta 5 medios se reparten el ancho; con más, saltan de línea.
        javafx.scene.layout.Pane botonesMedios = this.medios.size() <= 5
                ? new HBox(Tokens.ESPACIO_SM) : new FlowPane(Tokens.ESPACIO_SM, Tokens.ESPACIO_SM);
        botonesMedios.getStyleClass().add("dm-pos-cobro__medios");
        for (MedioPagoPos m : this.medios) {
            Button b = botonMedio(m);
            if (botonesMedios instanceof HBox) {
                b.setMaxWidth(Double.MAX_VALUE);
                b.setPrefWidth(10);
                HBox.setHgrow(b, Priority.ALWAYS);
            }
            botonesMedios.getChildren().add(b);
        }
        if (this.medios.isEmpty()) {
            Label nada = new Label("No hay medios de pago activos. Actívalos en Configuración.");
            nada.getStyleClass().add("dm-pos-cobro__nota");
            botonesMedios.getChildren().add(nada);
        }

        // Pagos
        Label tituloPagos = new Label("Pagos");
        tituloPagos.getStyleClass().add("dm-pos-cobro__subtitulo");
        Region espacio = new Region();
        HBox.setHgrow(espacio, Priority.ALWAYS);
        montoExacto.tamano(Tamano.SM).tooltip("Completa lo que falta en el pago seleccionado");
        montoExacto.alPulsar(this::aplicarMontoExacto);
        HBox cabeceraPagos = new HBox(Tokens.ESPACIO_SM, tituloPagos, espacio, montoExacto);
        cabeceraPagos.setAlignment(Pos.CENTER_LEFT);
        sinPagos.getStyleClass().add("dm-pos-cobro__nota");
        contenedorLineas.getStyleClass().add("dm-pos-cobro__lineas");

        // Resumen
        VBox cajaPagado = caja("Pagado", lblPagado, "dm-pos-cobro__resumen--pagado");
        cajaFalta = caja(etiquetaFalta, lblFalta, "dm-pos-cobro__resumen--falta");
        cajaVuelto = caja("Vuelto", lblVuelto, "dm-pos-cobro__resumen--vuelto");
        HBox resumen = new HBox(Tokens.ESPACIO_MD, cajaPagado, cajaFalta, cajaVuelto);
        resumen.getStyleClass().add("dm-pos-cobro__resumen");

        zonaError.getStyleClass().add("dm-pos-cobro__error");
        mostrarZonaError(false);

        // El error va arriba para que se vea sin hacer scroll aunque la ventana sea baja.
        raiz.getChildren().addAll(bandaTotal, zonaError, botonesMedios, cabeceraPagos, contenedorLineas, resumen);

        confirmar.tamano(Tamano.LG).atajo("Enter");
        confirmar.alPulsar(this::confirmarVenta);
        cancelar.alPulsar(() -> {
            if (modal != null) {
                modal.cerrar();
            }
        });

        raiz.addEventFilter(KeyEvent.KEY_PRESSED, e -> {
            if (e.getCode() != KeyCode.ENTER || e.isControlDown()) {
                return;
            }
            Node foco = raiz.getScene() == null ? null : raiz.getScene().getFocusOwner();
            if (foco instanceof Button) {
                return;
            }
            e.consume();
            if (cuadra() && !procesando) {
                confirmarVenta();
            } else {
                Movimiento.sacudir(cajaFalta);
            }
        });
        recalcular();
    }

    // ------------------------------------------------------------ API

    public ModalCobro alConfirmar(Confirmador c) {
        this.confirmador = c;
        return this;
    }

    /** Se ejecuta (hilo de UI) tras confirmar bien; el modal ya se cerró. */
    public ModalCobro alExito(Consumer<ResultadoCobro> accion) {
        this.alExito = accion == null ? r -> { } : accion;
        return this;
    }

    /** Enlace "Ir a Caja" del error CAJA_CERRADA (cierra el modal y ejecuta la acción). */
    public ModalCobro alIrACaja(Runnable accion) {
        this.alIrACaja = accion;
        return this;
    }

    /** Se ejecuta cuando el modal se cierra por cualquier vía (también tras el éxito). */
    public ModalCobro alCerrar(Runnable accion) {
        this.alCerrar = accion;
        return this;
    }

    public Modal abrir() {
        modal = Modal.nuevo("Cobrar").subtitulo("Elige cómo paga el cliente; puedes combinar medios")
                .ancho(Tokens.ANCHO_MODAL_LG).contenido(raiz).pie(cancelar, confirmar)
                .antesDeCerrar(cerrar -> {
                    if (!procesando) {
                        cerrar.run();
                    }
                });
        if (alCerrar != null) {
            modal.alCerrar(alCerrar);
        }
        modal.focoInicial(() -> {
            if (!lineas.isEmpty()) {
                lineas.get(0).enfocar();
            } else {
                raiz.lookupAll(".dm-pos-medio").stream().findFirst().ifPresent(Node::requestFocus);
            }
        });
        modal.abrir();
        return modal;
    }

    /** Agrega un pago con lo que falta (como al pulsar el botón del medio). */
    public ModalCobro agregarPago(MedioPagoPos medio) {
        LineaPago l = new LineaPago(medio, LogicaCobro.montoInicial(total, pagos()));
        lineas.add(l);
        contenedorLineas.getChildren().add(l);
        seleccionar(l);
        Movimiento.entrar(l);
        recalcular();
        return this;
    }

    /** Agrega un pago con valores dados (demos, pruebas y restaurar estado). */
    public ModalCobro agregarPago(MedioPagoPos medio, BigDecimal monto, BigDecimal recibido, String referencia) {
        agregarPago(medio);
        LineaPago l = lineas.get(lineas.size() - 1);
        l.monto.setValor(monto);
        if (l.recibido != null) {
            l.recibido.setValor(recibido);
        }
        if (l.referencia != null && referencia != null) {
            l.referencia.setValor(referencia);
        }
        recalcular();
        return this;
    }

    /** Pagos tal como están ahora. */
    public List<PagoUi> pagos() {
        List<PagoUi> r = new ArrayList<>(lineas.size());
        lineas.forEach(l -> r.add(l.aPago()));
        return r;
    }

    public boolean cuadra() {
        return LogicaCobro.cuadra(total, pagos());
    }

    /** Muestra un error del backend dentro del modal (también lo usa {@code alError}). */
    public void mostrarError(ErrorCobro error) {
        zonaError.getChildren().clear();
        if (error == null) {
            mostrarZonaError(false);
            return;
        }
        switch (error.tipo()) {
            case STOCK_INSUFICIENTE -> {
                Alerta a = Alerta.de(Tono.PELIGRO);
                a.mostrar(error.mensaje());
                a.setMaxWidth(Double.MAX_VALUE);
                zonaError.getChildren().addAll(a, tablaFaltantes(error.faltantes()));
            }
            case CAJA_CERRADA -> {
                Alerta a = Alerta.de(Tono.ADVERTENCIA);
                a.setMaxWidth(Double.MAX_VALUE);
                if (alIrACaja != null) {
                    Boton ir = Boton.secundario("Ir a Caja", Iconos.CAJA).tamano(Tamano.SM);
                    ir.alPulsar(() -> {
                        if (modal != null) {
                            modal.cerrar();
                        }
                        alIrACaja.run();
                    });
                    a.conAccion(ir);
                }
                a.mostrar(error.mensaje());
                zonaError.getChildren().add(a);
            }
            default -> {
                Alerta a = Alerta.de(Tono.PELIGRO);
                a.setMaxWidth(Double.MAX_VALUE);
                a.mostrar(error.mensaje());
                zonaError.getChildren().add(a);
            }
        }
        mostrarZonaError(true);
        Movimiento.sacudir(zonaError);
    }

    public Node nodo() {
        return raiz;
    }

    public Boton botonConfirmar() {
        return confirmar;
    }

    // ------------------------------------------------------ construcción

    private Button botonMedio(MedioPagoPos m) {
        Ikon ikon = Estados.presentacion(m.tipo()).icono();
        Button b = new Button(m.nombre(), Iconos.crear(ikon == null ? Iconos.OTRO_PAGO : ikon, Tokens.ICONO_MD));
        b.setContentDisplay(ContentDisplay.TOP);
        b.getStyleClass().addAll("dm-pos-medio", "dm-pos-medio--" + m.tipo().name().toLowerCase());
        b.setMnemonicParsing(false);
        b.setAccessibleText("Pagar con " + m.nombre());
        b.setOnAction(e -> {
            if (!procesando) {
                agregarPago(m);
                lineas.get(lineas.size() - 1).enfocar();
            }
        });
        return b;
    }

    private static VBox caja(String etiqueta, Label valor, String clase) {
        return caja(new Label(etiqueta), valor, clase);
    }

    private static VBox caja(Label etiqueta, Label valor, String clase) {
        etiqueta.getStyleClass().add("dm-pos-cobro__resumen-etiqueta");
        valor.getStyleClass().add("dm-pos-cobro__resumen-valor");
        valor.setMinWidth(Region.USE_PREF_SIZE);
        VBox v = new VBox(2, etiqueta, valor);
        v.getStyleClass().addAll("dm-pos-cobro__resumen-caja", clase);
        v.setAlignment(Pos.CENTER_LEFT);
        v.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(v, Priority.ALWAYS);
        v.setPrefWidth(10);
        return v;
    }

    private Node tablaFaltantes(List<ErrorCobro.Faltante> faltantes) {
        GridPane g = new GridPane();
        g.getStyleClass().add("dm-pos-faltantes");
        g.setHgap(Tokens.ESPACIO_LG);
        g.setVgap(Tokens.ESPACIO_XS);
        ColumnConstraints c0 = new ColumnConstraints();
        c0.setHgrow(Priority.ALWAYS);
        ColumnConstraints num = new ColumnConstraints();
        num.setHalignment(HPos.RIGHT);
        g.getColumnConstraints().addAll(c0, num, num, num);
        String[] cab = {"Insumo", "Requerido", "Disponible", "Falta"};
        for (int i = 0; i < cab.length; i++) {
            Label l = new Label(cab[i]);
            l.getStyleClass().add("dm-pos-faltantes__cabecera");
            g.add(l, i, 0);
        }
        int fila = 1;
        for (ErrorCobro.Faltante f : faltantes) {
            BigDecimal req = f.requerido() == null ? BigDecimal.ZERO : f.requerido();
            BigDecimal disp = f.disponible() == null ? BigDecimal.ZERO : f.disponible();
            BigDecimal falta = req.subtract(disp).max(BigDecimal.ZERO);
            Label insumo = new Label(f.insumo());
            insumo.getStyleClass().add("dm-pos-faltantes__insumo");
            Label lFalta = new Label(Formato.cantidad(falta, f.unidad()));
            lFalta.getStyleClass().add("dm-pos-faltantes__falta");
            g.add(insumo, 0, fila);
            g.add(new Label(Formato.cantidad(req, f.unidad())), 1, fila);
            g.add(new Label(Formato.cantidad(disp, f.unidad())), 2, fila);
            g.add(lFalta, 3, fila);
            fila++;
        }
        Label ayuda = new Label("Registra la compra o un ajuste de inventario, o quita productos del carrito.");
        ayuda.getStyleClass().add("dm-pos-cobro__nota");
        ayuda.setWrapText(true);
        return new VBox(Tokens.ESPACIO_SM, g, ayuda);
    }

    private void mostrarZonaError(boolean visible) {
        zonaError.setVisible(visible);
        zonaError.setManaged(visible);
    }

    // ------------------------------------------------------------ flujo

    private void seleccionar(LineaPago l) {
        seleccionada = l;
        for (LineaPago x : lineas) {
            x.pseudoClassStateChanged(SELECCIONADA, x == l);
        }
        recalcularBotones();
    }

    private void quitar(LineaPago l) {
        if (procesando) {
            return;
        }
        int i = lineas.indexOf(l);
        lineas.remove(l);
        contenedorLineas.getChildren().remove(l);
        if (seleccionada == l) {
            seleccionar(lineas.isEmpty() ? null : lineas.get(Math.max(0, i - 1)));
        }
        recalcular();
        if (seleccionada != null) {
            seleccionada.enfocar();
        }
    }

    private void aplicarMontoExacto() {
        if (seleccionada == null || procesando) {
            return;
        }
        int i = lineas.indexOf(seleccionada);
        seleccionada.monto.setValor(LogicaCobro.montoExacto(total, pagos(), i));
        Movimiento.pulso(seleccionada.monto.nodo());
        recalcular();
    }

    private void recalcular() {
        List<PagoUi> pagos = pagos();
        if (lineas.isEmpty()) {
            contenedorLineas.getChildren().setAll(sinPagos);
        } else {
            contenedorLineas.getChildren().remove(sinPagos);
        }
        lblPagado.setText(Formato.moneda(LogicaCobro.pagado(pagos)));
        BigDecimal exceso = LogicaCobro.exceso(total, pagos);
        BigDecimal falta = LogicaCobro.falta(total, pagos);
        boolean excede = exceso.signum() > 0;
        etiquetaFalta.setText(excede ? "Excede" : "Falta");
        lblFalta.setText(Formato.moneda(excede ? exceso : falta));
        cajaFalta.pseudoClassStateChanged(ACTIVO, excede || falta.signum() > 0);
        cajaFalta.getStyleClass().remove("dm-pos-cobro__resumen--excede");
        if (excede) {
            cajaFalta.getStyleClass().add("dm-pos-cobro__resumen--excede");
        }
        BigDecimal vuelto = LogicaCobro.vuelto(pagos);
        lblVuelto.setText(Formato.moneda(vuelto));
        cajaVuelto.pseudoClassStateChanged(ACTIVO, vuelto.signum() > 0);
        if (vuelto.compareTo(vueltoMostrado) != 0 && vuelto.signum() > 0 && vueltoMostrado.signum() == 0) {
            Movimiento.pulso(cajaVuelto);
        }
        vueltoMostrado = vuelto;
        for (LineaPago l : lineas) {
            l.mostrarProblema(LogicaCobro.problema(l.aPago()));
        }
        recalcularBotones();
    }

    private void recalcularBotones() {
        if (!procesando) {
            confirmar.setDisable(!cuadra());
        }
        montoExacto.setDisable(seleccionada == null || procesando);
    }

    private void confirmarVenta() {
        if (procesando || !cuadra()) {
            return;
        }
        if (confirmador == null) {
            log.warn("ModalCobro sin confirmador: no se registra nada");
            return;
        }
        List<PagoUi> pagos = pagos();
        BigDecimal vuelto = LogicaCobro.vuelto(pagos);
        procesando = true;
        mostrarError(null);
        confirmar.cargando(true);
        cancelar.setDisable(true);
        raiz.setDisable(true);
        montoExacto.setDisable(true);
        confirmador.confirmar(pagos, () -> Hilos.enUi(() -> {
            terminarProceso();
            if (modal != null) {
                modal.cerrar();
            }
            alExito.accept(new ResultadoCobro(total, vuelto, pagos));
        }), error -> Hilos.enUi(() -> {
            terminarProceso();
            mostrarError(error == null ? ErrorCobro.otro(null) : error);
        }));
    }

    private void terminarProceso() {
        procesando = false;
        confirmar.cargando(false);
        cancelar.setDisable(false);
        raiz.setDisable(false);
        recalcularBotones();
    }

    // ------------------------------------------------------ línea de pago

    /** Una línea de pago: medio, monto y (según el tipo) recibido o n.º de operación. */
    private final class LineaPago extends VBox {
        private final MedioPagoPos medio;
        private final CampoMoneda monto = new CampoMoneda();
        private final CampoMoneda recibido;
        private final CampoTexto referencia;
        private final Label problema = new Label();

        LineaPago(MedioPagoPos medio, BigDecimal inicial) {
            this.medio = medio;
            getStyleClass().add("dm-pos-pago");
            Ikon ikon = Estados.presentacion(medio.tipo()).icono();
            Label nombre = new Label(medio.nombre(), Iconos.crear(ikon == null ? Iconos.OTRO_PAGO : ikon, Tokens.ICONO_SM));
            nombre.getStyleClass().add("dm-pos-pago__medio");
            nombre.setMinWidth(130);
            nombre.setPrefWidth(130);

            monto.setValor(inicial);
            monto.valorProperty().addListener((o, a, b) -> recalcular());
            HBox fila = new HBox(Tokens.ESPACIO_MD, nombre, campo("Monto", monto.nodo(), 140));
            fila.setAlignment(Pos.BOTTOM_LEFT);
            if (medio.esEfectivo()) {
                recibido = new CampoMoneda();
                recibido.placeholder("Exacto");
                recibido.valorProperty().addListener((o, a, b) -> recalcular());
                fila.getChildren().add(campo("Recibido", recibido.nodo(), 140));
            } else {
                recibido = null;
            }
            if (medio.pideReferencia()) {
                referencia = new CampoTexto().placeholder("Opcional").maxCaracteres(40);
                Node c = campo("N.º de operación", referencia.nodo(), 180);
                HBox.setHgrow(c, Priority.ALWAYS);
                fila.getChildren().add(c);
            } else {
                referencia = null;
            }
            Region espacio = new Region();
            HBox.setHgrow(espacio, Priority.ALWAYS);
            Boton papelera = Boton.icono(Iconos.ELIMINAR, "Quitar pago");
            papelera.getStyleClass().add("dm-pos-pago__papelera");
            papelera.alPulsar(() -> quitar(this));
            fila.getChildren().addAll(espacio, papelera);

            problema.getStyleClass().add("dm-pos-pago__problema");
            problema.setVisible(false);
            problema.setManaged(false);
            getChildren().addAll(fila, problema);
            setSpacing(Tokens.ESPACIO_XS);

            addEventFilter(MouseEvent.MOUSE_PRESSED, e -> seleccionar(this));
            focusWithinProperty().addListener((o, a, dentro) -> {
                if (dentro) {
                    seleccionar(this);
                }
            });
        }

        private Node campo(String etiqueta, Node control, double ancho) {
            Label l = new Label(etiqueta);
            l.getStyleClass().add("dm-pos-pago__etiqueta");
            if (control instanceof Region r) {
                r.setPrefWidth(ancho);
                r.setMinWidth(Math.min(ancho, 110));
                r.setMaxWidth(Double.MAX_VALUE);
            }
            VBox v = new VBox(2, l, control);
            v.setMinWidth(Region.USE_PREF_SIZE);
            return v;
        }

        PagoUi aPago() {
            return new PagoUi(medio, monto.getValor(), recibido == null ? null : recibido.getValor(),
                    referencia == null ? null : referencia.getValor());
        }

        void enfocar() {
            (recibido != null ? recibido : monto).enfocar();
        }

        void mostrarProblema(String texto) {
            boolean hay = texto != null;
            problema.setText(texto == null ? "" : texto);
            problema.setVisible(hay);
            problema.setManaged(hay);
            if (recibido != null) {
                recibido.setError(texto != null && texto.startsWith("El recibido"));
            }
        }
    }
}
