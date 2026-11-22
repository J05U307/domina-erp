package com.domina.erp.ui.modulos.ventas.pos;

import com.domina.erp.ui.componentes.basicos.Boton;
import com.domina.erp.ui.componentes.basicos.Tamano;
import com.domina.erp.ui.componentes.overlays.Modal;
import com.domina.erp.ui.infra.Formato;
import com.domina.erp.ui.tema.Iconos;
import com.domina.erp.ui.tema.Movimiento;
import com.domina.erp.ui.tema.Tokens;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Polyline;
import javafx.scene.shape.StrokeLineCap;
import javafx.scene.shape.StrokeLineJoin;
import javafx.util.Duration;

import java.math.BigDecimal;

/**
 * Pantalla de éxito tras cobrar: check animado (el círculo brota y el check
 * se dibuja), total cobrado y <b>Vuelto</b> en grande, botón
 * "Nueva venta (Enter)". El ticket es la tarea 4.5: por ahora hay un botón
 * deshabilitado "Ticket (próximamente)" que se habilita con {@link #alTicket}.
 *
 * <pre>{@code
 * ExitoVenta.abrir(r.total(), r.vuelto(), carrito::limpiar);
 * }</pre>
 *
 * Enter, Esc o la X equivalen a "Nueva venta" (la acción se ejecuta una sola vez).
 */
public final class ExitoVenta {

    private static final double LARGO_CHECK = 52;

    private final BigDecimal total;
    private final BigDecimal vuelto;
    private final StackPane check;
    private final Polyline trazo;
    private final VBox raiz;
    private final Boton nuevaVenta = Boton.primario("Nueva venta  (Enter)", Iconos.MAS);
    private final Boton ticket = Boton.secundario("Ticket (próximamente)", Iconos.IMPRIMIR);
    private Runnable alNuevaVenta = () -> { };
    private Modal modal;
    private boolean terminado;
    private String detalle;

    public ExitoVenta(BigDecimal total, BigDecimal vuelto) {
        this.total = total == null ? BigDecimal.ZERO : total;
        this.vuelto = vuelto == null ? BigDecimal.ZERO : vuelto;

        Circle circulo = new Circle(40);
        circulo.getStyleClass().add("dm-pos-exito__circulo");
        trazo = new Polyline(-17, 1, -6, 12, 18, -12);
        trazo.getStyleClass().add("dm-pos-exito__check");
        trazo.setStrokeWidth(6);
        trazo.setStrokeLineCap(StrokeLineCap.ROUND);
        trazo.setStrokeLineJoin(StrokeLineJoin.ROUND);
        trazo.setFill(null);
        check = new StackPane(circulo, trazo);
        check.getStyleClass().add("dm-pos-exito__icono");
        check.setMinSize(96, 96);
        check.setMaxSize(96, 96);

        Label titulo = new Label("¡Venta registrada!");
        titulo.getStyleClass().add("dm-pos-exito__titulo");
        Label cobrado = new Label("Total cobrado " + Formato.moneda(this.total));
        cobrado.getStyleClass().add("dm-pos-exito__cobrado");

        VBox cajaVuelto;
        if (this.vuelto.signum() > 0) {
            Label et = new Label("Vuelto");
            et.getStyleClass().add("dm-pos-exito__vuelto-etiqueta");
            Label v = new Label(Formato.moneda(this.vuelto));
            v.getStyleClass().add("dm-pos-exito__vuelto");
            cajaVuelto = new VBox(0, et, v);
            cajaVuelto.getStyleClass().add("dm-pos-exito__caja-vuelto");
        } else {
            Label sin = new Label("Sin vuelto");
            sin.getStyleClass().add("dm-pos-exito__sin-vuelto");
            cajaVuelto = new VBox(sin);
            cajaVuelto.getStyleClass().addAll("dm-pos-exito__caja-vuelto", "dm-pos-exito__caja-vuelto--cero");
        }
        cajaVuelto.setAlignment(Pos.CENTER);
        cajaVuelto.setMaxWidth(Double.MAX_VALUE);

        raiz = new VBox(Tokens.ESPACIO_MD, check, titulo, cobrado, cajaVuelto);
        raiz.getStyleClass().add("dm-pos-exito");
        raiz.setAlignment(Pos.TOP_CENTER);

        ticket.setDisable(true);
        nuevaVenta.tamano(Tamano.LG);
        nuevaVenta.alPulsar(this::terminar);
    }

    /** Abre el éxito en un modal y anima el check. */
    public static ExitoVenta abrir(BigDecimal total, BigDecimal vuelto, Runnable alNuevaVenta) {
        ExitoVenta e = new ExitoVenta(total, vuelto).alNuevaVenta(alNuevaVenta);
        e.abrir();
        return e;
    }

    /** Texto bajo el título (p. ej. "Venta N.º 000123 · 10:42"). */
    public ExitoVenta detalle(String texto) {
        this.detalle = texto;
        return this;
    }

    public ExitoVenta alNuevaVenta(Runnable accion) {
        this.alNuevaVenta = accion == null ? () -> { } : accion;
        return this;
    }

    /** Habilita el botón de ticket (tarea 4.5). */
    public ExitoVenta alTicket(Runnable accion) {
        if (accion != null) {
            ticket.setText("Ticket");
            ticket.setDisable(false);
            ticket.alPulsar(accion);
        }
        return this;
    }

    public Modal abrir() {
        modal = Modal.nuevo("Venta registrada").ancho(540).contenido(raiz).pie(ticket, nuevaVenta)
                .focoInicial(nuevaVenta).alCerrar(this::terminar);
        if (detalle != null) {
            modal.subtitulo(detalle);
        }
        modal.abrir();
        animar();
        return modal;
    }

    /** Anima el check (brota el círculo y se dibuja el trazo). */
    public void animar() {
        Movimiento.brotar(check);
        Movimiento.trazar(trazo, LARGO_CHECK, Duration.millis(220));
    }

    public Node nodo() {
        return raiz;
    }

    public Boton botonNuevaVenta() {
        return nuevaVenta;
    }

    private void terminar() {
        if (terminado) {
            return;
        }
        terminado = true;
        if (modal != null) {
            modal.cerrar();
        }
        alNuevaVenta.run();
    }
}
