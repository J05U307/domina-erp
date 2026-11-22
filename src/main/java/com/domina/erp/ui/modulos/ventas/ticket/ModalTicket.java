package com.domina.erp.ui.modulos.ventas.ticket;

import com.domina.erp.ui.app.RaizApp;
import com.domina.erp.ui.componentes.basicos.Boton;
import com.domina.erp.ui.componentes.overlays.Modal;
import com.domina.erp.ui.componentes.overlays.Toasts;
import com.domina.erp.ui.componentes.overlays.VisorDocumento;
import com.domina.erp.ui.infra.DialogosArchivo;
import com.domina.erp.ui.infra.Formato;
import com.domina.erp.ui.infra.Tareas;
import com.domina.erp.ui.tema.Iconos;
import javafx.geometry.Pos;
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
 * ModalTicket.abrir(ticket);
 * }</pre>
 */
public final class ModalTicket {

    private static final Logger log = LoggerFactory.getLogger(ModalTicket.class);

    /** Aire horizontal del modal alrededor del papel (padding del cuerpo + mesa + sombra). */
    private static final double AIRE_MODAL = 2 * 24 + 2 * 8 + 2 * 12 + 16;

    private final TicketUi ticket;
    private final Modal modal;
    private final Boton guardar;

    private ModalTicket(TicketUi ticket) {
        this.ticket = ticket;
        VistaTicket vista = new VistaTicket(ticket);
        StackPane mesa = new StackPane(vista.nodo());
        mesa.getStyleClass().add("dm-ticket-modal__mesa");
        mesa.setAlignment(Pos.TOP_CENTER);

        guardar = Boton.primario("Guardar PDF", Iconos.PDF).alPulsar(this::guardarPdf);
        Boton cerrar = Boton.secundario("Cerrar");
        modal = Modal.nuevo(LogicaTicket.titulo(ticket.numeroVenta()))
                .subtitulo(Formato.fechaHora(ticket.fecha()) + " · " + Formato.moneda(ticket.total()))
                .contenido(mesa)
                .ancho(Math.max(360, VistaTicket.anchoPx(ticket.anchoMm()) + AIRE_MODAL))
                .focoInicial(() -> guardar.requestFocus())
                .pie(cerrar, guardar);
        cerrar.alPulsar(modal::cerrar);
    }

    /** Abre el modal del ticket (desde cualquier hilo). */
    public static ModalTicket abrir(TicketUi ticket) {
        ModalTicket m = new ModalTicket(ticket);
        m.modal.abrir();
        return m;
    }

    public void cerrar() {
        modal.cerrar();
    }

    private void guardarPdf() {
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
        guardar.cargando(true);
        Tareas.ejecutar(() -> {
            GeneradorTicketPdf.generar(ticket, destino);
            return destino;
        }, p -> {
            guardar.cargando(false);
            log.info("Ticket {} guardado en {}", ticket.numeroVenta(), p);
            Toasts.exito("Ticket guardado").accion("Abrir", () -> VisorDocumento.abrirConSistema(p));
        }, e -> {
            guardar.cargando(false);
            log.warn("No se pudo guardar el ticket en {}", destino, e);
            Toasts.error("No se pudo guardar el ticket");
        });
    }

    static Path conExtensionPdf(Path p) {
        String nombre = p.getFileName().toString();
        return nombre.toLowerCase().endsWith(".pdf") ? p : p.resolveSibling(nombre + ".pdf");
    }
}
