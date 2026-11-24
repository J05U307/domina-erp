package com.domina.erp.ui.infra.exportacion;

import com.domina.erp.ui.infra.Formato;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDDocumentInformation;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDFont;
import org.apache.pdfbox.pdmodel.font.PDType0Font;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Exporta un {@link DocumentoReporte} a PDF con PDFBox 3.
 *
 * <p>A4 vertical, o horizontal si alguna tabla no cabe en vertical con el
 * ancho natural de sus columnas; márgenes de 15 mm. Cabecera con el logo
 * ({@code /ui/img/logo.png}), nombre del negocio, título, periodo y filtros;
 * KPIs en tarjetas; tablas con encabezado sombreado, filas alternas, montos
 * a la derecha, corte de página automático repitiendo el encabezado y fila
 * de totales en negrita; pie con fecha de generación y "Página N de M".
 * Usa Inter embebida (tildes y ñ). Sin JavaFX: llamar fuera del hilo de UI.</p>
 *
 * <pre>{@code
 * byte[] pdf = ExportadorPdf.generar(doc, "Domina Café de Especialidad");
 * ExportadorPdf.generar(doc, "Domina Café", Path.of("reporte.pdf"));
 * }</pre>
 */
public final class ExportadorPdf {

    private static final Logger log = LoggerFactory.getLogger(ExportadorPdf.class);

    private static final float MM = 72f / 25.4f;
    private static final float MARGEN = 15f * MM;
    private static final float PIE = 24f;
    private static final float PAD = 5f;
    private static final float TAM = 8.5f;
    private static final float ALTO_FILA = 17f;
    private static final float ALTO_ENCABEZADO = 20f;
    private static final float ALTO_TARJETA = 42f;
    private static final float HUECO = 8f;

    private static final Color TEXTO = new Color(0x2B1B12);
    private static final Color MUTED = new Color(0x7E6958);
    private static final Color PRIMARIO = new Color(0x8B5E34);
    private static final Color SUAVE = new Color(0xF1E4D3);
    private static final Color FONDO_ALT = new Color(0xF8F4EE);
    private static final Color BORDE = new Color(0xE4D6C3);
    private static final Color BORDE_FUERTE = new Color(0xCDB89F);

    private ExportadorPdf() {
    }

