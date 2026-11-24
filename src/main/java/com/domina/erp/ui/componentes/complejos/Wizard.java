package com.domina.erp.ui.componentes.complejos;

import com.domina.erp.ui.componentes.basicos.Boton;
import com.domina.erp.ui.infra.Hilos;
import com.domina.erp.ui.tema.Iconos;
import com.domina.erp.ui.tema.Movimiento;
import com.domina.erp.ui.tema.Tokens;
import javafx.css.PseudoClass;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.function.Supplier;

/**
 * Asistente de pasos numerados (p. ej. cierre de caja: contar, revisar
 * diferencia, confirmar). Indicador arriba (círculos con número, check en los
 * completados), contenido del paso actual y botones Atrás / Siguiente /
 * Finalizar. "Siguiente" y "Finalizar" ejecutan la validación del paso; si
 * devuelve {@code false} el paso se sacude y no avanza.
 *
 * <pre>{@code
 * Wizard w = new Wizard(List.of(
 *         new Wizard.Paso("Contar", panelConteo, () -> conteo.validar()),
 *         new Wizard.Paso("Revisar", panelResumen, null),
 *         new Wizard.Paso("Confirmar", panelFinal, null)))
 *     .alCambiarPaso(i -> { if (i == 1) resumen.recalcular(); })
 *     .alFinalizar(terminar -> Tareas.ejecutar(() -> ctrl.cerrar(req),
 *         r -> { terminar.run(); Toasts.exito("Caja cerrada"); }, e -> terminar.run()));
 * }</pre>
 *
 * <p>{@code alFinalizar} acepta un {@code Consumer<Runnable>} (asíncrono: el
 * botón queda en carga hasta que se llame al {@code Runnable} recibido) o un
 * {@code Runnable} (síncrono: el botón está en carga mientras se ejecuta).
 */
public final class Wizard {

    /** Un paso: título para el indicador, contenido y validación opcional (null = siempre válido). */
    public record Paso(String titulo, Node contenido, Supplier<Boolean> validar) {

        public static Paso de(String titulo, Node contenido) {
            return new Paso(titulo, contenido, null);
        }
    }

    private static final PseudoClass ACTUAL = PseudoClass.getPseudoClass("actual");
    private static final PseudoClass COMPLETADO = PseudoClass.getPseudoClass("completado");

    private final List<Paso> pasos;
    private final NavegacionPasos nav;
    private final HBox indicador = new HBox();
    private final StackPane zonaContenido = new StackPane();
    private final Boton atras = Boton.secundario("Atrás", Iconos.FLECHA_IZQ);
    private final Boton siguiente = Boton.primario("Siguiente", Iconos.FLECHA_DER);
    private final Boton finalizar = Boton.primario("Finalizar", Iconos.CHECK);
    private final VBox raiz = new VBox(Tokens.ESPACIO_LG);
    private final List<StackPane> circulos = new ArrayList<>();
    private final List<Label> etiquetas = new ArrayList<>();
    private final List<Region> lineas = new ArrayList<>();

    private IntConsumer alCambiarPaso = i -> { };
    private Consumer<Runnable> alFinalizar;

    public Wizard(List<Paso> pasos) {
        this.pasos = List.copyOf(pasos);
        this.nav = new NavegacionPasos(this.pasos.size());

        indicador.getStyleClass().add("dm-wizard__indicador");
        indicador.setAlignment(Pos.CENTER);
        construirIndicador();

        zonaContenido.getStyleClass().add("dm-wizard__contenido");
        VBox.setVgrow(zonaContenido, Priority.ALWAYS);

        atras.alPulsar(this::retroceder);
        siguiente.alPulsar(this::avanzar);
        finalizar.alPulsar(this::terminar);
        Region espacio = new Region();
        HBox.setHgrow(espacio, Priority.ALWAYS);
        HBox pie = new HBox(Tokens.ESPACIO_SM, atras, espacio, siguiente, finalizar);
        pie.setAlignment(Pos.CENTER_RIGHT);
        pie.getStyleClass().add("dm-wizard__pie");

        raiz.getStyleClass().add("dm-wizard");
        raiz.setPadding(new Insets(Tokens.ESPACIO_SM));
        raiz.getChildren().addAll(indicador, zonaContenido, pie);
        mostrarPaso(false);
    }

    /** Se llama con el índice (base 0) del paso al que se llegó; sirve para recalcular resúmenes. */
    public Wizard alCambiarPaso(IntConsumer oyente) {
        this.alCambiarPaso = oyente == null ? i -> { } : oyente;
        return this;
    }

    /** Finalizar asíncrono: el botón queda en carga hasta llamar al {@code Runnable} recibido. */
    public Wizard alFinalizar(Consumer<Runnable> accion) {
        this.alFinalizar = accion;
        return this;
    }

    /** Finalizar síncrono: el botón está en carga mientras se ejecuta la acción. */
    public Wizard alFinalizar(Runnable accion) {
        this.alFinalizar = terminar -> {
            try {
                accion.run();
            } finally {
                terminar.run();
            }
        };
        return this;
    }

