package com.domina.erp.ui.infra;

import javafx.application.Platform;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import javafx.stage.Window;

import java.io.File;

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

    /** En Linux el diálogo nativo no se enlaza a la ventana dueña (ver la clase). */
    private static final boolean LINUX =
            System.getProperty("os.name", "").toLowerCase().contains("linux");

    /** {@link FileChooser#showOpenDialog(Window)} conservando el estado de la ventana. */
    public static File abrir(FileChooser selector, Window dueno) {
        return conVentanaEstable(dueno, d -> selector.showOpenDialog(d));
    }

    /** {@link FileChooser#showSaveDialog(Window)} conservando el estado de la ventana. */
    public static File guardar(FileChooser selector, Window dueno) {
        return conVentanaEstable(dueno, d -> selector.showSaveDialog(d));
    }

    private static File conVentanaEstable(Window dueno, java.util.function.Function<Window, File> dialogo) {
        if (!(dueno instanceof Stage ventana)) {
            return dialogo.apply(dueno);
        }
        Estado antes = Estado.de(ventana);
        // En Linux, un diálogo GTK "transient" de la ventana maximizada hace que el
        // gestor de ventanas la des-maximice en cuanto se abre. Sin dueño no pasa;
        // para que siga siendo modal, la ventana principal ignora el mouse mientras
        // el diálogo está abierto (showXxxDialog bloquea hasta que se cierra).
        Window duenoReal = LINUX ? null : dueno;
        javafx.scene.Parent raiz = ventana.getScene() == null ? null : ventana.getScene().getRoot();
        boolean transparenteAntes = raiz != null && raiz.isMouseTransparent();
        if (LINUX && raiz != null) {
            raiz.setMouseTransparent(true);
        }
        try {
            return dialogo.apply(duenoReal);
        } finally {
            if (LINUX && raiz != null) {
                raiz.setMouseTransparent(transparenteAntes);
            }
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
                // Solo si el gestor de ventanas la achicó de todos modos (JavaFX puede
                // seguir marcándola como maximizada): un ciclo la re-sincroniza.
                boolean achicada = v.getWidth() < ancho - 1 || v.getHeight() < alto - 1 || !v.isMaximized();
                if (achicada) {
                    v.setMaximized(false);
                    v.setMaximized(true);
                }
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
