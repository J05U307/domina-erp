package com.domina.erp.ui.modulos.ventas;

import com.domina.erp.ui.componentes.basicos.Badge;
import com.domina.erp.ui.componentes.basicos.Boton;
import com.domina.erp.ui.componentes.basicos.Estados;
import com.domina.erp.ui.componentes.basicos.Tono;
import com.domina.erp.ui.componentes.bloques.Tarjeta;
import com.domina.erp.ui.componentes.overlays.Modal;
import com.domina.erp.ui.componentes.overlays.Toasts;
import com.domina.erp.ui.infra.Errores;
import com.domina.erp.ui.infra.Formato;
import com.domina.erp.ui.infra.Tarea;
import com.domina.erp.ui.infra.Tareas;
import com.domina.erp.ui.modulos.ventas.LogicaDetalleVenta.Navegacion;
import com.domina.erp.ui.modulos.ventas.LogicaDetalleVenta.ResumenPagos;
import com.domina.erp.ui.modulos.ventas.ticket.MapeoTicket;
import com.domina.erp.ui.modulos.ventas.ticket.ModalTicket;
import com.domina.erp.ui.modulos.ventas.ticket.TicketUi;
import com.domina.erp.ui.tema.Iconos;
import com.domina.erp.ui.tema.Tokens;
import com.domina.erp.ventas.controller.VentaController;
import com.domina.erp.ventas.dto.DetalleVentaResponse;
import com.domina.erp.ventas.dto.InsumoDescontadoResponse;
import com.domina.erp.ventas.dto.PagoResponse;
import com.domina.erp.ventas.dto.VentaResponse;
import com.domina.erp.ventas.entity.EstadoVenta;
import javafx.geometry.HPos;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * Detalle de una venta en un {@link Modal} grande (≈960 px; mide su contenido en alto y hace
 * scroll si es largo). Reutilizable desde cualquier pantalla:
 *
 * <pre>{@code
 * ModalDetalleVenta.abrir(ventas, idVenta);                 // una sola venta
 * ModalDetalleVenta.abrir(ventas, idVenta, idsDeLaPagina);  // con ← / → por la lista
 * }</pre>
 *
 * <p>Cabecera: "Venta N.º 000003", badge del estado, fecha completa y las acciones
 * <b>Ver ticket</b> (drawer {@link ModalTicket#abrirEnDrawer}) y <b>Guardar PDF</b>
 * ({@link ModalTicket#guardarPdf}); con lista, flechas anterior/siguiente (botones y teclas
 * ← / →) que cambian de venta sin cerrar. Esc cierra. Bloques: dónde y quién + cliente,
 * productos, pagos con resumen e insumos descontados. Sin costo ni margen (eso va en Reportes).</p>
 *
 * <p>Datos: {@code VentaController.obtener} e {@code insumosDescontados} (mismos permisos: el
 * CAJERO solo abre sus ventas). Todas las llamadas van con {@link Tareas}.</p>
 */
public final class ModalDetalleVenta {

    private static final Logger log = LoggerFactory.getLogger(ModalDetalleVenta.class);

    /** Ancho del modal: las tablas muestran todas sus columnas sin recortar. */
    static final double ANCHO = 960;

    /** Lo que muestra el modal de una venta. */
    public record Datos(VentaResponse venta, List<InsumoDescontadoResponse> insumos) {
        public Datos {
            Objects.requireNonNull(venta, "venta");
            insumos = insumos == null ? List.of() : List.copyOf(insumos);
        }
    }

    private final VentaController ventas;
    private final Modal modal;
    private final VBox cuerpo = new VBox(Tokens.ESPACIO_XL);
    private final Badge estado = Badge.de("", Tono.EXITO, Iconos.CHECK);
    private final Boton verTicket = Boton.secundario("Ver ticket", Iconos.TICKET);
    private final Boton guardarPdf = Boton.secundario("Guardar PDF", Iconos.PDF);
    private final Boton anterior = Boton.icono(Iconos.FLECHA_IZQ, "Venta anterior (←)");
    private final Boton siguiente = Boton.icono(Iconos.FLECHA_DER, "Venta siguiente (→)");
    private final Label posicion = new Label();

    private Navegacion navegacion;
    private Datos datos;
    private TicketUi ticket;
    private Tarea<?> carga;
    private boolean pidiendoTicket;

    private ModalDetalleVenta(VentaController ventas, Datos datos, Navegacion navegacion) {
        this.ventas = ventas;
        this.navegacion = navegacion;
        cuerpo.getStyleClass().add("dm-detalle-venta");
        posicion.getStyleClass().addAll("texto-muted", "texto-pequeno", "dm-detalle-venta__posicion");
        posicion.setMinWidth(Region.USE_PREF_SIZE);

        verTicket.alPulsar(this::verTicket);
        guardarPdf.alPulsar(this::guardarPdf);
        anterior.alPulsar(() -> irA(this.navegacion.anterior()));
        siguiente.alPulsar(() -> irA(this.navegacion.siguiente()));

        List<Node> acciones = new ArrayList<>(List.of(verTicket, guardarPdf));
        if (navegacion.activa()) {
            HBox flechas = new HBox(Tokens.ESPACIO_XS, anterior, posicion, siguiente);
            flechas.setAlignment(Pos.CENTER);
            flechas.getStyleClass().add("dm-detalle-venta__flechas");
            acciones.add(flechas);
        }
        VentaResponse v = datos.venta();
        modal = Modal.nuevo(LogicaDetalleVenta.titulo(v.id()))
                .subtitulo(LogicaDetalleVenta.fechaCompleta(v.fecha()))
                .insignia(estado)
                .accionesEnCabecera(acciones.toArray(Node[]::new))
                .ancho(ANCHO)
                .contenido(cuerpo)
                .filtroTeclas(this::alTeclear)
                .focoInicial(() -> verTicket.requestFocus())
                .alCerrar(() -> {
                    if (carga != null) {
                        carga.cancelar();
                    }
                });
        pintar(datos);
    }

    // ------------------------------------------------------------------ API

    /** Abre el detalle de una venta (sin navegación). Desde cualquier hilo. */
    public static Tarea<Datos> abrir(VentaController ventas, Long idVenta) {
        return abrir(ventas, idVenta, List.of());
    }

    /**
     * Carga la venta en segundo plano y abre el modal. {@code idsNavegacion} (opcional, p. ej. la
     * página actual del historial, en su orden) habilita ← / →. Si falla, muestra el error.
     *
     * @return la carga inicial (para cancelarla o saber si sigue en curso)
     */
    public static Tarea<Datos> abrir(VentaController ventas, Long idVenta, List<Long> idsNavegacion) {
        Objects.requireNonNull(ventas, "ventas");
        Objects.requireNonNull(idVenta, "idVenta");
        Navegacion nav = Navegacion.de(idsNavegacion, idVenta);
        return Tareas.ejecutar(() -> cargar(ventas, idVenta),
                d -> mostrar(ventas, d, nav),
                e -> {
                    log.warn("No se pudo abrir el detalle de la venta {}", idVenta, e);
                    Errores.mostrar(e);
                });
    }

    /** Abre el modal con datos ya cargados (lo usa {@link #abrir} y la verificación visual). */
    static ModalDetalleVenta mostrar(VentaController ventas, Datos datos, Navegacion navegacion) {
        ModalDetalleVenta m = new ModalDetalleVenta(ventas, datos,
                navegacion == null ? Navegacion.sola() : navegacion);
        m.modal.abrir();
        return m;
    }

    /** Venta e insumos descontados (en el hilo de la tarea). */
    static Datos cargar(VentaController ventas, Long idVenta) {
        return new Datos(ventas.obtener(idVenta), ventas.insumosDescontados(idVenta));
    }

    public void cerrar() {
        modal.cerrar();
    }

    // ------------------------------------------------------------ navegación

    private void alTeclear(KeyEvent e) {
        if (e.isControlDown() || e.isAltDown() || e.isShiftDown() || e.isMetaDown() || !navegacion.activa()) {
            return;
        }
        if (e.getCode() == KeyCode.LEFT) {
            e.consume();
            irA(navegacion.anterior());
        } else if (e.getCode() == KeyCode.RIGHT) {
            e.consume();
            irA(navegacion.siguiente());
        }
    }

    private void irA(Navegacion destino) {
        if (destino == navegacion || destino.actual() == null || (carga != null && carga.enCurso())) {
            return;
        }
        Long id = destino.actual();
        cargando(true);
        carga = Tareas.ejecutar(() -> cargar(ventas, id), d -> {
            navegacion = destino;
            cargando(false);
            pintar(d);
        }, e -> {
            cargando(false);
            log.warn("No se pudo cargar la venta {} del detalle", id, e);
            Errores.mostrar(e);
        });
    }

    private void cargando(boolean si) {
        cuerpo.setOpacity(si ? 0.55 : 1);
        anterior.setDisable(si || !navegacion.hayAnterior());
        siguiente.setDisable(si || !navegacion.haySiguiente());
    }

    // --------------------------------------------------------------- ticket

    private void verTicket() {
        conTicket(verTicket, ModalTicket::abrirEnDrawer);
    }

    private void guardarPdf() {
        conTicket(guardarPdf, t -> ModalTicket.guardarPdf(t, guardarPdf));
    }

    /** Usa el ticket ya pedido de esta venta o lo pide al backend. */
    private void conTicket(Boton boton, Consumer<TicketUi> accion) {
        if (ticket != null && ticket.numeroVenta() == datos.venta().id()) {
            accion.accept(ticket);
            return;
        }
        if (pidiendoTicket) {
            return;
        }
        pidiendoTicket = true;
        boton.cargando(true);
        Long id = datos.venta().id();
        Tareas.ejecutar(() -> MapeoTicket.desde(ventas.obtenerTicket(id)), t -> {
            pidiendoTicket = false;
            boton.cargando(false);
            if (datos.venta().id().equals(id)) {
                ticket = t;
            }
            accion.accept(t);
        }, e -> {
            pidiendoTicket = false;
            boton.cargando(false);
            log.warn("No se pudo obtener el ticket de la venta {}", id, e);
            Toasts.error("No se pudo obtener el ticket");
        });
    }

    // -------------------------------------------------------------- pintado

    private void pintar(Datos d) {
        this.datos = d;
        VentaResponse v = d.venta();
        modal.cambiarCabecera(LogicaDetalleVenta.titulo(v.id()), LogicaDetalleVenta.fechaCompleta(v.fecha()));
        EstadoVenta est = v.estado() == null ? EstadoVenta.CONFIRMADA : v.estado();
        estado.setText(est == EstadoVenta.CONFIRMADA ? "Confirmada" : Formato.legible(est));
        estado.setTono(est == EstadoVenta.CONFIRMADA ? Tono.EXITO : Tono.ADVERTENCIA);
        boolean conTicket = est == EstadoVenta.CONFIRMADA;
        verTicket.setDisable(!conTicket);
        guardarPdf.setDisable(!conTicket);
        posicion.setText(navegacion.posicion());
        anterior.setDisable(!navegacion.hayAnterior());
        siguiente.setDisable(!navegacion.haySiguiente());

        cuerpo.getChildren().setAll(
                bloqueDondeYCliente(v),
                bloqueProductos(v),
                bloquePagos(v),
                bloqueInsumos(d.insumos()));
        alInicio();
    }

    /** Al cambiar de venta, el scroll del cuerpo vuelve arriba. */
    private void alInicio() {
        for (Parent p = cuerpo.getParent(); p != null; p = p.getParent()) {
            if (p instanceof ScrollPane sp) {
                sp.setVvalue(0);
                return;
            }
        }
    }

    private Node bloqueDondeYCliente(VentaResponse v) {
        GridPane donde = datosClaveValor();
        int f = 0;
        f = fila(donde, f, "Caja", LogicaDetalleVenta.textoOGuion(v.caja()));
        f = fila(donde, f, "Sesión de caja", LogicaDetalleVenta.textoSesion(v.idSesionCaja(), v.aperturaSesion()));
        fila(donde, f, "Cajero", LogicaDetalleVenta.textoOGuion(v.usuario()));

        GridPane cliente = datosClaveValor();
        fila(cliente, 0, "Nombre", LogicaDetalleVenta.nombreCliente(v.cliente()));
        String doc = LogicaDetalleVenta.documentoCliente(v.cliente());
        if (v.cliente() == null) {
            Label nota = new Label("Venta sin cliente registrado");
            nota.getStyleClass().addAll("texto-muted", "texto-pequeno");
            cliente.add(nota, 1, 1);
        } else {
            fila(cliente, 1, "Documento", doc == null ? "Sin documento" : doc);
        }

        VBox colDonde = columna("Dónde y quién", donde);
        VBox colCliente = columna("Cliente", cliente);
        Region divisor = new Region();
        divisor.getStyleClass().add("dm-detalle-venta__divisor");
        divisor.setMinWidth(1);
        divisor.setMaxWidth(1);
        HBox.setHgrow(colDonde, Priority.ALWAYS);
        HBox.setHgrow(colCliente, Priority.ALWAYS);
        colDonde.setPrefWidth(0);
        colCliente.setPrefWidth(0);
        colDonde.setMaxWidth(Double.MAX_VALUE);
        colCliente.setMaxWidth(Double.MAX_VALUE);
        HBox fila = new HBox(Tokens.ESPACIO_XL, colDonde, divisor, colCliente);
        Tarjeta t = new Tarjeta(fila);
        t.getStyleClass().add("dm-detalle-venta__tarjeta");
        return t;
    }

    private static VBox columna(String titulo, Node contenido) {
        Label l = new Label(titulo);
        l.getStyleClass().add("dm-detalle-venta__titulo-columna");
        return new VBox(Tokens.ESPACIO_SM, l, contenido);
    }

    private static GridPane datosClaveValor() {
        GridPane g = new GridPane();
        g.setHgap(Tokens.ESPACIO_LG);
        g.setVgap(Tokens.ESPACIO_SM);
        ColumnConstraints etiqueta = new ColumnConstraints();
        etiqueta.setMinWidth(Region.USE_PREF_SIZE);
        ColumnConstraints valor = new ColumnConstraints();
        valor.setHgrow(Priority.ALWAYS);
        valor.setFillWidth(true);
        g.getColumnConstraints().addAll(etiqueta, valor);
        return g;
    }

    private static int fila(GridPane g, int fila, String etiqueta, String valor) {
        Label e = new Label(etiqueta);
        e.getStyleClass().addAll("texto-etiqueta", "texto-muted");
        Label v = new Label(valor);
        v.getStyleClass().add("dm-detalle-venta__valor");
        v.setWrapText(true);
        g.add(e, 0, fila);
        g.add(v, 1, fila);
        return fila + 1;
    }

    private Node bloqueProductos(VentaResponse v) {
        Tabla t = new Tabla(
                new Columna("Producto", false, true, 160),
                new Columna("Variante", false, true, 100),
                new Columna("Categoría", false, true, 110),
                new Columna("Cantidad", true, false, 0),
                new Columna("Precio unitario", true, false, 0),
                new Columna("Subtotal", true, false, 0));
        for (DetalleVentaResponse d : v.detalles()) {
            t.fila(celdaFuerte(d.producto()),
                    celda(LogicaDetalleVenta.textoOGuion(d.variante())),
                    celdaMuted(LogicaDetalleVenta.textoOGuion(d.categoria())),
                    celda(Integer.toString(d.cantidad())),
                    celda(Formato.moneda(d.precioUnitario())),
                    celda(Formato.moneda(d.subtotal())));
        }
        t.pieTotal("Total", Formato.moneda(v.total()));
        return bloque("Productos", LogicaDetalleVenta.resumenProductos(v.detalles()), t.nodo());
    }

    private Node bloquePagos(VentaResponse v) {
        Tabla t = new Tabla(
                new Columna("Medio", false, false, 0),
                new Columna("Monto", true, false, 0),
                new Columna("N.º de operación", false, true, 130),
                new Columna("Recibido", true, false, 0),
                new Columna("Vuelto", true, false, 0));
        for (PagoResponse p : v.pagos()) {
            Label medio = celdaFuerte(p.medio());
            var icono = Estados.presentacion(p.tipo()).icono();
            if (icono != null) {
                medio.setGraphic(Iconos.crear(icono, Tokens.ICONO_SM));
                medio.setGraphicTextGap(Tokens.ESPACIO_SM);
            }
            t.fila(medio,
                    celda(Formato.moneda(p.monto())),
                    celdaMuted(LogicaDetalleVenta.textoOGuion(p.referencia())),
                    celda(LogicaDetalleVenta.textoRecibido(p)),
                    celda(LogicaDetalleVenta.textoVuelto(p)));
        }
        Node tabla = t.nodo();
        HBox.setHgrow(tabla, Priority.ALWAYS);

        ResumenPagos r = LogicaDetalleVenta.resumenPagos(v.total(), v.pagos(), v.vuelto());
        GridPane resumen = new GridPane();
        resumen.setHgap(Tokens.ESPACIO_XL);
        resumen.setVgap(Tokens.ESPACIO_SM);
        resumenFila(resumen, 0, "Total de la venta", Formato.moneda(r.total()), true);
        resumenFila(resumen, 1, "Total pagado", Formato.moneda(r.totalPagado()), false);
        resumenFila(resumen, 2, "Vuelto entregado", Formato.moneda(r.vuelto()), false);
        Tarjeta caja = new Tarjeta(resumen);
        caja.getStyleClass().add("dm-detalle-venta__resumen");
        caja.setMinWidth(Region.USE_PREF_SIZE);
        caja.setMaxHeight(Region.USE_PREF_SIZE);

        HBox fila = new HBox(Tokens.ESPACIO_LG, tabla, caja);
        fila.setAlignment(Pos.TOP_LEFT);
        fila.setFillHeight(false);   // la tabla y el resumen miden su contenido
        return bloque("Pagos", LogicaDetalleVenta.resumenMedios(v.pagos()), fila);
    }

    private static void resumenFila(GridPane g, int fila, String etiqueta, String valor, boolean destacado) {
        Label e = new Label(etiqueta);
        e.getStyleClass().add(destacado ? "semi-negrita" : "texto-muted");
        Label v = new Label(valor);
        v.getStyleClass().addAll("dm-detalle-venta__numero", destacado ? "dm-detalle-venta__total" : "texto-secundario");
        v.setMinWidth(Region.USE_PREF_SIZE);
        GridPane.setHalignment(v, HPos.RIGHT);
        g.add(e, 0, fila);
        g.add(v, 1, fila);
    }

    private Node bloqueInsumos(List<InsumoDescontadoResponse> insumos) {
        Node contenido;
        if (insumos.isEmpty()) {
            Label vacio = new Label("Esta venta no descontó insumos del inventario.");
            vacio.getStyleClass().add("texto-muted");
            vacio.setWrapText(true);
            contenido = vacio;
        } else {
            Tabla t = new Tabla(
                    new Columna("Insumo", false, true, 200),
                    new Columna("Cantidad descontada", true, false, 0));
            for (InsumoDescontadoResponse i : insumos) {
                Label cant = celda(LogicaDetalleVenta.cantidadDescontada(i.cantidad(), i.unidad()));
                cant.getStyleClass().add("texto-peligro");
                t.fila(celda(i.insumo()), cant);
            }
            contenido = t.nodo();
        }
        int n = insumos.size();
        String desc = n == 0 ? "Movimientos de inventario de la venta"
                : n + (n == 1 ? " insumo" : " insumos") + " · salida por venta, en unidad base";
        return bloque("Insumos descontados", desc, contenido);
    }

    private static Node bloque(String titulo, String descripcion, Node contenido) {
        Label t = new Label(titulo);
        t.getStyleClass().add("dm-detalle-venta__titulo-bloque");
        Label d = new Label(descripcion);
        d.getStyleClass().addAll("texto-muted", "texto-pequeno");
        HBox cabecera = new HBox(Tokens.ESPACIO_SM, t, d);
        cabecera.setAlignment(Pos.BASELINE_LEFT);
        return new VBox(Tokens.ESPACIO_SM, cabecera, contenido);
    }

    private static Label celda(String texto) {
        Label l = new Label(texto == null ? LogicaDetalleVenta.SIN_DATO : texto);
        l.setWrapText(true);
        return l;
    }

    private static Label celdaFuerte(String texto) {
        Label l = celda(texto);
        l.getStyleClass().add("semi-negrita");
        return l;
    }

    private static Label celdaMuted(String texto) {
        Label l = celda(texto);
        l.getStyleClass().add("texto-muted");
        return l;
    }

    // ----------------------------------------------------------------- tabla

    /**
     * Columna de {@link Tabla}. {@code crece}: toma el espacio sobrante y envuelve su texto (con
     * {@code minimo} px como mínimo); si no, mide su contenido y nunca se recorta.
     */
    private record Columna(String titulo, boolean derecha, boolean crece, double minimo) {
    }

    /**
     * Tabla de solo lectura que mide sus filas (sin alto fijo ni scroll propio): encabezado,
     * filas con borde inferior y pie opcional con el total.
     */
    private static final class Tabla {

        private final Columna[] columnas;
        private final GridPane grid = new GridPane();
        private int filas = 1;
        private List<Label> ultimaFila = List.of();

        Tabla(Columna... columnas) {
            this.columnas = columnas;
            grid.getStyleClass().add("dm-detalle-venta__tabla");
            for (int i = 0; i < columnas.length; i++) {
                Columna c = columnas[i];
                ColumnConstraints cc = new ColumnConstraints();
                if (c.crece()) {
                    cc.setHgrow(Priority.ALWAYS);
                    cc.setMinWidth(c.minimo());
                } else {
                    cc.setMinWidth(Region.USE_PREF_SIZE);
                }
                cc.setFillWidth(true);
                cc.setHalignment(c.derecha() ? HPos.RIGHT : HPos.LEFT);
                grid.getColumnConstraints().add(cc);
                Label h = new Label(c.titulo());
                h.getStyleClass().add("dm-detalle-venta__encabezado");
                h.setMinWidth(Region.USE_PREF_SIZE);
                agregar(h, i, 0, c);
            }
        }

        void fila(Label... celdas) {
            ultimaFila = List.of(celdas);
            for (int i = 0; i < celdas.length; i++) {
                Label l = celdas[i];
                l.getStyleClass().add("dm-detalle-venta__celda");
                if (!columnas[i].crece()) {
                    l.setMinWidth(Region.USE_PREF_SIZE);
                    l.setWrapText(false);
                }
                agregar(l, i, filas, columnas[i]);
            }
            filas++;
        }

        void pieTotal(String etiqueta, String valor) {
            Label e = new Label(etiqueta);
            e.getStyleClass().addAll("dm-detalle-venta__pie", "semi-negrita");
            Label v = new Label(valor);
            v.getStyleClass().addAll("dm-detalle-venta__pie", "dm-detalle-venta__total");
            v.setMinWidth(Region.USE_PREF_SIZE);
            ultimaFila = List.of();
            int ultima = columnas.length - 1;
            e.setMaxWidth(Double.MAX_VALUE);
            e.setMaxHeight(Double.MAX_VALUE);
            v.setMaxWidth(Double.MAX_VALUE);
            v.setMaxHeight(Double.MAX_VALUE);
            v.setAlignment(Pos.CENTER_RIGHT);
            grid.add(e, 0, filas, ultima, 1);
            grid.add(v, ultima, filas);
            filas++;
        }

        private void agregar(Label l, int col, int fila, Columna c) {
            l.setMaxWidth(Double.MAX_VALUE);
            l.setMaxHeight(Double.MAX_VALUE);
            l.setAlignment(c.derecha() ? Pos.CENTER_RIGHT : Pos.CENTER_LEFT);
            if (c.derecha()) {
                l.getStyleClass().add("dm-detalle-venta__numero");
            }
            if (col == 0) {
                l.getStyleClass().add("dm-detalle-venta__primera");
            }
            if (col == columnas.length - 1) {
                l.getStyleClass().add("dm-detalle-venta__ultima");
            }
            grid.add(l, col, fila);
        }

        Node nodo() {
            // La última fila no lleva borde: el de la tarjeta ya la cierra.
            ultimaFila.forEach(l -> l.getStyleClass().add("dm-detalle-venta__sin-borde"));
            Tarjeta t = new Tarjeta(grid).sinPadding();
            t.getStyleClass().add("dm-detalle-venta__marco");
            return t;
        }
    }
}
