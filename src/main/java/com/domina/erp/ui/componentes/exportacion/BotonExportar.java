package com.domina.erp.ui.componentes.exportacion;

import com.domina.erp.ui.app.RaizApp;
import com.domina.erp.ui.componentes.basicos.Boton;
import com.domina.erp.ui.componentes.overlays.Toasts;
import com.domina.erp.ui.componentes.overlays.VisorDocumento;
import com.domina.erp.ui.infra.DialogosArchivo;
import com.domina.erp.ui.infra.Tareas;
import com.domina.erp.ui.infra.exportacion.DocumentoReporte;
import com.domina.erp.ui.infra.exportacion.ExportadorCsv;
import com.domina.erp.ui.infra.exportacion.ExportadorPdf;
import com.domina.erp.ui.tema.Iconos;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.MenuItem;
import javafx.stage.FileChooser;
import javafx.stage.Window;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.Supplier;

/**
 * Botón "Exportar" con menú CSV / PDF para cualquier reporte.
 *
 * <p>Recibe un {@code Supplier<DocumentoReporte>} que se evalúa en segundo plano
 * (puede consultar datos) tras elegir el destino con
 * {@link DialogosArchivo#guardar}; el nombre por defecto es
 * {@code documento.nombreArchivo()} + extensión. Al terminar muestra el toast
 * "Reporte exportado" con la acción "Abrir" (CSV con la aplicación del sistema;
 * PDF en {@link VisorDocumento}). Hilo de UI.</p>
 */
public final class BotonExportar extends Boton {

    private static final Logger log = LoggerFactory.getLogger(BotonExportar.class);

    private final Supplier<DocumentoReporte> origen;
    private final Supplier<String> nombreSugerido;
    private final String negocio;

    /**
     * @param origen         arma el documento (se llama fuera del hilo de UI)
     * @param nombreSugerido nombre base sin extensión, evaluado al pulsar (en el hilo de UI)
     * @param negocio        nombre del negocio para la cabecera del PDF ({@code domina.negocio.nombre})
     */
    public BotonExportar(Supplier<DocumentoReporte> origen, Supplier<String> nombreSugerido, String negocio) {
        super("Exportar", Iconos.EXPORTAR, "secundario");
        this.origen = origen;
        this.nombreSugerido = nombreSugerido;
        this.negocio = negocio;
        MenuItem csv = new MenuItem("CSV (para Excel)", Iconos.crear(Iconos.ARCHIVO));
        csv.setOnAction(e -> exportar(Formato.CSV));
        MenuItem pdf = new MenuItem("PDF", Iconos.crear(Iconos.PDF));
        pdf.setOnAction(e -> exportar(Formato.PDF));
        ContextMenu menu = new ContextMenu(csv, pdf);
        setOnAction(e -> menu.show(this, javafx.geometry.Side.BOTTOM, 0, 4));
    }

    public BotonExportar(Supplier<DocumentoReporte> origen, String nombreSugerido, String negocio) {
        this(origen, () -> nombreSugerido, negocio);
    }

    enum Formato {
        CSV("csv", "Archivo CSV (*.csv)"), PDF("pdf", "Documento PDF (*.pdf)");

        final String extension;
        final String descripcion;

        Formato(String extension, String descripcion) {
            this.extension = extension;
            this.descripcion = descripcion;
        }
    }

    private void exportar(Formato formato) {
        FileChooser fc = new FileChooser();
        fc.setTitle("Exportar reporte a " + formato.name());
        fc.setInitialFileName(nombreSugerido.get() + "." + formato.extension);
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter(formato.descripcion, "*." + formato.extension));
        String home = System.getProperty("user.home");
        if (home != null && Files.isDirectory(Path.of(home))) {
            fc.setInitialDirectory(new File(home));
        }
        RaizApp app = RaizApp.actual();
        Window ventana = app == null ? null : app.ventana();
        File elegido = DialogosArchivo.guardar(fc, ventana);
        if (elegido == null) {
            return;
        }
        Path destino = conExtension(elegido.toPath(), formato.extension);
        cargando(true);
        Tareas.ejecutar(() -> {
            DocumentoReporte doc = origen.get();
            if (formato == Formato.CSV) {
                ExportadorCsv.generar(doc, destino);
            } else {
                ExportadorPdf.generar(doc, negocio, destino);
            }
            return destino;
        }, p -> {
            cargando(false);
            log.info("Reporte exportado a {}", p);
            Toasts.exito("Reporte exportado").accion("Abrir", () -> abrir(formato, p));
        }, e -> {
            cargando(false);
            log.warn("No se pudo exportar el reporte a {}", destino, e);
            Toasts.error("No se pudo exportar el reporte");
        });
    }

    private static void abrir(Formato formato, Path archivo) {
        if (formato == Formato.PDF) {
            VisorDocumento.de(archivo).abrir();
        } else {
            VisorDocumento.abrirConSistema(archivo);
        }
    }

    static Path conExtension(Path p, String extension) {
        String nombre = p.getFileName().toString();
        if (nombre.toLowerCase().endsWith("." + extension)) {
            return p;
        }
        return p.resolveSibling(nombre + "." + extension);
    }
}
