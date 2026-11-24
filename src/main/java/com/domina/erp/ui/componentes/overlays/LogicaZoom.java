package com.domina.erp.ui.componentes.overlays;

import java.util.Locale;

/** Cálculos del zoom del {@link LienzoDocumento} (sin JavaFX, para probarlos). */
final class LogicaZoom {

    static final double MINIMO = 0.1;
    static final double MAXIMO = 8.0;
    static final double PASO = 1.25;
    static final double PASO_RUEDA = 1.1;
    /** Ajustar no agranda una imagen más allá de su tamaño real; un PDF, hasta 2×. */
    static final double TOPE_AJUSTE_IMAGEN = 1.0;
    static final double TOPE_AJUSTE_PDF = 2.0;
    /** Píxeles máximos de una página renderizada (≈ 40 MP) para no agotar la memoria. */
    static final double PIXELES_MAXIMOS = 40_000_000;

    private LogicaZoom() {
    }

    static double limitar(double z) {
        return Math.max(MINIMO, Math.min(MAXIMO, z));
    }

    static double acercar(double z) {
        return limitar(z * PASO);
    }

    static double alejar(double z) {
        return limitar(z / PASO);
    }

    /** Ctrl + rueda: {@code deltaY > 0} (rueda hacia arriba) acerca. */
    static double rueda(double z, double deltaY) {
        if (deltaY == 0) {
            return z;
        }
        return limitar(deltaY > 0 ? z * PASO_RUEDA : z / PASO_RUEDA);
    }

    /** Zoom para que la página entera quepa en la vista dejando {@code margen} por lado. */
    static double ajustar(double baseAncho, double baseAlto, double vistaAncho, double vistaAlto, double margen,
                          double tope) {
        if (baseAncho <= 0 || baseAlto <= 0 || vistaAncho <= 0 || vistaAlto <= 0) {
            return 1;
        }
        double w = Math.max(1, vistaAncho - 2 * margen);
        double h = Math.max(1, vistaAlto - 2 * margen);
        return limitar(Math.min(tope, Math.min(w / baseAncho, h / baseAlto)));
    }

    /**
     * Escala (respecto del tamaño al 100 %) con la que se renderiza una página
     * de PDF: 1.5× del zoom (mínimo 1.5) para que se vea nítida, sin pasar de
     * {@link #PIXELES_MAXIMOS}.
     */
    static double escalaRender(double z, double baseAncho, double baseAlto) {
        double escala = Math.max(1, z) * 1.5;
        double pixeles = baseAncho * baseAlto * escala * escala;
        if (pixeles > PIXELES_MAXIMOS && baseAncho > 0 && baseAlto > 0) {
            escala = Math.sqrt(PIXELES_MAXIMOS / (baseAncho * baseAlto));
        }
        return escala;
    }

    /** ¿Hay que volver a renderizar? (la imagen actual quedó corta o demasiado grande para el zoom). */
    static boolean requiereRender(double escalaActual, double escalaNecesaria) {
        return escalaActual <= 0 || escalaActual < escalaNecesaria * 0.9 || escalaActual > escalaNecesaria * 2.5;
    }

    static String porcentaje(double z) {
        return String.format(Locale.ROOT, "%d %%", Math.round(z * 100));
    }

    static String pagina(int indice, int total) {
        return (indice + 1) + " / " + Math.max(1, total);
    }

    /**
     * Posición del scroll (0..1) para que el punto bajo el mouse siga en su
     * sitio tras cambiar el contenido de {@code antes} a {@code despues} px.
     */
    static double mantenerPunto(double valor, double contenidoAntes, double contenidoDespues, double vista,
                                double punto) {
        double rangoAntes = contenidoAntes - vista;
        double rangoDespues = contenidoDespues - vista;
        if (rangoDespues <= 0) {
            return 0.5;
        }
        double absoluto = (rangoAntes > 0 ? valor * rangoAntes : 0) + punto;
        double nuevo = absoluto * (contenidoDespues / Math.max(1, contenidoAntes)) - punto;
        return Math.max(0, Math.min(1, nuevo / rangoDespues));
    }
}
