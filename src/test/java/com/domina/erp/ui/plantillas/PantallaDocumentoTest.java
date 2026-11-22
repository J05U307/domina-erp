package com.domina.erp.ui.plantillas;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class PantallaDocumentoTest {

    @Test
    void totalesDebajoSoloEnAnchosAngostos() {
        assertThat(PantallaDocumento.debeApilar(792)).isTrue();    // 1100 px con sidebar
        assertThat(PantallaDocumento.debeApilar(1092)).isFalse();  // 1400 px con sidebar
        assertThat(PantallaDocumento.debeApilar(PantallaDocumento.ANCHO_PARA_APILAR)).isFalse();
    }

    @Test
    void totalDestacado() {
        assertThat(PantallaDocumento.Total.destacado("Total", "S/ 1.00").destacado()).isTrue();
        assertThat(PantallaDocumento.Total.de("Líneas", "3").destacado()).isFalse();
    }
}
