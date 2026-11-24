package com.domina.erp.ui.componentes.overlays;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

class LogicaZoomTest {

    @Test
    void limitaYEscalona() {
        assertThat(LogicaZoom.acercar(1)).isEqualTo(1.25);
        assertThat(LogicaZoom.alejar(1)).isEqualTo(0.8);
        assertThat(LogicaZoom.acercar(7.9)).isEqualTo(LogicaZoom.MAXIMO);
        assertThat(LogicaZoom.alejar(0.11)).isEqualTo(LogicaZoom.MINIMO);
        assertThat(LogicaZoom.rueda(1, 40)).isEqualTo(1.1, within(1e-9));
        assertThat(LogicaZoom.rueda(1, -40)).isLessThan(1);
        assertThat(LogicaZoom.rueda(1, 0)).isEqualTo(1);
    }

    @Test
    void ajustaLaPaginaEnteraConTope() {
        // Página A4 a 96 dpi (794×1123) en una vista de 900×700 con margen 24.
        double z = LogicaZoom.ajustar(794, 1123, 900, 700, 24, 2);
        assertThat(1123 * z).isLessThanOrEqualTo(700 - 48 + 1e-6);
        assertThat(794 * z).isLessThanOrEqualTo(900 - 48);
        // Una imagen pequeña no se agranda más allá de su tamaño real.
        assertThat(LogicaZoom.ajustar(100, 80, 900, 700, 24, LogicaZoom.TOPE_AJUSTE_IMAGEN)).isEqualTo(1);
        assertThat(LogicaZoom.ajustar(0, 80, 900, 700, 24, 1)).isEqualTo(1);
    }

    @Test
    void renderizaA1y5DelZoomSinPasarseDePixeles() {
        assertThat(LogicaZoom.escalaRender(0.5, 794, 1123)).isEqualTo(1.5);
        assertThat(LogicaZoom.escalaRender(2, 794, 1123)).isEqualTo(3);
        double enorme = LogicaZoom.escalaRender(8, 794, 1123);
        assertThat(794 * 1123 * enorme * enorme).isLessThanOrEqualTo(LogicaZoom.PIXELES_MAXIMOS + 1);
        assertThat(LogicaZoom.requiereRender(0, 1.5)).isTrue();
        assertThat(LogicaZoom.requiereRender(1.5, 1.5)).isFalse();
        assertThat(LogicaZoom.requiereRender(1.5, 3)).isTrue();
        assertThat(LogicaZoom.requiereRender(6, 1.5)).isTrue();
    }

    @Test
    void textosYPuntoBajoElMouse() {
        assertThat(LogicaZoom.porcentaje(1.256)).isEqualTo("126 %");
        assertThat(LogicaZoom.pagina(0, 3)).isEqualTo("1 / 3");
        assertThat(LogicaZoom.mantenerPunto(0, 500, 400, 600, 100)).isEqualTo(0.5);   // cabe: centrado
        // Contenido 1000 → 2000 con vista 500, mouse en 250 al inicio: el punto 250 pasa a 500.
        assertThat(LogicaZoom.mantenerPunto(0, 1000, 2000, 500, 250)).isEqualTo(250.0 / 1500, within(1e-9));
    }
}
