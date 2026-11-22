package com.domina.erp.ui.infra;

import javafx.application.Platform;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import javafx.stage.Window;

import java.io.File;
import java.util.function.Supplier;

/**
 * Abre los diálogos nativos de archivos sin alterar la ventana principal.
 *
 * <p>En Linux (GTK + algunos gestores de ventanas) el diálogo nativo
 * des-maximiza o saca de pantalla completa a la ventana dueña, pero JavaFX
 * sigue creyendo que está maximizada: la ventana queda más chica y hay que
 * pulsar "maximizar" dos veces. Aquí se guarda el estado antes de abrir el
 * diálogo y se vuelve a aplicar al cerrarlo (re-sincronizando con el gestor
 * de ventanas). Usar SIEMPRE estos métodos en vez de
 * {@code FileChooser.showOpenDialog/showSaveDialog}.</p>
 */
public final class DialogosArchivo {

    private DialogosArchivo() {
    }

    /** {@link FileChooser#showOpenDialog(Window)} conservando el estado de la ventana. */
    public static File abrir(FileChooser selector, Window dueno) {
        return conVentanaEstable(dueno, () -> selector.showOpenDialog(dueno));
    }

    /** {@link FileChooser#showSaveDialog(Window)} conservando el estado de la ventana. */
    public static File guardar(FileChooser selector, Window dueno) {
        return conVentanaEstable(dueno, () -> selector.showSaveDialog(dueno));
    }

    private static File conVentanaEstable(Window dueno, Supplier<File> dialogo) {
        if (!(dueno instanceof Stage ventana)) {
            return dialogo.get();
        }
        Estado antes = Estado.de(ventana);
        try {
            return dialogo.get();
        } finally {
            // Tras cerrar el diálogo el gestor de ventanas puede aplicar su cambio
            // un instante después: restaurar en el siguiente pulso.
            Platform.runLater(() -> antes.restaurar(ventana));
        }
    }

    private record Estado(boolean pantallaCompleta, boolean maximizada,
                          double x, double y, double ancho, double alto) {

        static Estado de(Stage v) {
            return new Estado(v.isFullScreen(), v.isMaximized(), v.getX(), v.getY(), v.getWidth(), v.getHeight());
        }

        void restaurar(Stage v) {
            if (pantallaCompleta) {
                if (!v.isFullScreen()) {
                    v.setFullScreen(true);
                }
                return;
            }
            if (maximizada) {
                // JavaFX puede seguir marcándola como maximizada aunque el gestor
                // de ventanas la haya achicado: se fuerza un ciclo para re-sincronizar.
                v.setMaximized(false);
                v.setMaximized(true);
                return;
            }
            if (v.getWidth() != ancho || v.getHeight() != alto) {
                v.setWidth(ancho);
                v.setHeight(alto);
                v.setX(x);
                v.setY(y);
            }
        }
    }
}
