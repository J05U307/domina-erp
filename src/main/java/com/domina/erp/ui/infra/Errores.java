package com.domina.erp.ui.infra;

import com.domina.erp.shared.exception.DetalleError;
import com.domina.erp.shared.exception.NegocioException;
import com.domina.erp.ui.componentes.overlays.Toasts;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Traduce excepciones a mensajes para el usuario.
 * <ul>
 *   <li>{@link NegocioException}: toast de error con el mensaje del Service (y sus detalles).</li>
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
            mensaje = negocio.getDetalles().isEmpty() && negocio.getMessage() != null
                    ? negocio.getMessage()
                    : construirMensaje(negocio);
        } else {
            log.error("Error inesperado", real);
            mensaje = "Ocurrió un error inesperado";
        }
        Toasts.error(mensaje);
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
