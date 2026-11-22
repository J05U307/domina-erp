package com.domina.erp.ui.componentes.bloques;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class NivelStockTest {

    private static BigDecimal n(String valor) {
        return new BigDecimal(valor);
    }

    @Test
    void inactivoTienePrioridadSobreElStock() {
        assertThat(NivelStock.de(n("50"), n("10"), false)).isEqualTo(NivelStock.INACTIVO);
    }

    @Test
    void sinStock() {
        assertThat(NivelStock.de(n("0"), n("10"), true)).isEqualTo(NivelStock.SIN_STOCK);
        assertThat(NivelStock.de(null, n("10"), true)).isEqualTo(NivelStock.SIN_STOCK);
    }

    @Test
    void bajoCuandoActualEsIgualOMenorQueMinimo() {
        assertThat(NivelStock.de(n("10"), n("10"), true)).isEqualTo(NivelStock.BAJO);
        assertThat(NivelStock.de(n("5"), n("10"), true)).isEqualTo(NivelStock.BAJO);
    }

    @Test
    void cercaHastaUnoCincoVecesElMinimo() {
        assertThat(NivelStock.de(n("12"), n("10"), true)).isEqualTo(NivelStock.CERCA);
        assertThat(NivelStock.de(n("15"), n("10"), true)).isEqualTo(NivelStock.CERCA);
    }

    @Test
    void okPorEncimaDeUnoCincoVecesElMinimo() {
        assertThat(NivelStock.de(n("16"), n("10"), true)).isEqualTo(NivelStock.OK);
    }

    @Test
    void minimoNullSeTomaComoCero() {
        assertThat(NivelStock.de(n("5"), null, true)).isEqualTo(NivelStock.OK);
        assertThat(NivelStock.de(null, null, true)).isEqualTo(NivelStock.SIN_STOCK);
    }

    @Test
    void proporcionCeroSiTodoEsCero() {
        assertThat(NivelStock.proporcion(n("0"), n("0"))).isZero();
        assertThat(NivelStock.proporcion(null, null)).isZero();
    }

    @Test
    void proporcionUnoSiActualDoblaElMinimo() {
        assertThat(NivelStock.proporcion(n("20"), n("10"))).isEqualTo(1.0);
        assertThat(NivelStock.proporcion(n("30"), n("10"))).isEqualTo(1.0);
    }

    @Test
    void proporcionCasoMedio() {
        assertThat(NivelStock.proporcion(n("10"), n("10"))).isEqualTo(0.5);
        assertThat(NivelStock.proporcion(n("5"), n("10"))).isEqualTo(0.25);
    }
}
