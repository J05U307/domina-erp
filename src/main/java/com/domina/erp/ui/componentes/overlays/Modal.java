package com.domina.erp.ui.componentes.overlays;

import com.domina.erp.ui.tema.Tokens;

/**
 * Diálogo centrado sobre un velo, con el contenido de fondo desenfocado.
 * Cabecera (título, subtítulo, X), cuerpo con scroll y pie fijo.
 *
 * <pre>{@code
 * Modal.nuevo("Detalle").subtitulo("Pedido 12").contenido(nodo)
 *      .pie(Boton.secundario("Cerrar").alPulsar(() -> ...)).abrir();
 * }</pre>
 *
 * Esc o clic en el velo lo cierran salvo {@link #persistente()}. Tab no sale
 * de él y al cerrar el foco vuelve al nodo que lo tenía. Ver {@link OverlayBase}.
 */
public final class Modal extends OverlayBase<Modal> {

    private Modal(String titulo) {
        super(titulo, Tokens.ANCHO_MODAL_MD);
    }

    public static Modal nuevo(String titulo) {
        return new Modal(titulo);
    }

    @Override
    boolean esDrawer() {
        return false;
    }
}
