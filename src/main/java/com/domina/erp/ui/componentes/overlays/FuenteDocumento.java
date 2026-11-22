package com.domina.erp.ui.componentes.overlays;

import com.domina.erp.shared.archivos.TipoArchivo;
import javafx.geometry.Dimension2D;
import javafx.scene.image.Image;
import javafx.scene.image.PixelFormat;
import javafx.scene.image.WritableImage;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.rendering.ImageType;
import org.apache.pdfbox.rendering.PDFRenderer;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.Optional;

/**
 * Documento abierto para mostrarlo: una imagen (PNG/JPG, una página) o un PDF
 * (PDFBox, una imagen por página). {@link #abrir} y {@link #renderizar} hacen
 * E/S: llamarlos en segundo plano. El tamaño "base" es el de la página al
 * 100 % en píxeles de pantalla (PDF: puntos × 96/72).
 *
 * <pre>{@code
 * try (FuenteDocumento f = FuenteDocumento.abrir(path)) {
 *     Image primera = f.renderizar(0, 1.5);
 * }
 * }</pre>
 */
public abstract class FuenteDocumento implements AutoCloseable {

    /** El archivo existe pero no es un PDF ni una imagen que se pueda mostrar. */
    public static final class FormatoNoSoportadoException extends IOException {
        public FormatoNoSoportadoException(String mensaje) {
            super(mensaje);
        }
    }

    private static final double PUNTOS_A_PIXELES = 96.0 / 72.0;

    /** Abre según el contenido (firma) y, si no se reconoce, según la extensión. */
    public static FuenteDocumento abrir(Path archivo) throws IOException {
        if (archivo == null || !Files.isRegularFile(archivo)) {
            throw new NoSuchFileException(archivo == null ? "?" : archivo.toString());
        }
        byte[] cabecera;
        try (InputStream in = Files.newInputStream(archivo)) {
            cabecera = in.readNBytes(16);
        }
        Optional<TipoArchivo> tipo = TipoArchivo.deContenido(cabecera)
                .or(() -> TipoArchivo.deNombre(String.valueOf(archivo.getFileName())));
        if (tipo.isEmpty()) {
            throw new FormatoNoSoportadoException("Este tipo de archivo no se puede mostrar aquí.");
        }
        return tipo.get() == TipoArchivo.PDF ? new Pdf(archivo) : new Imagen(archivo);
    }

    /** Miniatura de la primera página (lado mayor ≤ {@code lado} px). En segundo plano. */
    public static Image miniatura(Path archivo, double lado) throws IOException {
        try (FuenteDocumento f = abrir(archivo)) {
            Dimension2D base = f.tamanoBase(0);
            double escala = Math.min(1, lado * 2 / Math.max(base.getWidth(), base.getHeight()));
            return f instanceof Imagen img ? img.reducida(lado * 2) : f.renderizar(0, escala);
        }
    }

    public abstract int paginas();

    public abstract boolean esPdf();

    /** Tamaño de la página al 100 %, en píxeles. */
    public abstract Dimension2D tamanoBase(int pagina);

    /** Imagen de la página a {@code escala} × su tamaño base (las imágenes ignoran la escala). */
    public abstract Image renderizar(int pagina, double escala) throws IOException;

    @Override
    public void close() {
    }

    // ------------------------------------------------------------------ imagen

    static final class Imagen extends FuenteDocumento {

        private final Path archivo;
        private final Image imagen;

        Imagen(Path archivo) throws IOException {
            this.archivo = archivo;
            this.imagen = cargar(archivo, 0);
        }

        private static Image cargar(Path archivo, double lado) throws IOException {
            try (InputStream in = Files.newInputStream(archivo)) {
                Image i = lado > 0 ? new Image(in, lado, lado, true, true) : new Image(in);
                if (i.isError() || i.getWidth() <= 0) {
                    throw new FormatoNoSoportadoException("La imagen está dañada o su formato no se puede mostrar.");
                }
                return i;
            }
        }

        Image reducida(double lado) throws IOException {
            return Math.max(imagen.getWidth(), imagen.getHeight()) <= lado ? imagen : cargar(archivo, lado);
        }

        @Override
        public int paginas() {
            return 1;
        }

        @Override
        public boolean esPdf() {
            return false;
        }

        @Override
        public Dimension2D tamanoBase(int pagina) {
            return new Dimension2D(imagen.getWidth(), imagen.getHeight());
        }

        @Override
        public Image renderizar(int pagina, double escala) {
            return imagen;
        }
    }

    // --------------------------------------------------------------------- PDF

    static final class Pdf extends FuenteDocumento {

        private final PDDocument documento;
        private final PDFRenderer renderer;

        Pdf(Path archivo) throws IOException {
            byte[] contenido = Files.readAllBytes(archivo);
            try {
                // Desde memoria y no desde el archivo: si la tarea de render se cancela
                // (interrupción del hilo), un FileChannel abierto se cerraría a medio
                // leer y PDFBox llenaría el log de ClosedByInterruptException.
                // Los archivos admitidos pesan como máximo unos MB.
                this.documento = Loader.loadPDF(contenido);
            } catch (IOException e) {
                throw new FormatoNoSoportadoException("El PDF está dañado o protegido y no se puede mostrar.");
            }
            this.renderer = new PDFRenderer(documento);
        }

        @Override
        public synchronized int paginas() {
            return documento.getNumberOfPages();
        }

        @Override
        public boolean esPdf() {
            return true;
        }

        @Override
        public synchronized Dimension2D tamanoBase(int pagina) {
            PDPage p = documento.getPage(pagina);
            PDRectangle caja = p.getCropBox();
            boolean girada = p.getRotation() % 180 != 0;
            double w = (girada ? caja.getHeight() : caja.getWidth()) * PUNTOS_A_PIXELES;
            double h = (girada ? caja.getWidth() : caja.getHeight()) * PUNTOS_A_PIXELES;
            return new Dimension2D(w, h);
        }

        /** PDFBox no es seguro entre hilos: los renders se hacen de a uno. */
        @Override
        public synchronized Image renderizar(int pagina, double escala) throws IOException {
            BufferedImage bi = renderer.renderImage(pagina, (float) (escala * PUNTOS_A_PIXELES), ImageType.RGB);
            return aImagenFx(bi);
        }

        @Override
        public synchronized void close() {
            try {
                documento.close();
            } catch (IOException ignorado) {
                // solo lectura: nada que perder
            }
        }
    }

    /** BufferedImage → Image de JavaFX sin javafx-swing. */
    static Image aImagenFx(BufferedImage bi) {
        int w = bi.getWidth();
        int h = bi.getHeight();
        int[] pixeles = bi.getRGB(0, 0, w, h, null, 0, w);
        WritableImage img = new WritableImage(w, h);
        img.getPixelWriter().setPixels(0, 0, w, h, PixelFormat.getIntArgbInstance(), pixeles, 0, w);
        return img;
    }
}
