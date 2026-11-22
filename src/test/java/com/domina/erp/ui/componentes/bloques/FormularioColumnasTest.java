package com.domina.erp.ui.componentes.bloques;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class FormularioColumnasTest {

    @Test
    void columnasSegunAnchoDisponible() {
        // 3 columnas de 220 + 2 huecos de 16 = 692
        assertThat(Formulario.columnasPara(692, 220, 3)).isEqualTo(3);
        assertThat(Formulario.columnasPara(691, 220, 3)).isEqualTo(2);
        assertThat(Formulario.columnasPara(456, 220, 3)).isEqualTo(2);
        assertThat(Formulario.columnasPara(455, 220, 3)).isEqualTo(1);
        assertThat(Formulario.columnasPara(100, 220, 3)).isEqualTo(1);
    }

    @Test
    void respetaElMaximoYSinAnchoUsaElMaximo() {
        assertThat(Formulario.columnasPara(2000, 220, 2)).isEqualTo(2);
        assertThat(Formulario.columnasPara(0, 220, 3)).isEqualTo(3);
    }
}
