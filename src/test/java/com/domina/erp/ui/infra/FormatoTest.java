package com.domina.erp.ui.infra;

import com.domina.erp.inventario.entity.TipoMovimiento;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class FormatoTest {

    @Test
    void cantidadSinCerosSobrantes() {
        assertThat(Formato.cantidad(new BigDecimal("1.2500"))).isEqualTo("1.25");
        assertThat(Formato.cantidad(new BigDecimal("3.0000"))).isEqualTo("3");
    }

    @Test
    void cantidadConUnidad() {
        assertThat(Formato.cantidad(new BigDecimal("250"), "g")).isEqualTo("250 g");
        assertThat(Formato.cantidad(null, "g")).isEmpty();
    }

    @Test
    void monedaEnSoles() {
        assertThat(Formato.moneda(new BigDecimal("8"))).isEqualTo("S/ 8.00");
    }

    @Test
    void fechaDdMmYyyy() {
        assertThat(Formato.fecha(LocalDate.of(2026, 3, 5))).isEqualTo("05/03/2026");
    }

    @Test
    void legibleDeEnum() {
        assertThat(Formato.legible(TipoMovimiento.AJUSTE_ENTRADA)).isEqualTo("Ajuste entrada");
    }
}
