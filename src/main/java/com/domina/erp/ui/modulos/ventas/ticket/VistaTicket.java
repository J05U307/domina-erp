package com.domina.erp.ui.modulos.ventas.ticket;

import com.domina.erp.ui.infra.Formato;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.effect.ColorAdjust;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Polygon;
import javafx.scene.text.Font;
import javafx.scene.text.TextAlignment;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.InputStream;
import java.util.List;

/**
 * El ticket dibujado como papel térmico: hoja blanca con tinta negra (también
 * en modo oscuro), bordes dentados, sombra sutil y ancho proporcional al papel
 * real (80 o 58 mm, {@value #PX_POR_MM} px por mm).
 *
 * <pre>{@code
 * VistaTicket vista = new VistaTicket(ticket);
 * contenedor.getChildren().add(vista.nodo());
 * }</pre>
 *
 * {@link #nodo()} mide exactamente el papel (no se estira) y, si su contenedor
 * le da menos alto, hace scroll vertical. {@link #hoja()} es el papel solo,
 * sin scroll (para capturas).
 */
public final class VistaTicket {

    private static final Logger log = LoggerFactory.getLogger(VistaTicket.class);

    /** Escala de pantalla: 80 mm → 336 px, 58 mm → 244 px. */
    public static final double PX_POR_MM = 4.2;
    static final double ALTO_DIENTE = 5;
    static final double ANCHO_DIENTE = 8;
    /** Aire alrededor de la hoja para que se vea la sombra. */
    private static final double AIRE = 12;

    public static final String FAMILIA_MONO = "Liberation Mono";
    private static boolean fuenteMonoCargada;

    private final TicketUi ticket;
    private final VBox hoja;
    private final ScrollPane scroll;

    public VistaTicket(TicketUi ticket) {
        this.ticket = ticket;
        cargarFuenteMono();
        this.hoja = construirHoja();
        this.scroll = construirScroll();
    }

    public TicketUi ticket() {
        return ticket;
    }

    /** Papel + scroll si no cabe. */
    public Region nodo() {
        return scroll;
    }

    /** Solo el papel (con sus dientes), sin scroll. */
    public Region hoja() {
        return hoja;
    }

    /** Ancho del papel en pantalla, en px. */
    public static double anchoPx(int anchoMm) {
        return Math.round(anchoMm * PX_POR_MM);
    }

    // ------------------------------------------------------------ fuente

    static synchronized void cargarFuenteMono() {
        if (fuenteMonoCargada) {
            return;
        }
        for (String peso : List.of("Regular", "Bold")) {
            String ruta = "/ui/fuentes/LiberationMono-" + peso + ".ttf";
            try (InputStream in = VistaTicket.class.getResourceAsStream(ruta)) {
                if (in == null || Font.loadFont(in, 12) == null) {
                    log.warn("No se pudo cargar la fuente {}", ruta);
                }
            } catch (Exception ex) {
                log.warn("No se pudo cargar la fuente {}", ruta, ex);
            }
        }
        fuenteMonoCargada = true;
    }

    // ------------------------------------------------------- construcción

    private ScrollPane construirScroll() {
        StackPane centrado = new StackPane(hoja);
        centrado.getStyleClass().add("dm-ticket__marco");
        centrado.setPadding(new Insets(AIRE));
        centrado.setAlignment(Pos.TOP_CENTER);

        ScrollPane sp = new ScrollPane(centrado) {
            @Override
            protected double computePrefHeight(double ancho) {
                Insets in = getInsets();
                return centrado.prefHeight(-1) + in.getTop() + in.getBottom();
            }

            @Override
            protected double computePrefWidth(double alto) {
                Insets in = getInsets();
                return centrado.prefWidth(-1) + in.getLeft() + in.getRight();
            }

            @Override
            protected double computeMaxHeight(double ancho) {
                return computePrefHeight(ancho);
            }
        };
        sp.getStyleClass().add("dm-ticket__scroll");
        sp.setFitToWidth(true);
        sp.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        sp.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        sp.setMinHeight(0);
        sp.setFocusTraversable(false);
        return sp;
    }

