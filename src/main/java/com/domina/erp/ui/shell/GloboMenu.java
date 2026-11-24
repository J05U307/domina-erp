package com.domina.erp.ui.shell;

import com.domina.erp.ui.tema.Iconos;
import com.domina.erp.ui.tema.Tokens;
import javafx.css.PseudoClass;
import javafx.geometry.Bounds;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.util.List;
import java.util.function.Consumer;

/**
 * "Globito" del menú (flyout): tarjeta con el nombre del módulo como título y
 * la lista de sus páginas; la página activa va resaltada. Tiene una flecha
 * que apunta al ancla: a la izquierda ({@link Lado#DERECHA}, sidebar
 * colapsado) o arriba ({@link Lado#ABAJO}, breadcrumb).
 *
 * <p>Mide su contenido ({@code USE_PREF_SIZE}): nunca se estira. Sin páginas
 * es solo el título (equivale a un tooltip, p. ej. "Inicio"). Lo muestra y
 * cierra {@link ControlGlobos}.</p>
 */
public final class GloboMenu extends StackPane {

    /** Dónde queda el globo respecto de su ancla. */
    public enum Lado { DERECHA, ABAJO }

    private static final PseudoClass ACTIVO = PseudoClass.getPseudoClass("activo");
    private static final double FLECHA = 12;

    private final Lado lado;
    private final VBox tarjeta = new VBox(2);
    private final Label titulo;
    private final Region flecha = new Region();

    public GloboMenu(String titulo, List<PaginaMenu> paginas, PaginaMenu activa, Lado lado,
                     Consumer<PaginaMenu> alElegir) {
        this.lado = lado;
        this.titulo = new Label(titulo);
        getStyleClass().add("dm-globo");
        setAlignment(Pos.TOP_LEFT);
        setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
        setMinSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);

        tarjeta.getStyleClass().add("dm-globo__tarjeta");
        tarjeta.setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
        this.titulo.getStyleClass().add("dm-globo__titulo");
        this.titulo.setMnemonicParsing(false);
        tarjeta.getChildren().add(this.titulo);
        if (paginas.isEmpty()) {
            getStyleClass().add("dm-globo--simple");
        }
        for (PaginaMenu p : paginas) {
            Button opcion = new Button(p.titulo(), Iconos.crear(p.icono(), Tokens.ICONO_SM));
            opcion.getStyleClass().add("dm-globo__opcion");
            opcion.setMnemonicParsing(false);
            opcion.setMaxWidth(Double.MAX_VALUE);
            opcion.setAlignment(Pos.CENTER_LEFT);
            opcion.setGraphicTextGap(Tokens.ESPACIO_MD);
            opcion.pseudoClassStateChanged(ACTIVO, p == activa);
            opcion.setOnAction(e -> alElegir.accept(p));
            tarjeta.getChildren().add(opcion);
        }

        flecha.getStyleClass().addAll("dm-globo__flecha",
                lado == Lado.DERECHA ? "dm-globo__flecha--izquierda" : "dm-globo__flecha--arriba");
        flecha.setManaged(false);
        flecha.setRotate(45);
        flecha.resize(FLECHA, FLECHA);
        flecha.setMouseTransparent(true);
        getChildren().addAll(tarjeta, flecha);
    }

    public Lado lado() {
        return lado;
    }

    /**
     * Ubica la flecha: con {@link Lado#DERECHA} {@code posicion} es la Y (en
     * coordenadas del globo) a la que apunta; con {@link Lado#ABAJO}, la X.
     */
    public void apuntarA(double posicion) {
        double margen = FLECHA + 4;
        if (lado == Lado.DERECHA) {
            double y = Math.max(margen, Math.min(posicion, getHeight() - margen));
            flecha.relocate(-FLECHA / 2, y - FLECHA / 2);
        } else {
            double x = Math.max(margen, Math.min(posicion, getWidth() - margen));
            flecha.relocate(x - FLECHA / 2, -FLECHA / 2);
        }
    }

    /** Centro vertical del título en coordenadas del globo (para alinearlo con el ícono). */
    public double centroTitulo() {
        Bounds b = titulo.getBoundsInParent();
        return tarjeta.getLayoutY() + b.getMinY() + b.getHeight() / 2;
    }

    /** Solo para pruebas: cantidad de opciones (páginas) del globo. */
    int cantidadOpciones() {
        return tarjeta.getChildren().size() - 1;
    }

    /** Solo para pruebas: página resaltada como activa, o {@code null}. */
    String opcionActiva() {
        return tarjeta.getChildren().stream()
                .filter(n -> n instanceof Button b && b.getPseudoClassStates().contains(ACTIVO))
                .map(n -> ((Button) n).getText())
                .findFirst().orElse(null);
    }
}
