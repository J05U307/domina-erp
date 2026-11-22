package com.domina.erp.ui.componentes.basicos;

import com.domina.erp.ui.tema.Iconos;
import com.domina.erp.ui.tema.Tokens;
import javafx.beans.property.ReadOnlyBooleanProperty;
import javafx.css.PseudoClass;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ContentDisplay;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.Tooltip;
import javafx.util.Duration;
import org.kordamp.ikonli.Ikon;

/**
 * Botón con las variantes del sistema de diseño (extiende {@link Button}).
 *
 * <pre>{@code
 * Boton.primario("Nuevo insumo", Iconos.MAS).alPulsar(this::nuevo).atajo("Ctrl+N");
 * Boton.peligro("Cerrar caja").cargando(true);
 * Boton.icono(Iconos.EDITAR, "Editar");
 * }</pre>
 */
public class Boton extends Button {

    private static final PseudoClass CARGANDO = PseudoClass.getPseudoClass("cargando");

    private String tooltipBase;
    private String atajo;
    private boolean cargando;
    private Node graficoPrevio;
    private double minAnchoPrevio;
    private boolean deshabilitadoPrevio;
    private ContentDisplay displayPrevio;

    protected Boton(String texto, Ikon icono, String variante) {
        super(texto);
        getStyleClass().addAll("dm-boton", "dm-boton--" + variante);
        if (icono != null) {
            setGraphic(Iconos.crear(icono, Tokens.ICONO_SM));
        }
        setMnemonicParsing(false);
    }

    public static Boton primario(String texto) { return new Boton(texto, null, "primario"); }
    public static Boton primario(String texto, Ikon icono) { return new Boton(texto, icono, "primario"); }
    public static Boton secundario(String texto) { return new Boton(texto, null, "secundario"); }
    public static Boton secundario(String texto, Ikon icono) { return new Boton(texto, icono, "secundario"); }
    public static Boton fantasma(String texto) { return new Boton(texto, null, "fantasma"); }
    public static Boton fantasma(String texto, Ikon icono) { return new Boton(texto, icono, "fantasma"); }
    public static Boton peligro(String texto) { return new Boton(texto, null, "peligro"); }
    public static Boton peligro(String texto, Ikon icono) { return new Boton(texto, icono, "peligro"); }
    public static Boton exito(String texto) { return new Boton(texto, null, "exito"); }
    public static Boton exito(String texto, Ikon icono) { return new Boton(texto, icono, "exito"); }

    /** Botón circular solo con ícono; el texto va en el tooltip. */
    public static Boton icono(Ikon icono, String tooltip) {
        Boton b = new Boton(null, icono, "fantasma");
        b.getStyleClass().add("dm-boton--icono");
        b.setContentDisplay(ContentDisplay.GRAPHIC_ONLY);
        b.tooltip(tooltip);
        b.setAccessibleText(tooltip);
        return b;
    }

    public Boton tamano(Tamano tamano) {
        getStyleClass().removeAll("dm-boton--sm", "dm-boton--lg");
        if (tamano == Tamano.SM) {
            getStyleClass().add("dm-boton--sm");
        } else if (tamano == Tamano.LG) {
            getStyleClass().add("dm-boton--lg");
        }
        return this;
    }

    public Boton alPulsar(Runnable accion) {
        setOnAction(e -> {
            if (!cargando) {
                accion.run();
            }
        });
        return this;
    }

    public Boton tooltip(String texto) {
        this.tooltipBase = texto;
        actualizarTooltip();
        return this;
    }

    /** Agrega "· Ctrl+N" al tooltip. El atajo real lo registra {@code Atajos}. */
    public Boton atajo(String textoAtajo) {
        this.atajo = textoAtajo;
        actualizarTooltip();
        return this;
    }

    public Boton anchoCompleto() {
        setMaxWidth(Double.MAX_VALUE);
        return this;
    }

    /** Muestra un spinner del mismo ancho y bloquea el botón (evita doble clic). */
    public Boton cargando(boolean valor) {
        if (valor == cargando) {
            return this;
        }
        cargando = valor;
        if (valor) {
            minAnchoPrevio = getMinWidth();
            graficoPrevio = getGraphic();
            displayPrevio = getContentDisplay();
            deshabilitadoPrevio = isDisable();
            double ancho = getWidth();
            if (ancho > 0) {
                setMinWidth(ancho);
            }
            ProgressIndicator spinner = new ProgressIndicator();
            spinner.getStyleClass().add("dm-boton__spinner");
            spinner.setPrefSize(22, 22);
            spinner.setMaxSize(22, 22);
            spinner.setMinSize(22, 22);
            setGraphic(spinner);
            setContentDisplay(ContentDisplay.GRAPHIC_ONLY);
            setDisable(true);
        } else {
            setGraphic(graficoPrevio);
            setContentDisplay(displayPrevio);
            setMinWidth(minAnchoPrevio);
            setDisable(deshabilitadoPrevio);
        }
        pseudoClassStateChanged(CARGANDO, valor);
        return this;
    }

    public boolean estaCargando() {
        return cargando;
    }

    /** Vincula el estado de carga a una tarea ({@code Tarea.enCursoProperty()}). */
    public Boton vincularCarga(ReadOnlyBooleanProperty enCurso) {
        cargando(enCurso.get());
        enCurso.addListener((o, a, b) -> cargando(b));
        return this;
    }

    public Boton deshabilitado(boolean valor) {
        setDisable(valor);
        return this;
    }

    private void actualizarTooltip() {
        String texto = tooltipBase == null ? getText() : tooltipBase;
        if (texto == null && atajo == null) {
            setTooltip(null);
            return;
        }
        String completo = (texto == null ? "" : texto) + (atajo == null ? "" : " · " + atajo);
        Tooltip t = new Tooltip(completo);
        t.setShowDelay(Duration.millis(400));
        setTooltip(t);
    }
}
