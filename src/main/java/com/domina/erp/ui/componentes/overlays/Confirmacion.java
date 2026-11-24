package com.domina.erp.ui.componentes.overlays;

import com.domina.erp.ui.componentes.basicos.Boton;
import com.domina.erp.ui.componentes.tabla.TipoAccion;
import com.domina.erp.ui.tema.Iconos;
import com.domina.erp.ui.tema.Tokens;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;

/**
 * Pregunta de confirmación (modal pequeño). En {@link TipoAccion#PELIGRO} el
 * botón principal es rojo y el foco inicial va a "Cancelar". Enter activa el
 * botón enfocado; Esc, la X o el velo cancelan.
 *
 * <pre>{@code
 * Confirmacion.preguntar("Anular venta", "No se puede deshacer.", "Anular",
 *         TipoAccion.PELIGRO, () -> anular());
 * }</pre>
 */
public final class Confirmacion {

    /** Datos de una pregunta (lo usa {@code AccionFila.confirmar}). */
    public record Pregunta(String titulo, String mensaje, String textoBoton) {
    }

    private Confirmacion() {
    }

    public static void preguntar(String titulo, String mensaje, String textoBoton,
                                 TipoAccion tipo, Runnable siConfirma) {
        preguntar(titulo, mensaje, textoBoton, tipo, siConfirma, null);
    }

    public static void preguntar(String titulo, String mensaje, String textoBoton,
                                 TipoAccion tipo, Runnable siConfirma, Runnable siCancela) {
        preguntar(titulo, mensaje, textoBoton, tipo, "Cancelar", siConfirma, siCancela);
    }

    /** Forma completa, con texto propio para el botón de cancelar ("Seguir editando"). */
    public static void preguntar(String titulo, String mensaje, String textoBoton, TipoAccion tipo,
                                 String textoCancelar, Runnable siConfirma, Runnable siCancela) {
        boolean peligro = tipo == TipoAccion.PELIGRO;

        StackPane icono = new StackPane(Iconos.crear(peligro ? Iconos.ALERTA : Iconos.INFO, Tokens.ICONO_MD));
        icono.getStyleClass().addAll("dm-confirmacion__icono",
                peligro ? "dm-confirmacion__icono--peligro" : "dm-confirmacion__icono--normal");
        icono.setMinSize(40, 40);
        icono.setMaxSize(40, 40);

        Label lblMensaje = new Label(mensaje);
        lblMensaje.setWrapText(true);
        lblMensaje.getStyleClass().add("texto-secundario");
        HBox.setHgrow(lblMensaje, Priority.ALWAYS);
        lblMensaje.setMaxWidth(Double.MAX_VALUE);

        HBox cuerpo = new HBox(Tokens.ESPACIO_LG, icono, lblMensaje);
        cuerpo.setAlignment(Pos.TOP_LEFT);

        Boton cancelar = Boton.secundario(textoCancelar);
        Boton principal = peligro ? Boton.peligro(textoBoton) : Boton.primario(textoBoton);

        boolean[] confirmado = {false};
        Modal modal = Modal.nuevo(titulo)
                .ancho(Tokens.ANCHO_MODAL_SM)
                .contenido(cuerpo)
                .pie(cancelar, principal)
                .focoInicial(peligro ? cancelar : principal)
                .alCerrar(() -> {
                    if (!confirmado[0] && siCancela != null) {
                        siCancela.run();
                    }
                });
        cancelar.setOnAction(e -> modal.cerrar());
        principal.setOnAction(e -> {
            confirmado[0] = true;
            modal.cerrar();
            if (siConfirma != null) {
                siConfirma.run();
            }
        });
        modal.abrir();
    }

    /**
     * Cambios sin guardar antes de salir de algo (otra variante, otro
     * producto, otra página): "Seguir editando" · "Descartar" · <b>"Guardar"</b>
     * (primario y con el foco). {@code guardar} recibe la acción de salida y
     * debe ejecutarla solo si el guardado sale bien (si falla la validación,
     * no la ejecuta y el usuario sigue donde estaba viendo los errores).
     * "Seguir editando", Esc, la X o el velo no hacen nada.
     *
     * <pre>{@code
     * Confirmacion.cambiosSinGuardar("¿Guardar la receta?", "Tiene cambios…",
     *         siguiente -> editor.guardar(siguiente), () -> irA(otra));
     * }</pre>
     */
    public static void cambiosSinGuardar(String titulo, String mensaje,
                                         java.util.function.Consumer<Runnable> guardar, Runnable descartar) {
        StackPane icono = new StackPane(Iconos.crear(Iconos.ALERTA, Tokens.ICONO_MD));
        icono.getStyleClass().addAll("dm-confirmacion__icono", "dm-confirmacion__icono--normal");
        icono.setMinSize(40, 40);
        icono.setMaxSize(40, 40);

        Label lblMensaje = new Label(mensaje);
        lblMensaje.setWrapText(true);
        lblMensaje.getStyleClass().add("texto-secundario");
        HBox.setHgrow(lblMensaje, Priority.ALWAYS);
        lblMensaje.setMaxWidth(Double.MAX_VALUE);
        HBox cuerpo = new HBox(Tokens.ESPACIO_LG, icono, lblMensaje);
        cuerpo.setAlignment(Pos.TOP_LEFT);

        Boton seguir = Boton.fantasma("Seguir editando");
        Boton botonDescartar = Boton.secundario("Descartar");
        Boton botonGuardar = Boton.primario("Guardar", Iconos.GUARDAR);
        Modal modal = Modal.nuevo(titulo)
                .ancho(Tokens.ANCHO_MODAL_SM)
                .contenido(cuerpo)
                .pie(seguir, botonDescartar, botonGuardar)
                .focoInicial(botonGuardar);
        seguir.setOnAction(e -> modal.cerrar());
        botonDescartar.setOnAction(e -> {
            modal.cerrar();
            if (descartar != null) {
                descartar.run();
            }
        });
        botonGuardar.setOnAction(e -> {
            modal.cerrar();
            if (guardar != null) {
                guardar.accept(descartar == null ? () -> { } : descartar);
            }
        });
        modal.abrir();
    }
}
