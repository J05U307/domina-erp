package com.domina.erp.ui.componentes.entradas;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ParserNumerosTest {

    @Test
    void parseaConComaOPunto() {
        assertThat(ParserNumeros.parsear("1,5")).isEqualByComparingTo(new BigDecimal("1.5"));
        assertThat(ParserNumeros.parsear("1.5")).isEqualByComparingTo(new BigDecimal("1.5"));
    }

    @Test
    void textoVacioDevuelveNull() {
        assertThat(ParserNumeros.parsear("")).isNull();
        assertThat(ParserNumeros.parsear(null)).isNull();
        assertThat(ParserNumeros.parsear("  ")).isNull();
    }

    @Test
    void textoNoNumericoLanzaFormatoInvalido() {
        assertThatThrownBy(() -> ParserNumeros.parsear("abc"))
                .isInstanceOf(ParserNumeros.FormatoInvalido.class);
        assertThatThrownBy(() -> ParserNumeros.parsear("1.2.3"))
                .isInstanceOf(ParserNumeros.FormatoInvalido.class);
    }

    @Test
    void puntoFinalSeIgnora() {
        assertThat(ParserNumeros.parsear("5.")).isEqualByComparingTo(new BigDecimal("5"));
    }

    @Test
    void esParcialValidoRespetaNegativos() {
        assertThat(ParserNumeros.esParcialValido("-5", false, 2)).isFalse();
        assertThat(ParserNumeros.esParcialValido("-5", true, 2)).isTrue();
        assertThat(ParserNumeros.esParcialValido("-", true, 2)).isTrue();
        assertThat(ParserNumeros.esParcialValido("-", false, 2)).isFalse();
    }

    @Test
    void esParcialValidoRespetaLimiteDeDecimales() {
        assertThat(ParserNumeros.esParcialValido("1.23", true, 2)).isTrue();
        assertThat(ParserNumeros.esParcialValido("1.234", true, 2)).isFalse();
        assertThat(ParserNumeros.esParcialValido("1.", true, 2)).isTrue();
        assertThat(ParserNumeros.esParcialValido("", true, 2)).isTrue();
        assertThat(ParserNumeros.esParcialValido(null, true, 2)).isTrue();
    }

    @Test
    void esParcialValidoSinDecimales() {
        assertThat(ParserNumeros.esParcialValido("15", true, 0)).isTrue();
        assertThat(ParserNumeros.esParcialValido("1.5", true, 0)).isFalse();
        assertThat(ParserNumeros.esParcialValido("1.", true, 0)).isFalse();
    }

    @Test
    void esParcialValidoRechazaLetras() {
        assertThat(ParserNumeros.esParcialValido("1a", true, -1)).isFalse();
        assertThat(ParserNumeros.esParcialValido("1.2.", true, -1)).isFalse();
    }

    @Test
    void formateaConDecimalesFijos() {
        assertThat(ParserNumeros.formatear(new BigDecimal("8.5"), 2)).isEqualTo("8.50");
        assertThat(ParserNumeros.formatear(new BigDecimal("8"), 0)).isEqualTo("8");
        assertThat(ParserNumeros.formatear(null, 2)).isEmpty();
    }

    @Test
    void formateaConDecimalesLibres() {
        assertThat(ParserNumeros.formatear(new BigDecimal("1.25"), -1)).isEqualTo("1.25");
        assertThat(ParserNumeros.formatear(new BigDecimal("1.00"), -1)).isEqualTo("1");
    }
}
