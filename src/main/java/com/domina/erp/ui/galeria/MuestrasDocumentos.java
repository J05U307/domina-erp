package com.domina.erp.ui.galeria;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.imageio.ImageIO;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Herramienta de la Galería: genera (una vez, en una carpeta temporal) una
 * foto de boleta en PNG y una factura de dos páginas en PDF para probar el
 * {@code VisorDocumento} y el {@code CampoArchivo}. Los colores son los de un
 * papel impreso (escala de grises): no forman parte de la interfaz.
 */
public final class MuestrasDocumentos {

    private static final Logger log = LoggerFactory.getLogger(MuestrasDocumentos.class);
    private static Path carpeta;

    private MuestrasDocumentos() {
    }

    public static synchronized Path png() throws IOException {
        Path p = carpeta().resolve("Boleta B001-2045.png");
        if (!Files.exists(p)) {
            ImageIO.write(boleta(), "png", p.toFile());
        }
        return p;
    }

    public static synchronized Path pdf() throws IOException {
        Path p = carpeta().resolve("Factura F001-00123.pdf");
        if (!Files.exists(p)) {
            factura(p);
        }
        return p;
    }

    private static Path carpeta() throws IOException {
        if (carpeta == null) {
            carpeta = Files.createTempDirectory("domina-muestras-");
            carpeta.toFile().deleteOnExit();
            log.debug("Muestras de documentos en {}", carpeta);
        }
        return carpeta;
    }

    private static BufferedImage boleta() {
        int w = 620;
        int h = 900;
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setColor(new Color(0xF4F1EA));
        g.fillRect(0, 0, w, h);
        g.setColor(new Color(0x2B2B2B));
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 30));
        g.drawString("DISTRIBUIDORA LÁCTEOS SAC", 60, 90);
        g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 18));
        g.drawString("RUC 20123456789 · Av. Los Olivos 123, Lima", 60, 124);
        g.setFont(new Font(Font.MONOSPACED, Font.BOLD, 24));
        g.drawString("BOLETA DE VENTA ELECTRÓNICA", 60, 190);
        g.drawString("B001-2045", 60, 222);
        g.setStroke(new BasicStroke(2f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10, new float[]{8, 6}, 0));
        g.drawLine(60, 250, w - 60, 250);
        g.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 20));
        String[][] lineas = {{"12 L  Leche entera", "54.00"}, {"5 kg  Azúcar rubia", "22.50"},
                {"2 kg  Café en grano", "96.00"}, {"3 u   Canela molida", "13.50"}};
        int y = 300;
        for (String[] l : lineas) {
            g.drawString(l[0], 60, y);
            g.drawString(l[1], w - 140, y);
            y += 44;
        }
        g.drawLine(60, y, w - 60, y);
        g.setFont(new Font(Font.MONOSPACED, Font.BOLD, 26));
        g.drawString("TOTAL  S/ 186.00", 60, y + 56);
        g.setFont(new Font(Font.SANS_SERIF, Font.ITALIC, 16));
        g.drawString("Gracias por su compra · 17/11/2026 09:42", 60, h - 70);
        g.dispose();
        return img;
    }

    private static void factura(Path destino) throws IOException {
        try (PDDocument doc = new PDDocument()) {
            PDType1Font negrita = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);
            PDType1Font normal = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
            for (int n = 1; n <= 2; n++) {
                PDPage pagina = new PDPage(PDRectangle.A4);
                doc.addPage(pagina);
                try (PDPageContentStream cs = new PDPageContentStream(doc, pagina)) {
                    float alto = PDRectangle.A4.getHeight();
                    texto(cs, negrita, 20, 56, alto - 70, "Distribuidora Lacteos SAC");
                    texto(cs, normal, 11, 56, alto - 90, "RUC 20123456789 - Av. Los Olivos 123, Lima");
                    texto(cs, negrita, 16, 380, alto - 70, "FACTURA F001-00123");
                    texto(cs, normal, 11, 380, alto - 90, "Fecha: 17/11/2026   Pagina " + n + " de 2");
                    cs.setLineWidth(1f);
                    cs.moveTo(56, alto - 110);
                    cs.lineTo(540, alto - 110);
                    cs.stroke();
                    if (n == 1) {
                        texto(cs, negrita, 12, 56, alto - 140, "Cliente: Domina Cafe de Especialidad");
                        String[][] filas = {{"Leche entera", "12 L", "4.50", "54.00"}, {"Azucar rubia", "5 kg", "4.50", "22.50"},
                                {"Cafe en grano", "2 kg", "48.00", "96.00"}};
                        float y = alto - 180;
                        texto(cs, negrita, 11, 56, y, "Descripcion");
                        texto(cs, negrita, 11, 300, y, "Cantidad");
                        texto(cs, negrita, 11, 390, y, "P. unit.");
                        texto(cs, negrita, 11, 470, y, "Importe");
                        for (String[] f : filas) {
                            y -= 24;
                            texto(cs, normal, 11, 56, y, f[0]);
                            texto(cs, normal, 11, 300, y, f[1]);
                            texto(cs, normal, 11, 390, y, f[2]);
                            texto(cs, normal, 11, 470, y, f[3]);
                        }
                        texto(cs, negrita, 14, 390, y - 50, "Total S/ 172.50");
                    } else {
                        texto(cs, negrita, 13, 56, alto - 150, "Condiciones y observaciones");
                        texto(cs, normal, 11, 56, alto - 175, "Pago al contado. Mercaderia entregada en almacen.");
                        texto(cs, normal, 11, 56, alto - 195, "Representacion impresa de la factura electronica.");
                    }
                }
            }
            doc.save(destino.toFile());
        }
    }

    private static void texto(PDPageContentStream cs, PDType1Font fuente, float tam, float x, float y, String t)
            throws IOException {
        cs.beginText();
        cs.setFont(fuente, tam);
        cs.newLineAtOffset(x, y);
        cs.showText(t);
        cs.endText();
    }
}
