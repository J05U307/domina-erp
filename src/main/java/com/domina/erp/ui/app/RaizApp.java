package com.domina.erp.ui.app;

import com.domina.erp.ui.componentes.complejos.PaletaComandos;
import com.domina.erp.ui.infra.Preferencias;
import com.domina.erp.ui.tema.Tema;
import javafx.geometry.Pos;
import javafx.geometry.Rectangle2D;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.layout.Pane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Screen;
import javafx.stage.Stage;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

/**
 * Ventana y escena únicas de la aplicación. La raíz es un {@link StackPane}
 * con capas (doc 12, 01 §4):
 * <pre>
 *  capa 0: contenido  → Login o Shell
 *  capa 1: modales    → modales, drawers y confirmaciones (se apilan)
 *  capa 2: toasts     → notificaciones arriba a la derecha
 *  capa 3: paleta     → paleta de comandos (Ctrl+K)
 * </pre>
 */
@Component
@Lazy
public class RaizApp {

    public static final double ANCHO_MINIMO = 1024;
    public static final double ALTO_MINIMO = 640;

    private final StackPane raiz = new StackPane();
    private final StackPane capaContenido = new StackPane();
    private final StackPane capaModal = new StackPane();
    private final VBox capaToasts = new VBox();
    private final StackPane capaPaleta = new StackPane();
    private final ArranqueUi arranque;

    private static volatile RaizApp actual;

    private Stage ventana;
    private Scene escena;

    public RaizApp(ArranqueUi arranque) {
        this.arranque = arranque;
        capaContenido.getStyleClass().add("dm-capa-contenido");
        capaModal.getStyleClass().add("dm-capa-modal");
        capaModal.setPickOnBounds(false);
        capaToasts.getStyleClass().add("dm-capa-toasts");
        capaToasts.setAlignment(Pos.TOP_RIGHT);
        capaToasts.setPickOnBounds(false);
        capaToasts.setFillWidth(false);
        capaPaleta.getStyleClass().add("dm-capa-paleta");
        capaPaleta.setVisible(false);
        capaPaleta.setPickOnBounds(false);
        raiz.getStyleClass().add("dm-raiz");
        raiz.getChildren().addAll(capaContenido, capaModal, capaToasts, capaPaleta);
    }

    /** Crea la escena, aplica el tema y muestra la primera pantalla. */
    public void iniciar(Stage stage, boolean galeria) {
        actual = this;
        this.ventana = stage;
        Preferencias.EstadoVentana guardado = Preferencias.get().getVentana();
        escena = new Scene(raiz, Math.max(ANCHO_MINIMO, guardado.ancho()), Math.max(ALTO_MINIMO, guardado.alto()));
        Tema.aplicar(escena, Preferencias.get().getTema());

        stage.setTitle("Domina ERP · Café de Especialidad");
        stage.getIcons().setAll(Tema.iconosVentana());
        stage.setMinWidth(ANCHO_MINIMO);
        stage.setMinHeight(ALTO_MINIMO);
        stage.setScene(escena);
        ubicar(stage, guardado);
        stage.setOnCloseRequest(e -> guardarVentana());

        if (!galeria) {
            PaletaComandos.instalarAtajosGlobales(escena);
        }
        arranque.mostrarPrimeraPantalla(this, galeria);
        stage.show();
    }

    /** La raíz activa (para overlays creados con {@code new}). {@code null} antes de iniciar. */
    public static RaizApp actual() {
        return actual;
    }

    public void mostrarContenido(Node nodo) {
        capaContenido.getChildren().setAll(nodo);
    }

    public StackPane capaContenido() {
        return capaContenido;
    }

    public StackPane capaModal() {
        return capaModal;
    }

    public VBox capaToasts() {
        return capaToasts;
    }

    public StackPane capaPaleta() {
        return capaPaleta;
    }

    public Pane raiz() {
        return raiz;
    }

    public Scene escena() {
        return escena;
    }

    public Stage ventana() {
        return ventana;
    }

    private void ubicar(Stage stage, Preferencias.EstadoVentana guardado) {
        boolean visible = guardado.tienePosicion() && Screen.getScreens().stream()
                .map(Screen::getVisualBounds)
                .anyMatch(b -> b.intersects(new Rectangle2D(guardado.x(), guardado.y(), 200, 100)));
        if (visible) {
            stage.setX(guardado.x());
            stage.setY(guardado.y());
        } else {
            stage.centerOnScreen();
        }
        stage.setMaximized(guardado.maximizada());
    }

    private void guardarVentana() {
        if (ventana == null) {
            return;
        }
        Preferencias.EstadoVentana anterior = Preferencias.get().getVentana();
        boolean max = ventana.isMaximized();
        Preferencias.get().setVentana(new Preferencias.EstadoVentana(
                max ? anterior.x() : ventana.getX(),
                max ? anterior.y() : ventana.getY(),
                max ? anterior.ancho() : ventana.getWidth(),
                max ? anterior.alto() : ventana.getHeight(),
                max));
    }
}
