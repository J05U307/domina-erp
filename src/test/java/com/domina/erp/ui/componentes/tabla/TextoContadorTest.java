package com.domina.erp.ui.componentes.tabla;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class TextoContadorTest {

    @Test
    void localSinFiltro() {
        assertThat(TextoContador.local(12, 12, "categoría", "categorías")).isEqualTo("12 categorías");
        assertThat(TextoContador.local(1, 1, "categoría", "categorías")).isEqualTo("1 categoría");
        assertThat(TextoContador.local(0, 0, "categoría", "categorías")).isEqualTo("0 categorías");
    }

    @Test
    void localFiltrado() {
        assertThat(TextoContador.local(3, 12, "categoría", "categorías")).isEqualTo("3 de 12 categorías");
        assertThat(TextoContador.local(0, 1, "categoría", "categorías")).isEqualTo("0 de 1 categoría");
    }

    @Test
    void servidor() {
        assertThat(TextoContador.servidor(134, "insumo", "insumos")).isEqualTo("134 insumos");
        assertThat(TextoContador.servidor(1, "insumo", "insumos")).isEqualTo("1 insumo");
    }
}
