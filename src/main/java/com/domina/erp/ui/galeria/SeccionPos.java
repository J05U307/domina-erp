package com.domina.erp.ui.galeria;

import com.domina.erp.configuracion.entity.TipoMedioPago;
import com.domina.erp.ui.componentes.basicos.Boton;
import com.domina.erp.ui.componentes.overlays.Toasts;
import com.domina.erp.ui.modulos.ventas.pos.CambioPrecio;
import com.domina.erp.ui.modulos.ventas.pos.CarritoVenta;
import com.domina.erp.ui.modulos.ventas.pos.ErrorCobro;
import com.domina.erp.ui.modulos.ventas.pos.ExitoVenta;
import com.domina.erp.ui.modulos.ventas.pos.MedioPagoPos;
import com.domina.erp.ui.modulos.ventas.pos.ModalCobro;
import com.domina.erp.ui.modulos.ventas.pos.ProductoPos;
import com.domina.erp.ui.modulos.ventas.pos.RejillaProductos;
import com.domina.erp.ui.modulos.ventas.pos.VariantePos;
import com.domina.erp.ui.tema.Iconos;
import com.domina.erp.ui.tema.Tokens;
import javafx.animation.PauseTransition;
import javafx.scene.Node;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.util.Duration;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Sección "Punto de venta" de la Galería: RejillaProductos + CarritoVenta
 * (conectados), cobro deshabilitado por caja cerrada, ModalCobro (éxito,
 * stock insuficiente, caja cerrada) y ExitoVenta. Datos ficticios en memoria.
 */
public final class SeccionPos {

    public static final List<MedioPagoPos> MEDIOS = List.of(
            new MedioPagoPos(1, "Efectivo", TipoMedioPago.EFECTIVO),
            new MedioPagoPos(2, "Yape", TipoMedioPago.DIGITAL),
            new MedioPagoPos(3, "Plin", TipoMedioPago.DIGITAL),
            new MedioPagoPos(4, "Tarjeta", TipoMedioPago.TARJETA));

    private SeccionPos() {
    }

    private static VariantePos v(long id, String producto, String nombre, String precio) {
        return new VariantePos(id, producto, nombre, new BigDecimal(precio));
    }

    /** Productos de ejemplo: 3 categorías, con una y con varias variantes. */
    public static List<ProductoPos> productos() {
        return List.of(
                new ProductoPos(1, "Capuccino", "Calientes", List.of(
                        v(11, "Capuccino", "Mediano", "8.50"), v(12, "Capuccino", "Grande", "10.50"))),
                new ProductoPos(2, "Latte", "Calientes", List.of(
                        v(21, "Latte", "Mediano", "9.00"), v(22, "Latte", "Grande", "11.00"),
                        v(23, "Latte", "Vainilla grande", "12.50"))),
                new ProductoPos(3, "Americano", "Calientes", List.of(v(31, "Americano", "", "6.00"))),
                new ProductoPos(4, "Espresso doble", "Calientes", List.of(v(41, "Espresso doble", "", "7.00"))),
                new ProductoPos(5, "Frappé de caramelo", "Fríos", List.of(
                        v(51, "Frappé de caramelo", "Mediano", "12.00"), v(52, "Frappé de caramelo", "Grande", "14.00"))),
                new ProductoPos(6, "Cold brew", "Fríos", List.of(v(61, "Cold brew", "", "10.00"))),
                new ProductoPos(7, "Agua mineral", "Fríos", List.of(v(71, "Agua mineral", "", "3.00"))),
                new ProductoPos(8, "Brownie", "Postres", List.of(v(81, "Brownie", "", "7.00"))),
                new ProductoPos(9, "Cheesecake de maracuyá", "Postres", List.of(
                        v(91, "Cheesecake de maracuyá", "Porción", "11.00"))),
                new ProductoPos(10, "Alfajor", "Postres", List.of(v(101, "Alfajor", "", "4.50"))));
    }

    static VariantePos variante(long id) {
        return productos().stream().flatMap(p -> p.variantes().stream()).filter(x -> x.id() == id)
                .findFirst().orElseThrow();
    }

    /** Carrito con 3 líneas de ejemplo (S/ 47.00). */
    public static CarritoVenta carritoDeEjemplo() {
        CarritoVenta c = new CarritoVenta();
        c.agregar(variante(12));
        c.agregar(variante(12));
        c.agregar(variante(81));
        c.agregar(variante(51));
        c.agregar(variante(81));
        return c;
    }

    /** Confirmador ficticio: espera 700 ms y responde éxito o el error dado. */
    static ModalCobro.Confirmador confirmador(ErrorCobro error) {
        return (pagos, exito, fallo) -> {
            PauseTransition p = new PauseTransition(Duration.millis(700));
            p.setOnFinished(e -> {
                if (error == null) {
                    exito.run();
                } else {
                    fallo.accept(error);
                }
            });
            p.play();
        };
    }

    public static ErrorCobro errorStock() {
        return ErrorCobro.stockInsuficiente(List.of(
                new ErrorCobro.Faltante("Leche entera", new BigDecimal("0.60"), new BigDecimal("0.25"), "L"),
                new ErrorCobro.Faltante("Café en grano", new BigDecimal("54"), new BigDecimal("30"), "g"),
                new ErrorCobro.Faltante("Brownie (unidad)", new BigDecimal("2"), new BigDecimal("1"), "u")));
    }

