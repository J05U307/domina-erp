package com.domina.erp.ui.infra;

import com.domina.erp.shared.exception.DetalleError;
import com.domina.erp.shared.exception.NegocioException;
import javafx.scene.control.Alert;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Traduce excepciones a mensajes para el usuario.
 * <ul>
 *   <li>{@link NegocioException}: mensaje del Service (con sus detalles).</li>
 *   <li>Error inesperado: mensaje genérico + log.</li>
 * </ul>
 */
public final class Errores {

    private static final Logger log = LoggerFactory.getLogger(Errores.class);

    private Errores() {
    }

    public static void mostrar(Throwable error) {
        Throwable real = Tareas.desenvolver(error);
        String mensaje;
        if (real instanceof NegocioException negocio) {
            mensaje = construirMensaje(negocio);
        } else {
            log.error("Error inesperado", real);
            mensaje = "Ocurrió un error inesperado. Inténtalo de nuevo.";
        }
        Hilos.enUi(() -> {
            Alert alerta = new Alert(Alert.AlertType.WARNING, mensaje);
            alerta.setHeaderText("No se pudo completar");
            alerta.show();
        });
    }

    /** Arma el texto de una {@link NegocioException}: mensaje + una línea por detalle. */
    public static String construirMensaje(NegocioException ex) {
        StringBuilder sb = new StringBuilder(
                ex.getMessage() == null ? "Error de negocio" : ex.getMessage());
        for (DetalleError detalle : ex.getDetalles()) {
            sb.append('\n').append("- ").append(detalle.campo())
                    .append(": ").append(detalle.mensaje());
        }
        return sb.toString();
    }
}