    private VBox construirHoja() {
        double ancho = anchoPx(ticket.anchoMm());
        VBox papel = new VBox();
        papel.getStyleClass().addAll("dm-ticket__papel",
                ticket.anchoMm() == TicketUi.ANCHO_58 ? "dm-ticket--58" : "dm-ticket--80");
        papel.setFillWidth(true);

        papel.getChildren().add(cabecera());
        papel.getChildren().add(separador());
        papel.getChildren().add(datosVenta());
        papel.getChildren().add(separador());
        papel.getChildren().add(lineas());
        papel.getChildren().add(separador());
        papel.getChildren().add(filaTotal());
        if (!ticket.pagos().isEmpty() || LogicaTicket.muestraVuelto(ticket)) {
            papel.getChildren().add(separador());
            papel.getChildren().add(pagos());
        }
        papel.getChildren().add(separador());
        papel.getChildren().add(pie());

        VBox h = new VBox(dientes(ancho, true), papel, dientes(ancho, false));
        h.getStyleClass().add("dm-ticket");
        h.setPrefWidth(ancho);
        h.setMinWidth(ancho);
        h.setMaxWidth(ancho);
        h.setMaxHeight(Region.USE_PREF_SIZE);
        h.setAccessibleText(LogicaTicket.titulo(ticket.numeroVenta()));
        return h;
    }

    private Node cabecera() {
        VBox caja = new VBox(2);
        caja.setAlignment(Pos.TOP_CENTER);
        Image logo = cargarLogo();
        if (logo != null) {
            ImageView iv = new ImageView(logo);
            iv.setFitWidth(ticket.anchoMm() == TicketUi.ANCHO_58 ? 44 : 54);
            iv.setPreserveRatio(true);
            iv.setSmooth(true);
            // Térmico: tinta en escala de grises.
            iv.setEffect(new ColorAdjust(0, -1, -0.1, 0.15));
            VBox.setMargin(iv, new Insets(0, 0, 4, 0));
            caja.getChildren().add(iv);
        }
        TicketUi.Negocio n = ticket.negocio();
        if (!LogicaTicket.vacio(n.nombre())) {
            caja.getChildren().add(centrado(n.nombre(), "dm-ticket__negocio"));
        }
        for (String dato : LogicaTicket.datosNegocio(n)) {
            caja.getChildren().add(centrado(dato, "dm-ticket__dato-negocio"));
        }
        return caja;
    }

    private Node datosVenta() {
        VBox caja = new VBox(2);
        Label numero = centrado(LogicaTicket.titulo(ticket.numeroVenta()), "dm-ticket__numero");
        VBox.setMargin(numero, new Insets(0, 0, 4, 0));
        caja.getChildren().add(numero);
        caja.getChildren().add(dato("Fecha", Formato.fechaHora(ticket.fecha())));
        if (!LogicaTicket.vacio(ticket.caja())) {
            caja.getChildren().add(dato("Caja", ticket.caja()));
        }
        if (!LogicaTicket.vacio(ticket.cajero())) {
            caja.getChildren().add(dato("Cajero", ticket.cajero()));
        }
        caja.getChildren().add(dato("Cliente", LogicaTicket.nombreCliente(ticket.cliente())));
        String doc = LogicaTicket.documentoCliente(ticket.cliente());
        if (doc != null) {
            caja.getChildren().add(dato("", doc));
        }
        return caja;
    }

    private Node lineas() {
        VBox caja = new VBox(6);
        for (TicketUi.Linea l : ticket.lineas()) {
            Label desc = texto(l.descripcion(), "dm-ticket__descripcion");
            HBox importes = fila(LogicaTicket.cantidadPorPrecio(l), Formato.moneda(LogicaTicket.subtotal(l)),
                    "dm-ticket__cantidad", "dm-ticket__importe");
            caja.getChildren().add(new VBox(1, desc, importes));
        }
        return caja;
    }

    private Node filaTotal() {
        HBox f = fila("TOTAL", Formato.moneda(ticket.total()), "dm-ticket__total-etiqueta", "dm-ticket__total");
        f.setAlignment(Pos.BASELINE_LEFT);
        return f;
    }

    private Node pagos() {
        VBox caja = new VBox(2);
        for (LogicaTicket.Fila f : LogicaTicket.filasPagos(ticket.pagos())) {
            HBox h = fila(f.izquierda(), f.derecha(),
                    f.detalle() ? "dm-ticket__pago-detalle" : "dm-ticket__pago",
                    f.detalle() ? "dm-ticket__importe-detalle" : "dm-ticket__importe");
            if (f.detalle()) {
                h.setPadding(new Insets(0, 0, 0, 10));
            }
            caja.getChildren().add(h);
        }
        if (LogicaTicket.muestraVuelto(ticket)) {
            HBox v = fila("VUELTO", Formato.moneda(LogicaTicket.vueltoTotal(ticket)),
                    "dm-ticket__vuelto-etiqueta", "dm-ticket__vuelto");
            v.setAlignment(Pos.BASELINE_LEFT);
            VBox.setMargin(v, new Insets(4, 0, 0, 0));
            caja.getChildren().add(v);
        }
        return caja;
    }