    public Wizard textoFinalizar(String texto) {
        finalizar.setText(texto);
        return this;
    }

    public int pasoActual() {
        return nav.actual();
    }

    /** Vuelve a un paso ya visitado (no se puede saltar hacia adelante). */
    public void irA(int indice) {
        if (nav.irA(indice)) {
            mostrarPaso(true);
        }
    }

    public Boton botonFinalizar() {
        return finalizar;
    }

    public Node nodo() {
        return raiz;
    }

    // ---------------------------------------------------------------- navegación

    private boolean validarActual() {
        Paso paso = pasos.get(nav.actual());
        boolean valido = paso.validar() == null || Boolean.TRUE.equals(paso.validar().get());
        if (!valido) {
            Movimiento.sacudir(zonaContenido);
        }
        return valido;
    }

    private void avanzar() {
        if (validarActual() && nav.avanzar()) {
            mostrarPaso(true);
        }
    }

    private void retroceder() {
        if (nav.retroceder()) {
            mostrarPaso(true);
        }
    }

    private void terminar() {
        if (finalizar.estaCargando() || !validarActual() || alFinalizar == null) {
            return;
        }
        finalizar.cargando(true);
        atras.setDisable(true);
        alFinalizar.accept(() -> Hilos.enUi(() -> {
            finalizar.cargando(false);
            atras.setDisable(!nav.puedeRetroceder());
        }));
    }

    private void mostrarPaso(boolean animar) {
        Node contenido = pasos.get(nav.actual()).contenido();
        zonaContenido.getChildren().setAll(contenido);
        if (animar) {
            Movimiento.entrar(contenido);
        }
        atras.setDisable(!nav.puedeRetroceder());
        siguiente.setVisible(!nav.esUltimo());
        siguiente.setManaged(!nav.esUltimo());
        finalizar.setVisible(nav.esUltimo());
        finalizar.setManaged(nav.esUltimo());
        actualizarIndicador();
        alCambiarPaso.accept(nav.actual());
    }

    // ---------------------------------------------------------------- indicador

    private void construirIndicador() {
        for (int i = 0; i < pasos.size(); i++) {
            final int indice = i;
            StackPane circulo = new StackPane();
            circulo.getStyleClass().add("dm-wizard__circulo");
            circulo.setMinSize(32, 32);
            circulo.setMaxSize(32, 32);
            circulo.setOnMouseClicked(e -> irA(indice));
            circulos.add(circulo);

            Label etiqueta = new Label(pasos.get(i).titulo());
            etiqueta.getStyleClass().add("dm-wizard__titulo");
            etiquetas.add(etiqueta);

            VBox paso = new VBox(6, circulo, etiqueta);
            paso.setAlignment(Pos.CENTER);
            paso.setMinWidth(90);
            indicador.getChildren().add(paso);

            if (i < pasos.size() - 1) {
                Region linea = new Region();
                linea.getStyleClass().add("dm-wizard__linea");
                linea.setMinHeight(2);
                linea.setPrefHeight(2);
                linea.setMaxHeight(2);
                HBox.setHgrow(linea, Priority.ALWAYS);
                // la línea queda a la altura del centro de los círculos
                VBox contenedor = new VBox(linea);
                contenedor.setAlignment(Pos.TOP_CENTER);
                contenedor.setPadding(new Insets(15, 0, 0, 0));
                contenedor.setMinWidth(30);
                HBox.setHgrow(contenedor, Priority.ALWAYS);
                linea.setMaxWidth(Double.MAX_VALUE);
                lineas.add(linea);
                indicador.getChildren().add(contenedor);
            }
        }
    }

    private void actualizarIndicador() {
        for (int i = 0; i < pasos.size(); i++) {
            NavegacionPasos.Estado estado = nav.estado(i);
            StackPane circulo = circulos.get(i);
            circulo.pseudoClassStateChanged(ACTUAL, estado == NavegacionPasos.Estado.ACTUAL);
            circulo.pseudoClassStateChanged(COMPLETADO, estado == NavegacionPasos.Estado.COMPLETADO);
            circulo.setCursor(estado == NavegacionPasos.Estado.COMPLETADO
                    ? javafx.scene.Cursor.HAND : javafx.scene.Cursor.DEFAULT);
            if (estado == NavegacionPasos.Estado.COMPLETADO) {
                circulo.getChildren().setAll(Iconos.crear(Iconos.CHECK, 16));
            } else {
                Label numero = new Label(String.valueOf(i + 1));
                numero.getStyleClass().add("dm-wizard__numero");
                circulo.getChildren().setAll(numero);
            }
            Label etiqueta = etiquetas.get(i);
            etiqueta.pseudoClassStateChanged(ACTUAL, estado == NavegacionPasos.Estado.ACTUAL);
            etiqueta.pseudoClassStateChanged(COMPLETADO, estado == NavegacionPasos.Estado.COMPLETADO);
            if (i < lineas.size()) {
                lineas.get(i).pseudoClassStateChanged(COMPLETADO, estado == NavegacionPasos.Estado.COMPLETADO);
            }
        }
    }
}
