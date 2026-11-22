package com.domina.erp.ui.modulos.reportes;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class LogicaReportesTest {

    @Test
    void periodoYNombreDeArchivo() {
        LocalDate a = LocalDate.of(2026, 11, 1);
        LocalDate b = LocalDate.of(2026, 11, 22);
        assertThat(LogicaReportes.periodo(a, b)).isEqualTo("01/11/2026 al 22/11/2026");
        assertThat(LogicaReportes.periodo(a, a)).isEqualTo("01/11/2026");
        assertThat(LogicaReportes.nombreArchivo("reporte-compras", a, b)).isEqualTo("reporte-compras-20261101-20261122");
        assertThat(LogicaReportes.nombreArchivo("reporte-compras", a, a)).isEqualTo("reporte-compras-20261101");
    }

    @Test
    void etiquetasDeDias() {
        List<LocalDate> semana = List.of(LocalDate.of(2026, 11, 16), LocalDate.of(2026, 11, 17));
        assertThat(LogicaReportes.etiquetasDias(semana)).containsExactly("lun 16", "mar 17");
        List<LocalDate> mes = new java.util.ArrayList<>();
        for (int d = 1; d <= 22; d++) {
            mes.add(LocalDate.of(2026, 11, d));
        }
        assertThat(LogicaReportes.etiquetasDias(mes)).startsWith("1", "2").endsWith("22").doesNotHaveDuplicates();
        List<LocalDate> cruza = new java.util.ArrayList<>();
        for (int d = 0; d < 12; d++) {
            cruza.add(LocalDate.of(2026, 10, 25).plusDays(d));
        }
        assertThat(LogicaReportes.etiquetasDias(cruza)).startsWith("25/10").endsWith("05/11");
    }

    @Test
    void proporcionesYPorcentajes() {
        assertThat(LogicaReportes.proporcion(new BigDecimal("50"), new BigDecimal("200"))).isEqualTo(0.25);
        assertThat(LogicaReportes.proporcion(new BigDecimal("50"), BigDecimal.ZERO)).isZero();
        assertThat(LogicaReportes.porcentaje(new BigDecimal("1"), new BigDecimal("3"))).isEqualByComparingTo("33.33");
        assertThat(LogicaReportes.porcentaje(BigDecimal.ONE, BigDecimal.ZERO)).isEqualByComparingTo("0");
        assertThat(LogicaReportes.textoPorcentaje(new BigDecimal("45.00"))).isEqualTo("45 %");
        assertThat(LogicaReportes.textoPorcentaje(new BigDecimal("12.46"))).isEqualTo("12.5 %");
        assertThat(LogicaReportes.textoPorcentaje(new BigDecimal("100.00"))).isEqualTo("100 %");
        assertThat(LogicaReportes.contar(1, "compra", "compras")).isEqualTo("1 compra");
        assertThat(LogicaReportes.contar(0, "compra", "compras")).isEqualTo("0 compras");
    }
}
