package com.domina.erp.ui.modulos.ventas.ticket;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class LogicaTicketTest {

    private static BigDecimal m(String v) {
        return new BigDecimal(v);
    }

    @Test
    void numeroConSeisDigitos() {
        assertEquals("000128", LogicaTicket.numero(128));
        assertEquals("000001", LogicaTicket.numero(1));
        assertEquals("1234567", LogicaTicket.numero(1234567));
        assertEquals("Ticket N.º 000128", LogicaTicket.titulo(128));
        assertEquals("ticket-000128.pdf", LogicaTicket.nombreArchivo(128));
    }

    @Test
    void textoDelCliente() {
        assertEquals("Cliente ocasional", LogicaTicket.textoCliente(null));
        assertEquals("Cliente ocasional", LogicaTicket.textoCliente(new TicketUi.Cliente(" ", "DNI", "123")));
        assertEquals("Ana Núñez", LogicaTicket.textoCliente(new TicketUi.Cliente("Ana Núñez", null, null)));
        assertEquals("Ana Núñez · DNI 45871236",
                LogicaTicket.textoCliente(new TicketUi.Cliente(" Ana Núñez ", "DNI", "45871236")));
        assertEquals("Doc. 999", LogicaTicket.documentoCliente(new TicketUi.Cliente("X", "", "999")));
        assertNull(LogicaTicket.documentoCliente(null));
    }

    @Test
    void cantidadPorPrecioYSubtotal() {
        TicketUi.Linea l = new TicketUi.Linea("Capuccino - Grande", m("2"), m("10.5"), null);
        assertEquals("2 × S/ 10.50", LogicaTicket.cantidadPorPrecio(l));
        assertEquals(0, m("21.00").compareTo(LogicaTicket.subtotal(l)), "calcula si falta el subtotal");
        assertEquals(m("20.00"), LogicaTicket.subtotal(new TicketUi.Linea("X", m("2"), m("10.5"), m("20.00"))));
    }

    @Test
    void filasDeEfectivoConRecibidoYVuelto() {
        List<LogicaTicket.Fila> filas = LogicaTicket.filasPago(
                new TicketUi.Pago("Efectivo", m("27.00"), m("50.00"), m("23.00"), null));
        assertEquals(List.of(
                new LogicaTicket.Fila("Efectivo", "S/ 27.00", false, false),
                new LogicaTicket.Fila("Recibido", "S/ 50.00", true, false),
                new LogicaTicket.Fila("Vuelto", "S/ 23.00", true, false)), filas);
    }

    @Test
    void filasDePagoDigitalConReferencia() {
        List<LogicaTicket.Fila> filas = LogicaTicket.filasPagos(List.of(
                new TicketUi.Pago("Yape", m("20"), null, null, " 004512 "),
                new TicketUi.Pago("Tarjeta", m("5"), null, null, null)));
        assertEquals(3, filas.size());
        assertEquals("S/ 20.00", filas.get(0).derecha());
        assertEquals("Ref. 004512", filas.get(1).izquierda());
        assertTrue(filas.get(1).detalle());
        assertEquals("Tarjeta", filas.get(2).izquierda());
    }

    @Test
    void efectivoExactoSinFilaDeVuelto() {
        assertEquals(2, LogicaTicket.filasPago(new TicketUi.Pago("Efectivo", m("10"), m("10"), m("0"), null)).size());
    }

    @Test
    void vueltoTotalDelTicketOSumaDePagos() {
        TicketUi.Negocio n = new TicketUi.Negocio("N", null, null, null, null);
        TicketUi sinVuelto = new TicketUi(n, 1, java.time.LocalDateTime.now(), null, "C", null, List.of(),
                m("10"), List.of(new TicketUi.Pago("Efectivo", m("10"), m("20"), m("10"), null)), null, 80);
        assertEquals(0, m("10").compareTo(LogicaTicket.vueltoTotal(sinVuelto)));
        assertTrue(LogicaTicket.muestraVuelto(sinVuelto));
        assertFalse(LogicaTicket.muestraVuelto(new TicketUi(n, 1, java.time.LocalDateTime.now(), null, "C", null,
                List.of(), m("10"), List.of(), m("0"), 58)));
    }

    @Test
    void anchoInvalidoFalla() {
        TicketUi.Negocio n = new TicketUi.Negocio("N", null, null, null, null);
        assertThrows(IllegalArgumentException.class, () -> new TicketUi(n, 1, java.time.LocalDateTime.now(),
                null, null, null, List.of(), m("1"), List.of(), null, 70));
    }

    @Test
    void datosDelNegocioOmitenVacios() {
        assertEquals(List.of("RUC 20601234567", "Tel. 555"),
                LogicaTicket.datosNegocio(new TicketUi.Negocio("Café", "20601234567", " ", "555", null)));
    }

    @Test
    void envolverRespetaPalabrasYParteLasLargas() {
        assertEquals(List.of("Frappé de", "caramelo", "grande"),
                LogicaTicket.envolver("Frappé de caramelo grande", 10, String::length));
        assertEquals(List.of("abcde", "fghij", "k"), LogicaTicket.envolver("abcdefghijk", 5, String::length));
        assertEquals(List.of("ab", "cdefg", "hi"), LogicaTicket.envolver("ab cdefghi", 5, String::length));
        assertTrue(LogicaTicket.envolver("  ", 5, String::length).isEmpty());
    }
}
