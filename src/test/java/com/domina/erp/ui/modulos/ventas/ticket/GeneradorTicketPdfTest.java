package com.domina.erp.ui.modulos.ventas.ticket;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class GeneradorTicketPdfTest {

    private static BigDecimal m(String v) {
        return new BigDecimal(v);
    }

    static TicketUi ticket(int mm, int lineas) {
        TicketUi.Negocio n = new TicketUi.Negocio("Café Ñañaque", "20601234567", "Jr. Ancash 123, Lima",
                "999 888 777", "¡Gracias por tu visita!");
        List<TicketUi.Linea> ls = new ArrayList<>();
        for (int i = 0; i < lineas; i++) {
            ls.add(new TicketUi.Linea("Capuccino - Grande con leche de almendras y canela espolvoreada",
                    m("2"), m("10.50"), m("21.00")));
        }
        List<TicketUi.Pago> pagos = List.of(
                new TicketUi.Pago("Yape", m("20.00"), null, null, "004512"),
                new TicketUi.Pago("Efectivo", m("27.00"), m("50.00"), m("23.00"), null));
        return new TicketUi(n, 128, LocalDateTime.of(2026, 11, 22, 14, 35), "Caja 1", "José Muñoz",
                new TicketUi.Cliente("Ana Núñez", "DNI", "45871236"), ls, m("47.00"), pagos, m("23.00"), mm);
    }

    private static String texto(PDDocument doc) throws Exception {
        return new PDFTextStripper().getText(doc);
    }

    @Test
    void unaPaginaDeOchentaMilimetrosConAltoDinamico() throws Exception {
        try (PDDocument doc = Loader.loadPDF(GeneradorTicketPdf.generar(ticket(80, 3)))) {
            assertEquals(1, doc.getNumberOfPages());
            PDRectangle caja = doc.getPage(0).getMediaBox();
            assertEquals(80 * 72 / 25.4, caja.getWidth(), 0.1);
            assertTrue(caja.getHeight() > 100, "alto > 0 y con contenido");
            assertTrue(caja.getHeight() < PDRectangle.A4.getHeight(), "no es A4");
        }
    }

    @Test
    void cincuentaYOchoMilimetros() throws Exception {
        try (PDDocument doc = Loader.loadPDF(GeneradorTicketPdf.generar(ticket(58, 1)))) {
            assertEquals(1, doc.getNumberOfPages());
            assertEquals(58 * 72 / 25.4, doc.getPage(0).getMediaBox().getWidth(), 0.1);
        }
    }

    @Test
    void elAltoCreceConLasLineas() throws Exception {
        float corto;
        float largo;
        try (PDDocument doc = Loader.loadPDF(GeneradorTicketPdf.generar(ticket(80, 1)))) {
            corto = doc.getPage(0).getMediaBox().getHeight();
        }
        try (PDDocument doc = Loader.loadPDF(GeneradorTicketPdf.generar(ticket(80, 30)))) {
            assertEquals(1, doc.getNumberOfPages(), "siempre una sola página");
            largo = doc.getPage(0).getMediaBox().getHeight();
        }
        assertTrue(largo > corto + 300, corto + " → " + largo);
    }

    @Test
    void contieneNumeroTotalLeyendasYTildes() throws Exception {
        try (PDDocument doc = Loader.loadPDF(GeneradorTicketPdf.generar(ticket(80, 2)))) {
            String t = texto(doc);
            assertTrue(t.contains("Ticket N.º 000128"), t);
            assertTrue(t.contains("TOTAL"), t);
            assertTrue(t.contains("S/ 47.00"), t);
            assertTrue(t.contains("VUELTO"), t);
            assertTrue(t.contains("S/ 23.00"), t);
            assertTrue(t.contains("Precios incluyen IGV"), t);
            assertTrue(t.contains("No válido como comprobante de pago"), t);
            assertTrue(t.contains("¡Gracias por tu visita!"), t);
            assertTrue(t.contains("Café Ñañaque"), t);
            assertTrue(t.contains("José Muñoz"), t);
            assertTrue(t.contains("DNI 45871236"), t);
            assertTrue(t.contains("Ref. 004512"), t);
            assertTrue(t.contains("2 × S/ 10.50"), t);
        }
    }

    @Test
    void clienteOcasionalYTextoRaroNoFallan() throws Exception {
        TicketUi base = ticket(58, 1);
        TicketUi raro = new TicketUi(base.negocio(), 7, base.fecha(), null, "Cajero 😀\tuno", null,
                List.of(new TicketUi.Linea("Té\nchai — «especial» ☕", m("1"), m("5"), null)),
                m("5"), List.of(), null, 58);
        try (PDDocument doc = Loader.loadPDF(GeneradorTicketPdf.generar(raro))) {
            String t = texto(doc);
            assertTrue(t.contains("Cliente ocasional"), t);
            assertTrue(t.contains("Ticket N.º 000007"), t);
            assertFalse(t.contains("VUELTO"), t);
        }
    }

    @Test
    void escribeEnArchivo(@TempDir Path dir) throws Exception {
        Path destino = dir.resolve("ticket-000128.pdf");
        GeneradorTicketPdf.generar(ticket(80, 1), destino);
        byte[] bytes = Files.readAllBytes(destino);
        assertTrue(bytes.length > 1000);
        assertEquals("%PDF", new String(bytes, 0, 4));
    }
}
