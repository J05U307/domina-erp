package com.domina.erp.ui.componentes.complejos;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class LogicaDenominacionesTest {

    @Test
    void sumaExactaSinErroresDeComaFlotante() {
        Map<BigDecimal, Integer> c = new HashMap<>();
        c.put(new BigDecimal("0.10"), 3);
        c.put(new BigDecimal("0.20"), 1);
        assertThat(LogicaDenominaciones.total(c)).isEqualByComparingTo("0.50");
        // 0.1 * 3 en double daría 0.30000000000000004
        assertThat(LogicaDenominaciones.subtotal(new BigDecimal("0.10"), 3)).isEqualTo(new BigDecimal("0.30"));
    }

    @Test
    void totalCombinaBilletesYMonedas() {
        Map<BigDecimal, Integer> c = new HashMap<>();
        for (BigDecimal d : LogicaDenominaciones.BILLETES) {
            c.put(d, 1);
        }
        for (BigDecimal d : LogicaDenominaciones.MONEDAS) {
            c.put(d, 2);
        }
        // 380 + 2 * 8.80
        assertThat(LogicaDenominaciones.total(c)).isEqualByComparingTo("397.60");
    }

    @Test
    void ignoraNulosYNegativos() {
        assertThat(LogicaDenominaciones.subtotal(new BigDecimal("5.00"), null)).isEqualByComparingTo("0");
        assertThat(LogicaDenominaciones.subtotal(new BigDecimal("5.00"), -4)).isEqualByComparingTo("0");
        assertThat(LogicaDenominaciones.total(null)).isEqualByComparingTo("0");
    }

    @Test
    void etiquetas() {
        assertThat(LogicaDenominaciones.etiqueta(new BigDecimal("200.00"))).isEqualTo("S/ 200");
        assertThat(LogicaDenominaciones.etiqueta(new BigDecimal("0.50"))).isEqualTo("S/ 0.50");
        assertThat(LogicaDenominaciones.etiqueta(new BigDecimal("0.10"))).isEqualTo("S/ 0.10");
    }
}
