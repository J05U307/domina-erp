package com.domina.erp.ui.plantillas;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class CalculosDashboardTest {

    @Test
    void columnasSegunAncho() {
        assertThat(CalculosDashboard.columnas(0)).isEqualTo(1);
        assertThat(CalculosDashboard.columnas(600)).isEqualTo(1);
        assertThat(CalculosDashboard.columnas(900)).isEqualTo(2);
        assertThat(CalculosDashboard.columnas(1400)).isEqualTo(3);
        assertThat(CalculosDashboard.columnas(4000)).isEqualTo(CalculosDashboard.COLUMNAS_MAXIMAS);
    }

    @Test
    void ubicaEnFilasRespetandoLasAnchas() {
        assertThat(CalculosDashboard.ubicar(List.of(2, 1, 1), 2)).containsExactly(
                new CalculosDashboard.Celda(0, 0, 2),
                new CalculosDashboard.Celda(1, 0, 1),
                new CalculosDashboard.Celda(1, 1, 1));
    }

    @Test
    void unaAnchaQueNoCabePasaALaSiguienteFila() {
        assertThat(CalculosDashboard.ubicar(List.of(1, 2, 1), 2)).containsExactly(
                new CalculosDashboard.Celda(0, 0, 1),
                new CalculosDashboard.Celda(1, 0, 2),
                new CalculosDashboard.Celda(2, 0, 1));
    }

    @Test
    void enUnaColumnaTodoOcupaUna() {
        assertThat(CalculosDashboard.ubicar(List.of(2, 1), 1)).containsExactly(
                new CalculosDashboard.Celda(0, 0, 1),
                new CalculosDashboard.Celda(1, 0, 1));
    }

    @Test
    void tresColumnas() {
        assertThat(CalculosDashboard.ubicar(List.of(2, 1, 1, 1, 1), 3)).containsExactly(
                new CalculosDashboard.Celda(0, 0, 2),
                new CalculosDashboard.Celda(0, 2, 1),
                new CalculosDashboard.Celda(1, 0, 1),
                new CalculosDashboard.Celda(1, 1, 1),
                new CalculosDashboard.Celda(1, 2, 1));
    }

    @Test
    void porcentajeRedondeado() {
        assertThat(CalculosDashboard.porcentaje(1, 3)).isEqualTo("33 %");
        assertThat(CalculosDashboard.porcentaje(2, 3)).isEqualTo("67 %");
        assertThat(CalculosDashboard.porcentaje(new BigDecimal("12.5"), 50.0)).isEqualTo("25 %");
        assertThat(CalculosDashboard.porcentaje(5, 0)).isEqualTo("0 %");
    }

    @Test
    void textoDelTooltip() {
        assertThat(CalculosDashboard.textoTooltip("Ventas", "Lun", "S/ 10.00")).isEqualTo("Ventas · Lun\nS/ 10.00");
        assertThat(CalculosDashboard.textoTooltip(null, "Efectivo", "S/ 5.00")).isEqualTo("Efectivo\nS/ 5.00");
    }

    @Test
    void formatoNumeroSinCerosDeMas() {
        assertThat(Graficos.NUMERO.apply(1200.0)).isEqualTo("1200");
        assertThat(Graficos.NUMERO.apply(new BigDecimal("2.50"))).isEqualTo("2.5");
    }
}
