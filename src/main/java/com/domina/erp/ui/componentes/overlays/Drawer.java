package com.domina.erp.ui.componentes.overlays;

import com.domina.erp.ui.tema.Tokens;

/**
 * Panel lateral anclado a la derecha, a alto completo y de ancho
 * {@link Tokens#ANCHO_DRAWER}; entra deslizando. Misma API que {@link Modal}
 * (cabecera fija, cuerpo con scroll, pie fijo). Ver {@link OverlayBase}.
 */
public final class Drawer extends OverlayBase<Drawer> {

    private Drawer(String titulo) {
        super(titulo, Tokens.ANCHO_DRAWER);
    }

    public static Drawer nuevo(String titulo) {
        return new Drawer(titulo);
    }

    @Override
    boolean esDrawer() {
        return true;
    }
}
