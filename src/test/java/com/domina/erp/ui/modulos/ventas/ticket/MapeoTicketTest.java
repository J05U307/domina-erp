package com.domina.erp.ui.modulos.ventas.ticket;

import com.domina.erp.configuracion.entity.TipoMedioPago;
import com.domina.erp.terceros.entity.TipoDocumento;
import com.domina.erp.ventas.dto.TicketResponse;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class MapeoTicketTest {

    private static final LocalDateTime FECHA = LocalDateTime.of(2026, 11, 22, 10, 42);

    private static TicketResponse respuesta(int ancho, TicketResponse.Cliente cliente, List<TicketResponse.Pago> pagos) {
        return new TicketResponse(
                new TicketResponse.Negocio("Domina Café", "20601234567", "Av. Perú 123", "999 888 777", "¡Gracias!"),
                ancho, "000128", 128L, FECHA, "Caja 1", "Ana Torres", cliente,
                List.of(new TicketResponse.Linea("Capuccino - Grande", 2, new BigDecimal("10.50"), new BigDecimal("21.00"))),
                new BigDecimal("21.00"), pagos, new BigDecimal("4.00"),
                List.of("Precios incluyen IGV", "No válido como comprobante de pago"));
    }

    @Test
    void mapeaTodosLosCampos() {
        TicketUi t = MapeoTicket.desde(respuesta(80,
                new TicketResponse.Cliente("Luis Ramos", TipoDocumento.DNI, "12345678"),
                List.of(new TicketResponse.Pago("Efectivo", TipoMedioPago.EFECTIVO, new BigDecimal("15.00"),
                                new BigDecimal("19.00"), new BigDecimal("4.00"), null),
                        new TicketResponse.Pago("Yape", TipoMedioPago.DIGITAL, new BigDecimal("6.00"),
                                null, null, "004512"))));
        assertEquals(128L, t.numeroVenta());
        assertEquals(FECHA, t.fecha());
        assertEquals("Caja 1", t.caja());
        assertEquals("Ana Torres", t.cajero());
        assertEquals(80, t.anchoMm());
        assertEquals("Domina Café", t.negocio().nombre());
        assertEquals("¡Gracias!", t.negocio().mensajePie());
        assertEquals("DNI", t.cliente().tipoDocumento());
        assertEquals("Luis Ramos · DNI 12345678", LogicaTicket.textoCliente(t.cliente()));
        TicketUi.Linea l = t.lineas().get(0);
        assertEquals("Capuccino - Grande", l.descripcion());
        assertEquals(0, new BigDecimal("2").compareTo(l.cantidad()));
        assertEquals(new BigDecimal("21.00"), l.subtotal());
        assertTrue(t.pagos().get(0).esEfectivo());
        assertEquals(new BigDecimal("4.00"), t.pagos().get(0).vuelto());
        assertFalse(t.pagos().get(1).esEfectivo());
        assertEquals("004512", t.pagos().get(1).referencia());
        assertEquals(new BigDecimal("4.00"), t.vuelto());
    }

    @Test
    void clienteOcasionalYDocumentoOtro() {
        assertNull(MapeoTicket.desde(respuesta(80, null, List.of())).cliente());
        TicketUi t = MapeoTicket.desde(respuesta(80,
                new TicketResponse.Cliente("Pedro", TipoDocumento.OTRO, "X-1"), List.of()));
        assertNull(t.cliente().tipoDocumento());
        assertEquals("Doc. X-1", LogicaTicket.documentoCliente(t.cliente()));
    }

    @Test
    void anchoDe58SeRespetaYOtroValorDa80() {
        assertEquals(58, MapeoTicket.desde(respuesta(58, null, List.of())).anchoMm());
        assertEquals(80, MapeoTicket.desde(respuesta(0, null, List.of())).anchoMm());
        assertEquals(80, MapeoTicket.anchoMm(100));
    }

    @Test
    void efectivoSinRecibidoUsaElMonto() {
        TicketUi t = MapeoTicket.desde(respuesta(80, null, List.of(new TicketResponse.Pago("Efectivo",
                TipoMedioPago.EFECTIVO, new BigDecimal("21.00"), null, null, null))));
        assertTrue(t.pagos().get(0).esEfectivo());
        assertEquals(new BigDecimal("21.00"), t.pagos().get(0).montoRecibido());
    }

    @Test
    void negocioYListasNulasNoRompen() {
        TicketResponse r = new TicketResponse(null, 80, null, 5L, FECHA, null, "Ana", null, null,
                null, null, null, null);
        TicketUi t = MapeoTicket.desde(r);
        assertEquals(5L, t.numeroVenta());
        assertTrue(t.lineas().isEmpty());
        assertTrue(t.pagos().isEmpty());
        assertEquals(BigDecimal.ZERO, t.total());
        assertTrue(LogicaTicket.datosNegocio(t.negocio()).isEmpty());
    }
}
