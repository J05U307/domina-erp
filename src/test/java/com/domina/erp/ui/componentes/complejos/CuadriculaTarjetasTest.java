package com.domina.erp.ui.componentes.complejos;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class CuadriculaTarjetasTest {

    @Test
    void columnasSegunAnchoMinimo() {
        assertThat(CuadriculaTarjetas.columnas(200, 240, 16)).isEqualTo(1);
        assertThat(CuadriculaTarjetas.columnas(496, 240, 16)).isEqualTo(2);
        assertThat(CuadriculaTarjetas.columnas(495, 240, 16)).isEqualTo(1);
        assertThat(CuadriculaTarjetas.columnas(800, 240, 16)).isEqualTo(3);
        assertThat(CuadriculaTarjetas.columnas(0, 240, 16)).isEqualTo(1);
    }

    @Test
    void anchoLlenaLaFilaSinBajarDelMinimo() {
        assertThat(CuadriculaTarjetas.anchoTarjeta(800, 240, 16)).isEqualTo(256);
        assertThat(CuadriculaTarjetas.anchoTarjeta(200, 240, 16)).isEqualTo(240);
    }

    @Test
    void agrupaEnOrdenDeAparicion() {
        Map<String, List<String>> g = CuadriculaTarjetas.agrupar(
                List.of("kg:Masa", "l:Volumen", "g:Masa", "u:"), s -> s.substring(s.indexOf(':') + 1));

        assertThat(g.keySet()).containsExactly("Masa", "Volumen", "Otros");
        assertThat(g.get("Masa")).containsExactly("kg:Masa", "g:Masa");
    }
}
