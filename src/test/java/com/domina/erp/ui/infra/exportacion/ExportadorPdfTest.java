package com.domina.erp.ui.infra.exportacion;

import com.domina.erp.ui.galeria.SeccionExportacion;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.Test;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.*;

class ExportadorPdfTest {

    private static final String NEGOCIO = "Domina Café de Especialidad";

    private static int paginas(byte[] pdf) throws IOException {
        try (PDDocument d = Loader.loadPDF(pdf)) {
            return d.getNumberOfPages();
        }
    }

    private static String texto(byte[] pdf, int pagina) throws IOException {
        try (PDDocument d = Loader.loadPDF(pdf)) {
            PDFTextStripper s = new PDFTextStripper();
            s.setStartPage(pagina);
            s.setEndPage(pagina);
            return s.getText(d);
        }
    }

    @Test
    void generaPdfConTituloTotalesYTildes() throws IOException {
        byte[] pdf = ExportadorPdf.generar(SeccionExportacion.ejemplo(30), NEGOCIO);
        assertTrue(new String(pdf, 0, 5).startsWith("%PDF"));
        String t = texto(pdf, 1);
        assertTrue(t.contains("Reporte de ventas"));
        assertTrue(t.contains("Domina Café de Especialidad"));
        assertTrue(t.contains("Página 1 de " + paginas(pdf)));
        String todo = texto(pdf, 1) + texto(pdf, paginas(pdf));
        assertTrue(todo.contains("Total"));
        assertTrue(todo.contains("Ventas por día"));
        assertTrue(todo.contains("Top productos"));
    }

    @Test
    void masFilasMasPaginas() throws IOException {
        int pocas = paginas(ExportadorPdf.generar(SeccionExportacion.ejemplo(3), NEGOCIO));
        int muchas = paginas(ExportadorPdf.generar(SeccionExportacion.ejemplo(30), NEGOCIO));
        assertTrue(muchas > pocas, "30 filas deben ocupar más páginas que 3: " + pocas + " vs " + muchas);
        assertTrue(muchas >= 2);
    }

    @Test
    void encabezadoDeTablaSeRepiteEnLaSegundaPagina() throws IOException {
        byte[] pdf = ExportadorPdf.generar(SeccionExportacion.ejemplo(30), NEGOCIO);
        assertTrue(paginas(pdf) >= 2);
        assertTrue(texto(pdf, 2).contains("Ganancia (S/)"), "el encabezado debe repetirse en la página 2");
    }

    @Test
    void tablaAnchaUsaPaginaHorizontal() throws IOException {
        var cols = new java.util.ArrayList<ColumnaReporte>();
        var fila = new java.util.ArrayList<Object>();
        for (int i = 0; i < 9; i++) {
            cols.add(ColumnaReporte.texto("Columna número " + i));
            fila.add("Valor de ejemplo largo " + i);
        }
        var doc = new DocumentoReporte("x", "Ancho", null, null, null, null,
                java.util.List.of(new TablaReporte("T", cols, java.util.List.of(fila))));
        try (PDDocument d = Loader.loadPDF(ExportadorPdf.generar(doc, null))) {
            assertTrue(d.getPage(0).getMediaBox().getWidth() > d.getPage(0).getMediaBox().getHeight());
        }
    }
}
