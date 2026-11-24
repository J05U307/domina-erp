package com.domina.erp.ui.galeria;

import com.domina.erp.ui.tema.Tema;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.function.Consumer;
import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.ScrollPane;
import javafx.scene.image.PixelReader;
import javafx.scene.image.WritableImage;
import javax.imageio.ImageIO;
import javafx.util.Duration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Herramienta de desarrollo: recorre todas las secciones de la Galería, en
 * claro y en oscuro, y guarda una captura PNG por cada "página" de scroll
 * ({@code <modo>-<seccion>-<n>.png}). Se activa con
 * {@code --galeria.capturar=/carpeta}; no toca la pantalla real, así que se
 * puede usar mientras se hace otra cosa.
 */
final class CapturasGaleria {

    private static final Logger log = LoggerFactory.getLogger(CapturasGaleria.class);

    private final Scene escena;
    private final ScrollPane scroll;
    private final List<String> ids;
    private final Consumer<String> mostrar;
    private final java.util.Map<String, Runnable> extras;
    private final List<GaleriaComponentes.EscenaPopup> popups;
    private final Path carpeta;
    private final Deque<Consumer<Runnable>> pasos = new ArrayDeque<>();

    CapturasGaleria(Scene escena, ScrollPane scroll, List<String> ids, Consumer<String> mostrar,
                      java.util.Map<String, Runnable> extras, List<GaleriaComponentes.EscenaPopup> popups,
                      Path carpeta) {
        this.escena = escena;
        this.scroll = scroll;
        this.ids = ids;
        this.mostrar = mostrar;
        this.extras = extras;
        this.popups = popups;
        this.carpeta = carpeta;
    }

    void iniciar() {
        try {
            Files.createDirectories(carpeta);
        } catch (IOException ex) {
            log.error("No se pudo crear {}", carpeta, ex);
            return;
        }
        com.domina.erp.ui.infra.Preferencias.get().setReducirAnimaciones(false);
        // Durante la captura se ignora el mouse para que nadie altere la secuencia.
        escena.addEventFilter(javafx.scene.input.MouseEvent.ANY, javafx.event.Event::consume);
        escena.addEventFilter(javafx.scene.input.ScrollEvent.ANY, javafx.event.Event::consume);
        for (Tema.Modo modo : Tema.Modo.values()) {
            pasos.add(siguiente -> {
                Tema.establecer(modo);
                siguiente.run();
            });
            for (String id : ids) {
                pasos.add(siguiente -> {
                    mostrar.accept(id);
                    siguiente.run();
                });
                pasos.add(siguiente -> {
                    planificarPaginas(modo, id);
                    siguiente.run();
                });
            }
            extras.forEach((nombre, abrir) -> pasos.add(siguiente -> {
                abrir.run();
                demorar(900, () -> {
                    guardar(modo, nombre, 0);
                    com.domina.erp.ui.app.RaizApp.actual().capaModal().fireEvent(new javafx.scene.input.KeyEvent(
                            javafx.scene.input.KeyEvent.KEY_PRESSED, "", "", javafx.scene.input.KeyCode.ESCAPE,
                            false, false, false, false));
                    demorar(500, siguiente);
                });
            }));
            for (GaleriaComponentes.EscenaPopup p : popups) {
                pasos.add(siguiente -> {
                    mostrar.accept(p.seccion());
                    demorar(500, () -> {
                        p.abrir().run();
                        demorar(900, () -> {
                            guardar(modo, p.nombre(), 0);
                            guardarVentanasAuxiliares(modo, p.nombre());
                            for (javafx.stage.Window w : List.copyOf(javafx.stage.Window.getWindows())) {
                                if (w.getScene() != escena && w.isShowing()) {
                                    w.hide();
                                }
                            }
                            demorar(300, siguiente);
                        });
                    });
                });
            }
        }
        pasos.add(siguiente -> {
            Tema.establecer(Tema.Modo.CLARO);
            Platform.exit();
        });
        correr();
    }

    private void correr() {
        Consumer<Runnable> paso = pasos.pollFirst();
        if (paso != null) {
            demorar(600, () -> paso.accept(this::correr));
        }
    }

    private void planificarPaginas(Tema.Modo modo, String id) {
        Node contenido = scroll.getContent();
        double alto = contenido.getBoundsInLocal().getHeight();
        double visible = scroll.getViewportBounds().getHeight();
        int n = Math.max(1, (int) Math.ceil(alto / Math.max(1, visible)));
        for (int k = n - 1; k >= 0; k--) {
            int pagina = k;
            pasos.addFirst(siguiente -> {
                scroll.setVvalue(n == 1 ? 0 : (double) pagina / (n - 1));
                demorar(350, () -> {
                    guardar(modo, id, pagina);
                    siguiente.run();
                });
            });
        }
    }

    private void demorar(double ms, Runnable accion) {
        PauseTransition p = new PauseTransition(Duration.millis(ms));
        p.setOnFinished(e -> accion.run());
        p.play();
    }

    private void guardarVentanasAuxiliares(Tema.Modo modo, String nombre) {
        int i = 0;
        for (javafx.stage.Window w : javafx.stage.Window.getWindows()) {
            if (w.getScene() != escena && w.isShowing() && w.getScene() != null) {
                guardarImagen(w.getScene().snapshot(null),
                        carpeta.resolve(modo.name().toLowerCase() + "-" + nombre + "-ventana" + (i++) + ".png"));
            }
        }
    }

    private void guardar(Tema.Modo modo, String id, int pagina) {
        guardarImagen(escena.snapshot(null),
                carpeta.resolve(modo.name().toLowerCase() + "-" + id + "-" + pagina + ".png"));
    }

    private void guardarImagen(WritableImage imagen, Path archivo) {
        int ancho = (int) imagen.getWidth();
        int alto = (int) imagen.getHeight();
        BufferedImage destino = new BufferedImage(ancho, alto, BufferedImage.TYPE_INT_ARGB);
        PixelReader lector = imagen.getPixelReader();
        for (int y = 0; y < alto; y++) {
            for (int x = 0; x < ancho; x++) {
                destino.setRGB(x, y, lector.getArgb(x, y));
            }
        }
        try {
            ImageIO.write(destino, "png", archivo.toFile());
        } catch (IOException ex) {
            log.error("No se pudo guardar {}", archivo, ex);
        }
    }
}
