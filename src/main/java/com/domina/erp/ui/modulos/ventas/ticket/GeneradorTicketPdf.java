package com.domina.erp.ui.modulos.ventas.ticket;

import com.domina.erp.ui.infra.Formato;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDDocumentInformation;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDFont;
import org.apache.pdfbox.pdmodel.font.PDType0Font;
import org.apache.pdfbox.pdmodel.graphics.image.LosslessFactory;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.awt.image.WritableRaster;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Calendar;
import java.util.List;

/**
 * Genera el PDF del ticket con PDFBox 3: una sola página del ancho exacto del
 * papel térmico (80 o 58 mm) y alto según el contenido (no A4), márgenes de
 * 4 mm, Inter y Liberation Mono embebidas (tildes, "ñ", "¡", "N.º", "×") y el
 * logo en escala de grises. Mismo contenido que {@link VistaTicket}.
 *
 * <pre>{@code
 * byte[] pdf = GeneradorTicketPdf.generar(ticket);
 * GeneradorTicketPdf.generar(ticket, Path.of("ticket-000128.pdf"));
 * }</pre>
 *
 * No usa JavaFX: se puede llamar desde cualquier hilo (y debe hacerse fuera del
 * hilo de UI, con {@code Tareas}).
 */
public final class GeneradorTicketPdf {

    /** Puntos PDF por milímetro. */
    public static final float PT_POR_MM = 72f / 25.4f;
    public static final float MARGEN_MM = 4f;

    private static final float INTERLINEA = 1.28f;
    private static final float HUECO = 6f;

    private GeneradorTicketPdf() {
    }