    /** Cobro de S/ 47.00 pagado con Yape 20 + efectivo 27 (recibido 50, vuelto 23). */
    public static ModalCobro cobroMixto(ErrorCobro error, Consumer<ModalCobro> preparar) {
        ModalCobro m = new ModalCobro(new BigDecimal("47.00"), MEDIOS)
                .alConfirmar(confirmador(error))
                .alIrACaja(() -> Toasts.info("Aquí se abriría la pantalla Caja"))
                .alExito(r -> ExitoVenta.abrir(r.total(), r.vuelto(), () -> Toasts.info("Nueva venta")));
        if (preparar != null) {
            preparar.accept(m);
        }
        return m;
    }

    static void abrirCobroMixto() {
        cobroMixto(null, m -> m.agregarPago(MEDIOS.get(1), new BigDecimal("20.00"), null, "004512")
                .agregarPago(MEDIOS.get(0), new BigDecimal("27.00"), new BigDecimal("50.00"), null)).abrir();
    }

    static void abrirCobroStock() {
        cobroMixto(errorStock(), m -> m.agregarPago(MEDIOS.get(0), new BigDecimal("47.00"), null, null)).abrir();
    }

    static void abrirCobroCaja() {
        cobroMixto(ErrorCobro.cajaCerrada(null), m -> m.agregarPago(MEDIOS.get(3))).abrir();
    }

    static void abrirExito() {
        new ExitoVenta(new BigDecimal("47.00"), new BigDecimal("23.00"))
                .alNuevaVenta(() -> Toasts.info("Nueva venta"))
                .alTicket(() -> com.domina.erp.ui.modulos.ventas.ticket.ModalTicket.abrir(SeccionTicket.ejemplo(80)))
                .abrir();
    }

    /** Escenas de overlays para {@link CapturasGaleria}. */
    static Map<String, Runnable> escenas() {
        Map<String, Runnable> m = new java.util.LinkedHashMap<>();
        m.put("overlay-pos-cobro", SeccionPos::abrirCobroMixto);
        m.put("overlay-pos-exito", SeccionPos::abrirExito);
        return m;
    }

    /** POS armado: rejilla + carrito, conectados. */
    public static Node puntoDeVenta(CarritoVenta carrito, double alto) {
        RejillaProductos rejilla = new RejillaProductos().alElegir(carrito::agregar);
        rejilla.setProductos(productos());
        Node r = rejilla.nodo();
        HBox.setHgrow(r, Priority.ALWAYS);
        Node c = carrito.nodo();
        if (c instanceof javafx.scene.layout.Region region) {
            region.setPrefWidth(400);
            region.setMinWidth(360);
            region.setMaxWidth(420);
        }
        HBox caja = new HBox(Tokens.ESPACIO_LG, r, c);
        caja.setPrefHeight(alto);
        caja.setMinHeight(alto);
        caja.setMaxHeight(alto);
        return caja;
    }

    static SeccionGaleria crear() {
        CarritoVenta carrito = carritoDeEjemplo();
        carrito.alCobrar(() -> new ModalCobro(carrito.total(), MEDIOS)
                .alConfirmar(confirmador(null))
                .alExito(r -> ExitoVenta.abrir(r.total(), r.vuelto(), carrito::limpiar))
                .abrir());
        Boton cambiarPrecios = Boton.secundario("Simular cambio de precios", Iconos.REFRESCAR).alPulsar(() -> {
            List<CambioPrecio> cambios = carrito.actualizarPrecios(Map.of(12L, new BigDecimal("11.00"),
                    81L, new BigDecimal("7.50")));
            cambios.forEach(c -> Toasts.advertencia(c.mensaje()));
            if (cambios.isEmpty()) {
                Toasts.info("Los precios no cambiaron");
            }
        });

        CarritoVenta vacio = new CarritoVenta();
        CarritoVenta cerrada = carritoDeEjemplo();
        cerrada.setCobrarDeshabilitado(true, "Abre la caja para vender");

        return SeccionGaleria.nueva("pos", "Punto de venta",
                        "RejillaProductos (búsqueda, pestañas, variantes en popover, flechas + Enter), CarritoVenta "
                                + "(stepper, +/−/Supr, total animado, Cobrar F2), ModalCobro (pago mixto, vuelto, "
                                + "errores del backend) y ExitoVenta. Datos de ejemplo en memoria.")
                .bloque("Rejilla + carrito", puntoDeVenta(carrito, 600))
                .fila("Precios vigentes", cambiarPrecios)
                .fila("Carrito", SeccionGaleria.conLeyenda("Vacío", alto(vacio.nodo(), 420)),
                        SeccionGaleria.conLeyenda("Caja cerrada", alto(cerrada.nodo(), 420)))
                .fila("ModalCobro",
                        Boton.primario("Cobro mixto con vuelto", Iconos.EFECTIVO).alPulsar(SeccionPos::abrirCobroMixto),
                        Boton.secundario("Error de stock", Iconos.ALERTA).alPulsar(SeccionPos::abrirCobroStock),
                        Boton.secundario("Caja cerrada", Iconos.BLOQUEADO).alPulsar(SeccionPos::abrirCobroCaja))
                .fila("ExitoVenta", Boton.exito("Ver éxito", Iconos.CHECK).alPulsar(SeccionPos::abrirExito));
    }

    private static Node alto(Node n, double alto) {
        if (n instanceof javafx.scene.layout.Region r) {
            r.setPrefSize(380, alto);
            r.setMinHeight(alto);
            r.setMaxHeight(alto);
        }
        return n;
    }
}
