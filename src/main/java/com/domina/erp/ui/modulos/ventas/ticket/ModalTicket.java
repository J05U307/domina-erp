package com.domina.erp.ui.modulos.ventas.ticket;

import com.domina.erp.ui.app.RaizApp;
import com.domina.erp.ui.componentes.basicos.Boton;
import com.domina.erp.ui.componentes.overlays.Drawer;
import com.domina.erp.ui.componentes.overlays.Modal;
import com.domina.erp.ui.componentes.overlays.OverlayBase;
import com.domina.erp.ui.componentes.overlays.Toasts;
import com.domina.erp.ui.componentes.overlays.VisorDocumento;
import com.domina.erp.ui.infra.DialogosArchivo;
import com.domina.erp.ui.infra.Formato;
import com.domina.erp.ui.infra.Tareas;
import com.domina.erp.ui.tema.Iconos;
import javafx.geometry.Pos;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.stage.FileChooser;
import javafx.stage.Window;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Modal con la {@link VistaTicket} centrada y las acciones <b>Guardar PDF</b>
 * y <b>Cerrar</b> (también Esc). No hay impresión: el ticket se ve y se guarda
 * en PDF ({@link GeneradorTicketPdf}, en segundo plano). Al guardar, el toast
 * "Ticket guardado" ofrece "Abrir" con la aplicación del sistema.
 *
 * <pre>{@code
 * ModalTicket.abrir(ticket);            // modal centrado (POS)
 * ModalTicket.abrirEnDrawer(ticket);    // panel lateral (Historial de ventas)
 * }</pre>
 *
 * <p>Ambas variantes comparten la vista, el pie y el guardado; solo cambia el overlay.</p>
 */
public final class ModalTicket {

    private static final Logger log = LoggerFactory.getLogger(ModalTicket.class);

    /** Aire horizontal del modal alrededor del papel (padding del cuerpo + mesa + sombra). */
    private static final double AIRE_MODAL = 2 * 24 + 2 * 8 + 2 * 12 + 16;

    private final TicketUi ticket;
    private final OverlayBase<?> overlay;
    private final Boton guardar;

    private ModalTicket(TicketUi ticket, boolean enDrawer) {
        this.ticket = ticket;
        VistaTicket vista = new VistaTicket(ticket);
        StackPane mesa = new StackPane(vista.nodo());
        mesa.getStyleClass().add("dm-ticket-modal__mesa");
        mesa.setAlignment(Pos.TOP_CENTER);
        // La mesa mide el papel: no se estira a lo alto del drawer.
        mesa.setMaxHeight(Region.USE_PREF_SIZE);

        guardar = Boton.primario("Guardar PDF", Iconos.PDF);
        guardar.alPulsar(() -> guardarPdf(ticket, guardar));
        Boton cerrar = Boton.secundario("Cerrar");
        String titulo = LogicaTicket.titulo(ticket.numeroVenta());
        String subtitulo = Formato.fechaHora(ticket.fecha()) + " · " + Formato.moneda(ticket.total());
        double ancho = anchoOverlay(ticket.anchoMm());
        overlay = enDrawer
                ? Drawer.nuevo(titulo).subtitulo(subtitulo).contenido(mesa).ancho(ancho)
                        .focoInicial(() -> guardar.requestFocus()).pie(cerrar, guardar)
                : Modal.nuevo(titulo).subtitulo(subtitulo).contenido(mesa).ancho(ancho)
                        .focoInicial(() -> guardar.requestFocus()).pie(cerrar, guardar);
        cerrar.alPulsar(overlay::cerrar);
    }

    /** Ancho del modal o drawer: el papel más el aire alrededor (mínimo 360 px). */
    static double anchoOverlay(int anchoMm) {
        return Math.max(360, VistaTicket.anchoPx(anchoMm) + AIRE_MODAL);
    }

    /** Abre el modal del ticket (desde cualquier hilo). */
    public static ModalTicket abrir(TicketUi ticket) {
        ModalTicket m = new ModalTicket(ticket, false);
        m.overlay.abrir();
        return m;
    }

    /** Abre el ticket en un {@link Drawer} lateral con Guardar PDF y Cerrar (desde cualquier hilo). */
    public static ModalTicket abrirEnDrawer(TicketUi ticket) {
        ModalTicket m = new ModalTicket(ticket, true);
        m.overlay.abrir();
        return m;
    }

    /** Ejecuta {@code accion} cuando el ticket se cierra (Cerrar, Esc o la X). */
    public ModalTicket alCerrar(Runnable accion) {
        overlay.alCerrar(accion);
        return this;
    }

    public void cerrar() {
        overlay.cerrar();
    }

    /**
     * Pide dónde guardar ({@link DialogosArchivo#guardar}) y genera el PDF del ticket en segundo
     * plano; {@code boton} muestra "cargando" mientras tanto (puede ser {@code null}). Al terminar,
     * el toast "Ticket guardado" ofrece "Abrir". Lo reutiliza el detalle de venta. Hilo de UI.
     */
    public static void guardarPdf(TicketUi ticket, Boton boton) {
        FileChooser fc = new FileChooser();
        fc.setTitle("Guardar ticket en PDF");
        fc.setInitialFileName(LogicaTicket.nombreArchivo(ticket.numeroVenta()));
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("Documento PDF (*.pdf)", "*.pdf"));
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
        Path destino = conExtensionPdf(elegido.toPath());
        if (boton != null) {
            boton.cargando(true);
        }
        Tareas.ejecutar(() -> {
            GeneradorTicketPdf.generar(ticket, destino);
            return destino;
        }, p -> {
            if (boton != null) {
                boton.cargando(false);
            }
            log.info("Ticket {} guardado en {}", ticket.numeroVenta(), p);
            Toasts.exito("Ticket guardado").accion("Abrir", () -> VisorDocumento.abrirConSistema(p));
        }, e -> {
            if (boton != null) {
                boton.cargando(false);
            }
            log.warn("No se pudo guardar el ticket en {}", destino, e);
            Toasts.error("No se pudo guardar el ticket");
        });
    }

    static Path conExtensionPdf(Path p) {
        String nombre = p.getFileName().toString();
        return nombre.toLowerCase().endsWith(".pdf") ? p : p.resolveSibling(nombre + ".pdf");
    }
}
