package com.domina.erp.ui.galeria;

import com.domina.erp.ui.componentes.basicos.Boton;
import com.domina.erp.ui.modulos.ventas.ticket.ModalTicket;
import com.domina.erp.ui.modulos.ventas.ticket.TicketUi;
import com.domina.erp.ui.modulos.ventas.ticket.VistaTicket;
import com.domina.erp.ui.tema.Iconos;
import com.domina.erp.ui.tema.Tokens;
import javafx.geometry.Pos;
import javafx.scene.layout.HBox;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * Sección "Ticket" de la Galería: VistaTicket de 80 y 58 mm (venta mixta
 * efectivo + Yape con vuelto, cliente con DNI) y ModalTicket con Guardar PDF.
 */
public final class SeccionTicket {

    private SeccionTicket() {
    }

    private static BigDecimal m(String v) {
        return new BigDecimal(v);
    }

    /** Ticket de ejemplo: S/ 47.00 pagado con Yape 20 + efectivo 27 (recibido 50, vuelto 23). */
    public static TicketUi ejemplo(int anchoMm) {
        TicketUi.Negocio negocio = new TicketUi.Negocio("Domina Café de Especialidad", "20601234567",
                "Av. La Marina 1234, San Miguel, Lima", "(01) 555-0128", "¡Gracias por tu visita!");
        List<TicketUi.Linea> lineas = List.of(
                new TicketUi.Linea("Capuccino - Grande", m("2"), m("10.50"), m("21.00")),
                new TicketUi.Linea("Brownie", m("2"), m("7.00"), m("14.00")),
                new TicketUi.Linea("Frappé de caramelo - Mediano con crema batida y extra de caramelo",
                        m("1"), m("12.00"), m("12.00")));
        List<TicketUi.Pago> pagos = List.of(
                new TicketUi.Pago("Yape", m("20.00"), null, null, "004512"),
                new TicketUi.Pago("Efectivo", m("27.00"), m("50.00"), m("23.00"), null));
        return new TicketUi(negocio, 128, LocalDateTime.of(2026, 11, 22, 14, 35), "Caja 1", "Juan Pérez",
                new TicketUi.Cliente("Ana Núñez Peña", "DNI", "45871236"), lineas, m("47.00"), pagos,
                m("23.00"), anchoMm);
    }

    static void abrirModal80() {
        ModalTicket.abrir(ejemplo(TicketUi.ANCHO_80));
    }

    static void abrirModal58() {
        ModalTicket.abrir(ejemplo(TicketUi.ANCHO_58));
    }

    /** Escenas de overlays para {@link CapturasGaleria}. */
    static Map<String, Runnable> escenas() {
        return Map.of("overlay-ticket", SeccionTicket::abrirModal80);
    }

    static SeccionGaleria crear() {
        HBox vistas = new HBox(Tokens.ESPACIO_XL,
                SeccionGaleria.conLeyenda("80 mm", new VistaTicket(ejemplo(TicketUi.ANCHO_80)).nodo()),
                SeccionGaleria.conLeyenda("58 mm", new VistaTicket(ejemplo(TicketUi.ANCHO_58)).nodo()));
        vistas.setAlignment(Pos.TOP_LEFT);
        return SeccionGaleria.nueva("ticket", "Ticket",
                        "VistaTicket (papel térmico de 80 o 58 mm, blanco también en modo oscuro) y ModalTicket "
                                + "con Guardar PDF (PDFBox, alto según el contenido). Sin impresión.")
                .bloque("VistaTicket", vistas)
                .fila("ModalTicket",
                        Boton.primario("Ver ticket de 80 mm", Iconos.PDF).alPulsar(SeccionTicket::abrirModal80),
                        Boton.secundario("Ver ticket de 58 mm", Iconos.PDF).alPulsar(SeccionTicket::abrirModal58));
    }
}
