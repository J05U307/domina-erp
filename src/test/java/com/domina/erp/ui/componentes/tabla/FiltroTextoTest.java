package com.domina.erp.ui.componentes.tabla;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class FiltroTextoTest {

    @Test
    void ignoraTildesEnBusquedaYEnCampos() {
        assertThat(FiltroTexto.coincide("cafe", "Café en grano")).isTrue();
        assertThat(FiltroTexto.coincide("café", "Cafe en grano")).isTrue();
    }

    @Test
    void ignoraMayusculas() {
        assertThat(FiltroTexto.coincide("CAFE", "café en grano")).isTrue();
        assertThat(FiltroTexto.coincide("grano", "CAFÉ EN GRANO")).isTrue();
    }

    @Test
    void todasLasPalabrasDebenAparecer() {
        assertThat(FiltroTexto.coincide("cafe gra", "Café en grano", "kg")).isTrue();
        assertThat(FiltroTexto.coincide("grano kg", "Café en grano", "kg")).isTrue();
        assertThat(FiltroTexto.coincide("cafe xyz", "Café en grano", "kg")).isFalse();
    }

    @Test
    void busquedaVaciaONulaCoincideSiempre() {
        assertThat(FiltroTexto.coincide("", "algo")).isTrue();
        assertThat(FiltroTexto.coincide("   ", "algo")).isTrue();
        assertThat(FiltroTexto.coincide(null, "algo")).isTrue();
    }

    @Test
    void camposNullSeIgnoran() {
        assertThat(FiltroTexto.coincide("ana", null, "Ana Pérez")).isTrue();
        assertThat(FiltroTexto.coincide("nada", null, "Ana Pérez")).isFalse();
        assertThat(FiltroTexto.coincide("ana", (String) null)).isFalse();
    }

    @Test
    void normalizarQuitaTildesYPasaAMinusculas() {
        assertThat(FiltroTexto.normalizar("Café Ñandú")).isEqualTo("cafe nandu");
        assertThat(FiltroTexto.normalizar("  Hola  ")).isEqualTo("hola");
        assertThat(FiltroTexto.normalizar(null)).isEmpty();
    }
}
