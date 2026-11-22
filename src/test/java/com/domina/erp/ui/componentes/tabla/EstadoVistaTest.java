package com.domina.erp.ui.componentes.tabla;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class EstadoVistaTest {

    @Test
    void local() {
        assertThat(EstadoVista.local(true, false, 0, 0)).isEqualTo(EstadoVista.ESQUELETO);
        assertThat(EstadoVista.local(false, true, 0, 0)).isEqualTo(EstadoVista.ERROR);
        assertThat(EstadoVista.local(false, false, 0, 0)).isEqualTo(EstadoVista.VACIO);
        assertThat(EstadoVista.local(false, false, 5, 0)).isEqualTo(EstadoVista.SIN_RESULTADOS);
        assertThat(EstadoVista.local(false, false, 5, 2)).isEqualTo(EstadoVista.DATOS);
    }

    @Test
    void servidor() {
        assertThat(EstadoVista.servidor(true, false, 0, false)).isEqualTo(EstadoVista.ESQUELETO);
        assertThat(EstadoVista.servidor(false, true, 10, false)).isEqualTo(EstadoVista.ERROR);
        assertThat(EstadoVista.servidor(false, false, 0, false)).isEqualTo(EstadoVista.VACIO);
        assertThat(EstadoVista.servidor(false, false, 0, true)).isEqualTo(EstadoVista.SIN_RESULTADOS);
        assertThat(EstadoVista.servidor(false, false, 134, true)).isEqualTo(EstadoVista.DATOS);
    }
}
