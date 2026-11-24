package com.domina.erp.ui.tema;

/**
 * Escala de espacios y medidas para código Java ({@code setSpacing},
 * {@code Insets}). Es la misma escala que usa el CSS (doc 12 · 02 §5).
 *
 * <pre>{@code
 * new VBox(Tokens.ESPACIO_MD, a, b);
 * caja.setPadding(new Insets(Tokens.ESPACIO_LG));
 * }</pre>
 */
public final class Tokens {

    public static final double ESPACIO_XS = 4;
    public static final double ESPACIO_SM = 8;
    public static final double ESPACIO_MD = 12;
    public static final double ESPACIO_LG = 16;
    public static final double ESPACIO_XL = 24;
    public static final double ESPACIO_XXL = 32;

    public static final double ANCHO_SIDEBAR = 260;
    public static final double ANCHO_SIDEBAR_COLAPSADO = 72;
    public static final double ALTO_TOPBAR = 60;
    public static final double ANCHO_DRAWER = 560;
    public static final double ANCHO_MODAL_SM = 420;
    public static final double ANCHO_MODAL_MD = 560;
    public static final double ANCHO_MODAL_LG = 720;
    public static final double ANCHO_MAXIMO_FORMULARIO = 720;

    public static final int ICONO_SM = 16;
    public static final int ICONO_MD = 20;
    public static final int ICONO_LG = 32;
    public static final int ICONO_XL = 48;

    private Tokens() {
    }
}
