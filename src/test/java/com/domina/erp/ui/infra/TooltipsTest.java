package com.domina.erp.ui.infra;

import javafx.geometry.Point2D;
import javafx.geometry.Rectangle2D;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Colocación del tooltip: su ventana nunca debe quedar debajo del puntero (en
 * Linux/X11 eso provoca salir/entrar del nodo y el parpadeo).
 */
class TooltipsTest {

    private static final Rectangle2D PANTALLA = new Rectangle2D(0, 0, 1920, 1040);
    private static final double ANCHO = 140;
    private static final double ALTO = 40;

    @Test
    void debajoYALaDerechaDelPuntero() {
        Point2D p = Tooltips.posicion(500, 300, ANCHO, ALTO, PANTALLA);

        assertThat(p.getX()).isEqualTo(500 + Tooltips.SEPARACION_X);
        assertThat(p.getY()).isEqualTo(300 + Tooltips.SEPARACION_Y);
    }

    @Test
    void cercaDelBordeDerechoPasaALaIzquierda() {
        Point2D p = Tooltips.posicion(1900, 300, ANCHO, ALTO, PANTALLA);

        assertThat(p.getX() + ANCHO).isLessThan(1900);
        assertThat(p.getY()).isGreaterThan(300);
    }

    @Test
    void cercaDelBordeInferiorPasaArriba() {
        Point2D p = Tooltips.posicion(500, 1030, ANCHO, ALTO, PANTALLA);

        assertThat(p.getY() + ALTO).isLessThan(1030);
    }

    @Test
    void nuncaCubreAlPunteroEnNingunaParteDeLaPantalla() {
        for (double px = 0; px < PANTALLA.getWidth(); px += 7) {
            for (double py = 0; py < PANTALLA.getHeight(); py += 7) {
                Point2D p = Tooltips.posicion(px, py, ANCHO, ALTO, PANTALLA);
                Rectangle2D ventana = new Rectangle2D(p.getX(), p.getY(), ANCHO, ALTO);

                assertThat(ventana.contains(px, py)).as("puntero (%s, %s)", px, py).isFalse();
                assertThat(PANTALLA.contains(ventana)).as("dentro de la pantalla en (%s, %s)", px, py).isTrue();
            }
        }
    }
}