    /** PDF en memoria. */
    public static byte[] generar(TicketUi ticket) {
        try (PDDocument doc = new PDDocument(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            componer(doc, ticket);
            doc.save(out);
            return out.toByteArray();
        } catch (IOException ex) {
            throw new UncheckedIOException("No se pudo generar el PDF del ticket", ex);
        }
    }

    /** Escribe el PDF en {@code destino} (lo reemplaza si existe). */
    public static void generar(TicketUi ticket, Path destino) throws IOException {
        Files.write(destino, generar(ticket));
    }

    /** Ancho de la página en puntos para un papel de {@code mm} milímetros. */
    public static float anchoPt(int mm) {
        return mm * PT_POR_MM;
    }

    // --------------------------------------------------------------- composición

    private static void componer(PDDocument doc, TicketUi t) throws IOException {
        Fuentes f = new Fuentes(
                cargarFuente(doc, "/ui/fuentes/Inter-Regular.ttf"),
                cargarFuente(doc, "/ui/fuentes/Inter-SemiBold.ttf"),
                cargarFuente(doc, "/ui/fuentes/Inter-Bold.ttf"),
                cargarFuente(doc, "/ui/fuentes/LiberationMono-Regular.ttf"),
                cargarFuente(doc, "/ui/fuentes/LiberationMono-Bold.ttf"));
        PDImageXObject logo = logo(doc);
        float ancho = anchoPt(t.anchoMm());

        // 1.ª pasada: medir el alto. 2.ª: dibujar en una página de ese alto.
        Pluma medida = new Pluma(null, ancho, 0, t.anchoMm(), f);
        dibujar(medida, t, logo);
        float alto = (float) Math.ceil(medida.y + MARGEN_MM * PT_POR_MM);

        PDPage pagina = new PDPage(new PDRectangle(ancho, alto));
        doc.addPage(pagina);
        try (PDPageContentStream cs = new PDPageContentStream(doc, pagina)) {
            dibujar(new Pluma(cs, ancho, alto, t.anchoMm(), f), t, logo);
        }

        PDDocumentInformation info = doc.getDocumentInformation();
        info.setTitle(LogicaTicket.titulo(t.numeroVenta()));
        info.setSubject("Ticket interno de venta");
        info.setCreator("Domina ERP");
        info.setCreationDate(Calendar.getInstance());
    }

    private static void dibujar(Pluma p, TicketUi t, PDImageXObject logo) throws IOException {
        Fuentes f = p.f;
        float base = p.base;

        // Cabecera
        if (logo != null) {
            float lado = (t.anchoMm() == TicketUi.ANCHO_58 ? 12f : 15f) * PT_POR_MM;
            p.imagenCentrada(logo, lado);
            p.espacio(3);
        }
        TicketUi.Negocio n = t.negocio();
        if (!LogicaTicket.vacio(n.nombre())) {
            p.centrado(n.nombre(), f.negrita, base * 1.35f);
        }
        for (String dato : LogicaTicket.datosNegocio(n)) {
            p.centrado(dato, f.normal, base * 0.92f);
        }
        p.separador();

        // Datos de la venta
        p.centrado(LogicaTicket.titulo(t.numeroVenta()), f.negrita, base * 1.15f);
        p.espacio(2);
        p.dato("Fecha", Formato.fechaHora(t.fecha()));
        if (!LogicaTicket.vacio(t.caja())) {
            p.dato("Caja", t.caja());
        }
        if (!LogicaTicket.vacio(t.cajero())) {
            p.dato("Cajero", t.cajero());
        }
        p.dato("Cliente", LogicaTicket.nombreCliente(t.cliente()));
        String doc = LogicaTicket.documentoCliente(t.cliente());
        if (doc != null) {
            p.dato("", doc);
        }
        p.separador();

        // Líneas
        boolean primera = true;
        for (TicketUi.Linea l : t.lineas()) {
            if (!primera) {
                p.espacio(3);
            }
            primera = false;
            p.izquierda(l.descripcion(), f.semi, base);
            p.fila(LogicaTicket.cantidadPorPrecio(l), f.mono, base * 0.92f,
                    Formato.moneda(LogicaTicket.subtotal(l)), f.mono, base, 0);
        }
        p.separador();

        // Total
        p.fila("TOTAL", f.negrita, base * 1.3f, Formato.moneda(t.total()), f.monoNegrita, base * 1.4f, 0);

        // Pagos y vuelto
        if (!t.pagos().isEmpty() || LogicaTicket.muestraVuelto(t)) {
            p.separador();
            for (LogicaTicket.Fila fila : LogicaTicket.filasPagos(t.pagos())) {
                if (fila.detalle()) {
                    p.fila(fila.izquierda(), f.normal, base * 0.92f, fila.derecha(), f.mono, base * 0.88f, 6);
                } else {
                    p.fila(fila.izquierda(), f.semi, base, fila.derecha(), f.mono, base, 0);
                }
            }
            if (LogicaTicket.muestraVuelto(t)) {
                p.espacio(2);
                p.fila("VUELTO", f.negrita, base * 1.1f, Formato.moneda(LogicaTicket.vueltoTotal(t)),
                        f.monoNegrita, base * 1.15f, 0);
            }
        }
        p.separador();

        // Pie
        if (!LogicaTicket.vacio(n.mensajePie())) {
            p.centrado(n.mensajePie(), f.semi, base);
            p.espacio(2);
        }
        for (String leyenda : LogicaTicket.LEYENDAS) {
            p.centrado(leyenda, f.normal, base * 0.85f);
        }
    }

    // ------------------------------------------------------------------ pluma

    private record Fuentes(PDFont normal, PDFont semi, PDFont negrita, PDFont mono, PDFont monoNegrita) {
    }

    /**
     * Cursor que avanza de arriba hacia abajo. Sin {@code cs} solo mide (para
     * calcular el alto de la página); con {@code cs} dibuja.
     */
    private static final class Pluma {
        final PDPageContentStream cs;
        final float ancho;
        final float alto;
        final float margen = MARGEN_MM * PT_POR_MM;
        final float util;
        final float base;
        final Fuentes f;
        float y;

        Pluma(PDPageContentStream cs, float ancho, float alto, int mm, Fuentes f) {
            this.cs = cs;
            this.ancho = ancho;
            this.alto = alto;
            this.util = ancho - 2 * margen;
            this.base = mm == TicketUi.ANCHO_58 ? 7f : 8f;
            this.f = f;
            this.y = margen;
        }

        void espacio(float pt) {
            y += pt;
        }

        void imagenCentrada(PDImageXObject img, float lado) throws IOException {
            float h = lado * img.getHeight() / (float) img.getWidth();
            if (cs != null) {
                cs.drawImage(img, (ancho - lado) / 2, alto - y - h, lado, h);
            }
            y += h;
        }

        void centrado(String texto, PDFont fuente, float tam) throws IOException {
            for (String renglon : envolver(texto, fuente, tam, util)) {
                float w = medir(fuente, tam, renglon);
                escribir(renglon, fuente, tam, (ancho - w) / 2, y);
                y += tam * INTERLINEA;
            }
        }

        void izquierda(String texto, PDFont fuente, float tam) throws IOException {
            for (String renglon : envolver(texto, fuente, tam, util)) {
                escribir(renglon, fuente, tam, margen, y);
                y += tam * INTERLINEA;
            }
        }

        /** Etiqueta gris a la izquierda y valor (que envuelve) alineado a la derecha. */
        void dato(String etiqueta, String valor) throws IOException {
            float tam = base;
            float we = etiqueta.isEmpty() ? 0 : medir(f.normal, tam, etiqueta) + HUECO;
            List<String> renglones = envolver(valor, f.semi, tam, util - we);
            if (!etiqueta.isEmpty()) {
                gris(true);
                escribir(etiqueta, f.normal, tam, margen, y);
                gris(false);
            }
            for (String r : renglones) {
                escribir(r, f.semi, tam, ancho - margen - medir(f.semi, tam, r), y);
                y += tam * INTERLINEA;
            }
            if (renglones.isEmpty()) {
                y += tam * INTERLINEA;
            }
        }

        /** Texto a la izquierda (envuelve) e importe a la derecha en la primera fila. */
        void fila(String izq, PDFont fi, float ti, String der, PDFont fd, float td, float sangria)
                throws IOException {
            float wd = der == null || der.isEmpty() ? 0 : medir(fd, td, der);
            float disponible = util - sangria - (wd > 0 ? wd + HUECO : 0);
            List<String> renglones = envolver(izq, fi, ti, disponible);
            float tam = Math.max(ti, td);
            boolean detalle = sangria > 0 || fi == f.mono;
            float y0 = y;
            for (String r : renglones) {
                gris(detalle);
                escribir(r, fi, ti, margen + sangria, y + (tam - ti) * 0.8f);
                gris(false);
                y += (r == renglones.get(0) ? tam : ti) * INTERLINEA;
            }
            if (renglones.isEmpty()) {
                y += tam * INTERLINEA;
            }
            if (wd > 0) {
                gris(sangria > 0);
                escribir(der, fd, td, ancho - margen - wd, y0 + (tam - td) * 0.8f);
                gris(false);
            }
        }

        void separador() throws IOException {
            y += 5;
            if (cs != null) {
                cs.saveGraphicsState();
                cs.setStrokingColor(0.45f);
                cs.setLineWidth(0.6f);
                cs.setLineDashPattern(new float[]{1.8f, 1.8f}, 0);
                cs.moveTo(margen, alto - y);
                cs.lineTo(ancho - margen, alto - y);
                cs.stroke();
                cs.restoreGraphicsState();
            }
            y += 5;
        }

        private void gris(boolean activo) throws IOException {
            if (cs != null) {
                cs.setNonStrokingColor(activo ? 0.3f : 0f);
            }
        }

        /** {@code arriba} = distancia desde el borde superior hasta la parte alta del renglón. */
        private void escribir(String texto, PDFont fuente, float tam, float x, float arriba) throws IOException {
            if (cs == null || texto.isEmpty()) {
                return;
            }
            cs.beginText();
            cs.setFont(fuente, tam);
            cs.newLineAtOffset(x, alto - arriba - tam * 0.95f);
            cs.showText(texto);
            cs.endText();
        }
    }

    // --------------------------------------------------------------- utilidades

    static List<String> envolver(String texto, PDFont fuente, float tam, float ancho) {
        return LogicaTicket.envolver(limpiar(fuente, texto), ancho, s -> medir(fuente, tam, s));
    }

    static float medir(PDFont fuente, float tam, String s) {
        try {
            return fuente.getStringWidth(s) / 1000f * tam;
        } catch (IOException | IllegalArgumentException ex) {
            return s.length() * tam * 0.6f;
        }
    }

    /** Quita saltos/controles y cambia por "?" lo que la fuente no tiene (p. ej. emojis). */
    static String limpiar(PDFont fuente, String texto) {
        if (texto == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        texto.codePoints().forEach(cp -> {
            if (Character.isISOControl(cp) || Character.isWhitespace(cp)) {
                sb.append(' ');
                return;
            }
            String c = new String(Character.toChars(cp));
            try {
                fuente.encode(c);
                sb.append(c);
            } catch (IOException | IllegalArgumentException ex) {
                sb.append('?');
            }
        });
        return sb.toString();
    }

    private static PDFont cargarFuente(PDDocument doc, String ruta) throws IOException {
        try (InputStream in = GeneradorTicketPdf.class.getResourceAsStream(ruta)) {
            if (in == null) {
                throw new IOException("Falta la fuente " + ruta);
            }
            return PDType0Font.load(doc, in, true);
        }
    }

    private static BufferedImage logoGris;

    /** Logo en escala de grises sobre blanco (mejor contraste en papel térmico). */
    private static PDImageXObject logo(PDDocument doc) throws IOException {
        BufferedImage gris = logoGris();
        return gris == null ? null : LosslessFactory.createFromImage(doc, gris);
    }

    static synchronized BufferedImage logoGris() throws IOException {
        if (logoGris != null) {
            return logoGris;
        }
        try (InputStream in = GeneradorTicketPdf.class.getResourceAsStream("/ui/img/logo.png")) {
            if (in == null) {
                return null;
            }
            BufferedImage color = ImageIO.read(in);
            if (color == null) {
                return null;
            }
            BufferedImage g = new BufferedImage(color.getWidth(), color.getHeight(), BufferedImage.TYPE_BYTE_GRAY);
            WritableRaster raster = g.getRaster();
            for (int y = 0; y < color.getHeight(); y++) {
                for (int x = 0; x < color.getWidth(); x++) {
                    int argb = color.getRGB(x, y);
                    double a = ((argb >>> 24) & 0xFF) / 255.0;
                    double lum = 0.299 * ((argb >> 16) & 0xFF) + 0.587 * ((argb >> 8) & 0xFF) + 0.114 * (argb & 0xFF);
                    // Compone sobre blanco y oscurece un poco para que la tinta no quede pálida.
                    double v = 255 - a * (255 - Math.max(0, lum * 0.85));
                    raster.setSample(x, y, 0, (int) Math.round(Math.min(255, Math.max(0, v))));
                }
            }
            logoGris = g;
            return g;
        }
    }
}
