package com.domina.erp.ui.componentes.complejos;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class EditorLineasAltoTest {

    @Test
    void altoMideLasLineasHastaElMaximo() {
        assertThat(EditorLineas.altoPara(0, 8)).isEqualTo(190);
        assertThat(EditorLineas.altoPara(1, 8)).isEqualTo(40 + 46 + 2);
        assertThat(EditorLineas.altoPara(3, 8)).isEqualTo(40 + 3 * 46 + 2);
        assertThat(EditorLineas.altoPara(20, 8)).isEqualTo(40 + 8 * 46 + 2);
    }

    @Test
    void reconoceCamposDeLinea() {
        assertThat(EditorLineas.esCampoDeLinea("detalles[2].cantidad")).isTrue();
        assertThat(EditorLineas.esCampoDeLinea("lineas[0]")).isTrue();
        assertThat(EditorLineas.esCampoDeLinea("idProveedor")).isFalse();
        assertThat(EditorLineas.esCampoDeLinea(null)).isFalse();
    }
}