    private Node pie() {
        VBox caja = new VBox(2);
        caja.setAlignment(Pos.TOP_CENTER);
        String mensaje = ticket.negocio().mensajePie();
        if (!LogicaTicket.vacio(mensaje)) {
            Label m = centrado(mensaje, "dm-ticket__mensaje");
            VBox.setMargin(m, new Insets(0, 0, 4, 0));
            caja.getChildren().add(m);
        }
        for (String leyenda : LogicaTicket.LEYENDAS) {
            caja.getChildren().add(centrado(leyenda, "dm-ticket__leyenda"));
        }
        return caja;
    }

    // ---------------------------------------------------------- piezas

    private static HBox dato(String etiqueta, String valor) {
        Label e = new Label(etiqueta);
        e.getStyleClass().add("dm-ticket__etiqueta");
        e.setMinWidth(Region.USE_PREF_SIZE);
        Label v = texto(valor, "dm-ticket__valor");
        v.setTextAlignment(TextAlignment.RIGHT);
        v.setAlignment(Pos.TOP_RIGHT);
        HBox.setHgrow(v, Priority.ALWAYS);
        v.setMaxWidth(Double.MAX_VALUE);
        HBox h = new HBox(8, e, v);
        h.setAlignment(Pos.TOP_LEFT);
        return h;
    }

    private static HBox fila(String izq, String der, String claseIzq, String claseDer) {
        Label i = texto(izq, claseIzq);
        HBox.setHgrow(i, Priority.ALWAYS);
        i.setMaxWidth(Double.MAX_VALUE);
        Label d = new Label(der);
        d.getStyleClass().addAll("dm-ticket__mono", claseDer);
        d.setMinWidth(Region.USE_PREF_SIZE);
        HBox h = new HBox(8, i, d);
        h.setAlignment(Pos.TOP_LEFT);
        return h;
    }

    private static Label texto(String s, String clase) {
        Label l = new Label(s == null ? "" : s);
        l.getStyleClass().add(clase);
        l.setWrapText(true);
        l.setMinHeight(Region.USE_PREF_SIZE);
        l.setMinWidth(0);
        return l;
    }

    private static Label centrado(String s, String clase) {
        Label l = texto(s, clase);
        l.setTextAlignment(TextAlignment.CENTER);
        l.setAlignment(Pos.CENTER);
        l.setMaxWidth(Double.MAX_VALUE);
        return l;
    }

    private static Region separador() {
        Region r = new Region();
        r.getStyleClass().add("dm-ticket__separador");
        r.setMinHeight(1);
        r.setPrefHeight(1);
        r.setMaxHeight(1);
        VBox.setMargin(r, new Insets(8, 0, 8, 0));
        return r;
    }

    /** Borde dentado del papel (arriba con las puntas hacia arriba, abajo hacia abajo). */
    static Polygon dientes(double ancho, boolean arriba) {
        Polygon p = new Polygon();
        int n = Math.max(1, (int) Math.round(ancho / ANCHO_DIENTE));
        double paso = ancho / n;
        double base = arriba ? ALTO_DIENTE : 0;
        double punta = arriba ? 0 : ALTO_DIENTE;
        p.getPoints().addAll(0.0, base);
        for (int k = 0; k < n; k++) {
            p.getPoints().addAll(k * paso + paso / 2, punta, (k + 1) * paso, base);
        }
        p.getPoints().addAll(ancho, arriba ? ALTO_DIENTE + 0.5 : -0.5, 0.0, arriba ? ALTO_DIENTE + 0.5 : -0.5);
        p.getStyleClass().add("dm-ticket__dientes");
        p.setManaged(true);
        return p;
    }

    private static Image logoCache;

    static synchronized Image cargarLogo() {
        if (logoCache == null) {
            try (InputStream in = VistaTicket.class.getResourceAsStream("/ui/img/logo.png")) {
                if (in != null) {
                    logoCache = new Image(in);
                }
            } catch (Exception ex) {
                log.warn("No se pudo cargar el logo del ticket", ex);
            }
        }
        return logoCache;
    }
}
