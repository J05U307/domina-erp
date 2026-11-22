package com.domina.erp.ui.componentes.tabla;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class PrioridadColumnasTest {

    @Test
    void anchoAmplioMuestraTodo() {
        assertThat(PrioridadColumnas.prioridadMaxima(1200)).isEqualTo(3);
        assertThat(PrioridadColumnas.prioridadMaxima(900)).isEqualTo(3);
        assertThat(PrioridadColumnas.visible(3, 900)).isTrue();
    }

    @Test
    void menosDe900OcultaPrioridad3() {
        assertThat(PrioridadColumnas.visible(3, 899)).isFalse();
        assertThat(PrioridadColumnas.visible(2, 899)).isTrue();
        assertThat(PrioridadColumnas.visible(2, 700)).isTrue();
    }

    @Test
    void menosDe700OcultaPrioridad2() {
        assertThat(PrioridadColumnas.visible(2, 699)).isFalse();
        assertThat(PrioridadColumnas.visible(1, 300)).isTrue();
        assertThat(PrioridadColumnas.prioridadMaxima(500)).isEqualTo(1);
    }

    @Test
    void sinAnchoTodaviaMuestraTodo() {
        assertThat(PrioridadColumnas.visible(3, 0)).isTrue();
    }

    @Test
    void prioridadesFueraDeRangoSeAcotan() {
        assertThat(PrioridadColumnas.visible(0, 500)).isTrue();
        assertThat(PrioridadColumnas.visible(7, 850)).isFalse();
        assertThat(PrioridadColumnas.visible(7, 1000)).isTrue();
    }
}