    /** PDF en memoria. {@code negocio} puede ser null. */
    public static byte[] generar(DocumentoReporte doc, String negocio) {
        try (PDDocument pdf = new PDDocument(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            new Redactor(pdf, doc, negocio).componer();
            pdf.save(out);
            return out.toByteArray();
        } catch (IOException ex) {
            throw new UncheckedIOException("No se pudo generar el PDF del reporte", ex);
        }
    }

    /** Escribe el PDF en {@code destino} (lo reemplaza si existe). */
    public static void generar(DocumentoReporte doc, String negocio, Path destino) {
        try {
            Files.write(destino, generar(doc, negocio));
        } catch (IOException ex) {
            throw new UncheckedIOException("No se pudo escribir el PDF " + destino, ex);
        }
    }

    // ------------------------------------------------------------------ redacción

    private static final class Redactor {
        private final PDDocument pdf;
        private final DocumentoReporte doc;
        private final String negocio;
        private final PDFont normal;
        private final PDFont negrita;
        private final PDFont semi;
        private final Set<Integer> validos = new HashSet<>();
        private final List<PDPage> paginas = new ArrayList<>();
        private PDRectangle tamano;
        private PDPageContentStream cs;
        private float y; // distancia desde el borde superior

        Redactor(PDDocument pdf, DocumentoReporte doc, String negocio) throws IOException {
            this.pdf = pdf;
            this.doc = doc;
            this.negocio = negocio;
            this.normal = fuente("Inter-Regular");
            this.semi = fuente("Inter-SemiBold");
            this.negrita = fuente("Inter-Bold");
        }

        private PDFont fuente(String nombre) throws IOException {
            try (InputStream in = ExportadorPdf.class.getResourceAsStream("/ui/fuentes/" + nombre + ".ttf")) {
                if (in == null) {
                    throw new IOException("Falta la fuente " + nombre);
                }
                return PDType0Font.load(pdf, in, true);
            }
        }

        private float anchoUtil() {
            return tamano.getWidth() - 2 * MARGEN;
        }

        void componer() throws IOException {
            tamano = necesitaHorizontal() ? new PDRectangle(PDRectangle.A4.getHeight(), PDRectangle.A4.getWidth())
                    : PDRectangle.A4;
            nuevaPagina();
            cabecera();
            for (SeccionReporte s : doc.secciones()) {
                switch (s) {
                    case KpisReporte k -> kpis(k);
                    case TablaReporte t -> tabla(t);
                }
            }
            cerrar();
            pies();
            PDDocumentInformation info = pdf.getDocumentInformation();
            info.setTitle(doc.titulo());
            info.setSubject(doc.subtitulo());
            info.setAuthor(doc.usuario());
            info.setCreator("Domina ERP");
            info.setCreationDate(Calendar.getInstance());
        }

        // ------------------------------------------------------------ páginas

        private void cerrar() throws IOException {
            if (cs != null) {
                cs.close();
                cs = null;
            }
        }

        private void nuevaPagina() throws IOException {
            cerrar();
            PDPage p = new PDPage(tamano);
            pdf.addPage(p);
            paginas.add(p);
            cs = new PDPageContentStream(pdf, p);
            y = MARGEN;
            if (paginas.size() > 1) {
                String cont = (negocio == null || negocio.isBlank() ? "" : limpiar(negocio) + "  ·  ")
                        + limpiar(doc.titulo());
                texto(cs, cont, normal, 8f, MARGEN, y + 8f, MUTED);
                linea(cs, MARGEN, py(y + 13f), MARGEN + anchoUtil(), py(y + 13f), BORDE, 0.6f);
                y += 24f;
            }
        }

        private void asegurar(float alto) throws IOException {
            if (y + alto > tamano.getHeight() - limiteInferiorDesdeArriba()) {
                nuevaPagina();
            }
        }

        private float limiteInferiorDesdeArriba() {
            return MARGEN + PIE - 8;
        }

        // ------------------------------------------------------------ cabecera

        private void cabecera() throws IOException {
            float lado = 44f;
            float xTexto = MARGEN;
            PDImageXObject logo = logo();
            if (logo != null) {
                cs.drawImage(logo, MARGEN, py(y + lado), lado, lado);
                xTexto = MARGEN + lado + 12f;
            }
            float yy = y + 11f;
            if (negocio != null && !negocio.isBlank()) {
                texto(cs, limpiar(negocio), semi, 10f, xTexto, yy, MUTED);
                yy += 20f;
            } else {
                yy += 6f;
            }
            texto(cs, limpiar(doc.titulo()), negrita, 18f, xTexto, yy, TEXTO);
            y += lado;
            if (doc.subtitulo() != null && !doc.subtitulo().isBlank()) {
                y += 14f;
                texto(cs, limpiar(doc.subtitulo()), semi, 10f, MARGEN, y, PRIMARIO);
            }
            if (!doc.filtros().isEmpty()) {
                StringBuilder sb = new StringBuilder();
                for (FiltroReporte f : doc.filtros()) {
                    if (sb.length() > 0) {
                        sb.append("   ·   ");
                    }
                    sb.append(f.etiqueta()).append(": ").append(f.valor());
                }
                for (String l : envolver(sb.toString(), normal, 8.5f, anchoUtil())) {
                    y += 12f;
                    texto(cs, l, normal, 8.5f, MARGEN, y, MUTED);
                }
            }
            y += 10f;
            linea(cs, MARGEN, py(y), MARGEN + anchoUtil(), py(y), BORDE_FUERTE, 0.8f);
            y += 16f;
        }

        private PDImageXObject logo() {
            try (InputStream in = ExportadorPdf.class.getResourceAsStream("/ui/img/logo.png")) {
                if (in == null) {
                    return null;
                }
                return PDImageXObject.createFromByteArray(pdf, in.readAllBytes(), "logo");
            } catch (IOException ex) {
                log.warn("No se pudo incrustar el logo en el PDF", ex);
                return null;
            }
        }

        // ------------------------------------------------------------ KPIs

        private void kpis(KpisReporte k) throws IOException {
            titulo(k.titulo(), ALTO_TARJETA + 4f);
            if (k.kpis().isEmpty()) {
                return;
            }
            int cols = Math.min(k.kpis().size(), tamano.getWidth() > tamano.getHeight() ? 5 : 4);
            float ancho = (anchoUtil() - HUECO * (cols - 1)) / cols;
            for (int i = 0; i < k.kpis().size(); i++) {
                int col = i % cols;
                if (col == 0) {
                    asegurar(ALTO_TARJETA);
                }
                KpiReporte kpi = k.kpis().get(i);
                float x = MARGEN + col * (ancho + HUECO);
                float yp = py(y + ALTO_TARJETA);
                cs.setNonStrokingColor(SUAVE);
                cs.addRect(x, yp, ancho, ALTO_TARJETA);
                cs.fill();
                cs.setNonStrokingColor(PRIMARIO);
                cs.addRect(x, yp, 3f, ALTO_TARJETA);
                cs.fill();
                texto(cs, recortar(limpiar(kpi.etiqueta()), normal, 8f, ancho - 18f), normal, 8f, x + 11f, y + 15f, MUTED);
                String valor = limpiar(FormatoReporte.pdf(kpi.valor(), kpi.tipo()));
                if (kpi.tipo() == TipoColumna.MONEDA && !valor.isEmpty()) {
                    valor = "S/ " + valor;
                }
                float tam = 14f;
                while (tam > 8f && ancho(valor, negrita, tam) > ancho - 18f) {
                    tam -= 0.5f;
                }
                texto(cs, valor, negrita, tam, x + 11f, y + 34f, TEXTO);
                if (col == cols - 1 || i == k.kpis().size() - 1) {
                    y += ALTO_TARJETA + HUECO;
                }
            }
            y += 8f;
        }

        // ------------------------------------------------------------ tablas

        private void titulo(String titulo, float restoMinimo) throws IOException {
            if (titulo == null || titulo.isBlank()) {
                asegurar(restoMinimo);
                return;
            }
            asegurar(22f + restoMinimo);
            y += 12f;
            texto(cs, limpiar(titulo), negrita, 11f, MARGEN, y, TEXTO);
            y += 10f;
        }

        private void tabla(TablaReporte t) throws IOException {
            int visibles = Math.min(t.filas().size() + (t.totales() != null ? 1 : 0), 2);
            titulo(t.titulo(), ALTO_ENCABEZADO + Math.max(1, visibles) * ALTO_FILA);
            float[] w = anchos(t, anchoUtil());
            encabezadoTabla(t, w);
            if (t.filas().isEmpty() && t.totales() == null) {
                texto(cs, "Sin datos para este periodo.", normal, TAM, MARGEN + PAD, y + 12f, MUTED);
                y += ALTO_FILA + 6f;
                return;
            }
            int n = 0;
            for (List<Object> fila : t.filas()) {
                if (y + ALTO_FILA > tamano.getHeight() - limiteInferiorDesdeArriba()) {
                    nuevaPagina();
                    encabezadoTabla(t, w);
                }
                fila(t, w, fila, normal, n++ % 2 == 1 ? FONDO_ALT : null, false);
            }
            if (t.totales() != null) {
                if (y + ALTO_FILA > tamano.getHeight() - limiteInferiorDesdeArriba()) {
                    nuevaPagina();
                    encabezadoTabla(t, w);
                }
                fila(t, w, t.totales(), negrita, SUAVE, true);
            }
            linea(cs, MARGEN, py(y), MARGEN + anchoUtil(), py(y), BORDE_FUERTE, 0.6f);
            y += 14f;
        }

        private void encabezadoTabla(TablaReporte t, float[] w) throws IOException {
            cs.setNonStrokingColor(SUAVE);
            cs.addRect(MARGEN, py(y + ALTO_ENCABEZADO), anchoUtil(), ALTO_ENCABEZADO);
            cs.fill();
            linea(cs, MARGEN, py(y + ALTO_ENCABEZADO), MARGEN + anchoUtil(), py(y + ALTO_ENCABEZADO), BORDE_FUERTE, 0.8f);
            float x = MARGEN;
            for (int i = 0; i < w.length; i++) {
                ColumnaReporte c = t.columnas().get(i);
                celda(c.nombre(), c.alineacion(), x, w[i], y + 13.5f, negrita, TEXTO);
                x += w[i];
            }
            y += ALTO_ENCABEZADO;
        }

        private void fila(TablaReporte t, float[] w, List<Object> valores, PDFont f, Color fondo, boolean total)
                throws IOException {
            if (fondo != null) {
                cs.setNonStrokingColor(fondo);
                cs.addRect(MARGEN, py(y + ALTO_FILA), anchoUtil(), ALTO_FILA);
                cs.fill();
            }
            if (total) {
                linea(cs, MARGEN, py(y), MARGEN + anchoUtil(), py(y), BORDE_FUERTE, 0.8f);
            }
            float x = MARGEN;
            for (int i = 0; i < w.length; i++) {
                ColumnaReporte c = t.columnas().get(i);
                celda(FormatoReporte.pdf(valores.get(i), c.tipo()), c.alineacion(), x, w[i], y + 11.8f, f, TEXTO);
                x += w[i];
            }
            y += ALTO_FILA;
        }

        private void celda(String texto, AlineacionColumna alin, float x, float ancho, float yBase, PDFont f, Color c)
                throws IOException {
            String t = recortar(limpiar(texto), f, TAM, ancho - 2 * PAD);
            float tw = ancho(t, f, TAM);
            float tx = switch (alin) {
                case IZQUIERDA -> x + PAD;
                case CENTRO -> x + (ancho - tw) / 2f;
                case DERECHA -> x + ancho - PAD - tw;
            };
            texto(cs, t, f, TAM, tx, yBase, c);
        }

        // ------------------------------------------------------------ anchos

        private float[] natural(TablaReporte t) {
            float[] n = new float[t.columnas().size()];
            for (int i = 0; i < n.length; i++) {
                ColumnaReporte c = t.columnas().get(i);
                float m = ancho(limpiar(c.nombre()), negrita, TAM);
                for (List<Object> fila : t.filas()) {
                    m = Math.max(m, ancho(limpiar(FormatoReporte.pdf(fila.get(i), c.tipo())), normal, TAM));
                }
                if (t.totales() != null) {
                    m = Math.max(m, ancho(limpiar(FormatoReporte.pdf(t.totales().get(i), c.tipo())), negrita, TAM));
                }
                n[i] = Math.min(m, 230f) + 2 * PAD;
            }
            return n;
        }

        private boolean necesitaHorizontal() {
            float vertical = PDRectangle.A4.getWidth() - 2 * MARGEN;
            for (SeccionReporte s : doc.secciones()) {
                if (s instanceof TablaReporte t) {
                    float suma = 0;
                    for (float v : natural(t)) {
                        suma += v;
                    }
                    if (suma > vertical + 0.5f) {
                        return true;
                    }
                }
            }
            return false;
        }

        private float[] anchos(TablaReporte t, float disponible) {
            float[] n = natural(t);
            float suma = 0;
            float texto = 0;
            float fijo = 0;
            for (int i = 0; i < n.length; i++) {
                suma += n[i];
                if (t.columnas().get(i).tipo() == TipoColumna.TEXTO) {
                    texto += n[i];
                } else {
                    fijo += n[i];
                }
            }
            float[] w = n.clone();
            if (suma <= disponible) {
                float extra = disponible - suma;
                float base = texto > 0 ? texto : suma;
                for (int i = 0; i < w.length; i++) {
                    boolean recibe = texto == 0 || t.columnas().get(i).tipo() == TipoColumna.TEXTO;
                    if (recibe) {
                        w[i] += extra * n[i] / base;
                    }
                }
            } else if (texto > 0 && disponible - fijo > 40f * w.length / 2) {
                float f = (disponible - fijo) / texto;
                for (int i = 0; i < w.length; i++) {
                    if (t.columnas().get(i).tipo() == TipoColumna.TEXTO) {
                        w[i] = n[i] * f;
                    }
                }
            } else {
                for (int i = 0; i < w.length; i++) {
                    w[i] = n[i] * disponible / suma;
                }
            }
            return w;
        }

        // ------------------------------------------------------------ pie

        private void pies() throws IOException {
            int total = paginas.size();
            String generado = "Generado el " + Formato.fechaHora(doc.generadoEn())
                    + (doc.usuario() == null || doc.usuario().isBlank() ? "" : " por " + limpiar(doc.usuario()));
            for (int i = 0; i < total; i++) {
                try (PDPageContentStream c = new PDPageContentStream(pdf, paginas.get(i),
                        PDPageContentStream.AppendMode.APPEND, true, true)) {
                    float yl = MARGEN + 14f;
                    linea(c, MARGEN, yl, MARGEN + anchoUtil(), yl, BORDE, 0.6f);
                    texto(c, limpiar(generado), normal, 8f, MARGEN, tamano.getHeight() - MARGEN - 3f, MUTED);
                    String pag = "Página " + (i + 1) + " de " + total;
                    texto(c, pag, normal, 8f, MARGEN + anchoUtil() - ancho(pag, normal, 8f), tamano.getHeight() - MARGEN - 3f, MUTED);
                }
            }
        }

        // ------------------------------------------------------------ primitivas

        /** Convierte "distancia desde arriba" a la coordenada Y de PDF. */
        private float py(float desdeArriba) {
            return tamano.getHeight() - desdeArriba;
        }

        /** Dibuja texto con la base a {@code desdeArriba} del borde superior. */
        private void texto(PDPageContentStream c, String t, PDFont f, float tam, float x, float desdeArriba, Color col)
                throws IOException {
            if (t == null || t.isEmpty()) {
                return;
            }
            c.beginText();
            c.setFont(f, tam);
            c.setNonStrokingColor(col);
            c.newLineAtOffset(x, py(desdeArriba));
            c.showText(t);
            c.endText();
        }

        /** Línea; los pies usan coordenadas PDF directas y el resto también (py ya aplicado). */
        private void linea(PDPageContentStream c, float x1, float y1, float x2, float y2, Color col, float grosor)
                throws IOException {
            c.setStrokingColor(col);
            c.setLineWidth(grosor);
            c.moveTo(x1, y1);
            c.lineTo(x2, y2);
            c.stroke();
        }

        private float ancho(String t, PDFont f, float tam) {
            try {
                return f.getStringWidth(t) / 1000f * tam;
            } catch (IOException | IllegalArgumentException ex) {
                return t.length() * tam * 0.55f;
            }
        }

        private String recortar(String t, PDFont f, float tam, float max) {
            if (ancho(t, f, tam) <= max) {
                return t;
            }
            String corte = t;
            while (corte.length() > 1 && ancho(corte + "…", f, tam) > max) {
                corte = corte.substring(0, corte.length() - 1);
            }
            return corte.stripTrailing() + "…";
        }

        private List<String> envolver(String t, PDFont f, float tam, float max) {
            List<String> lineas = new ArrayList<>();
            StringBuilder actual = new StringBuilder();
            for (String palabra : limpiar(t).split(" ")) {
                String prueba = actual.isEmpty() ? palabra : actual + " " + palabra;
                if (!actual.isEmpty() && ancho(prueba, f, tam) > max) {
                    lineas.add(actual.toString());
                    actual = new StringBuilder(palabra);
                } else {
                    actual = new StringBuilder(prueba);
                }
            }
            if (!actual.isEmpty()) {
                lineas.add(actual.toString());
            }
            return lineas;
        }

        /** Quita saltos de línea y caracteres que la fuente no puede codificar. */
        private String limpiar(String t) {
            if (t == null) {
                return "";
            }
            StringBuilder sb = new StringBuilder(t.length());
            t.codePoints().forEach(cp -> {
                if (Character.isISOControl(cp)) {
                    sb.append(' ');
                } else if (soporta(cp)) {
                    sb.appendCodePoint(cp);
                } else {
                    sb.append('?');
                }
            });
            return sb.toString();
        }

        private boolean soporta(int cp) {
            if (validos.contains(cp)) {
                return true;
            }
            try {
                normal.encode(new String(Character.toChars(cp)));
                validos.add(cp);
                return true;
            } catch (IOException | IllegalArgumentException ex) {
                return false;
            }
        }
    }
}
