package com.domina.erp.ui.componentes.entradas;

import com.domina.erp.ui.componentes.entradas.RangoFechas.Atajo;
import com.domina.erp.ui.componentes.entradas.RangoFechas.Rango;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class RangoFechasTest {

    private static final LocalDate HOY = LocalDate.of(2026, 3, 15);

    @Test
    void hoy() {
        Rango r = Rango.de(Atajo.HOY, HOY);
        assertThat(r.desde()).isEqualTo(LocalDate.of(2026, 3, 15));
        assertThat(r.hasta()).isEqualTo(LocalDate.of(2026, 3, 15));
        assertThat(r.etiqueta()).isEqualTo("Hoy");
    }

    @Test
    void ayer() {
        Rango r = Rango.de(Atajo.AYER, HOY);
        assertThat(r.desde()).isEqualTo(LocalDate.of(2026, 3, 14));
        assertThat(r.hasta()).isEqualTo(LocalDate.of(2026, 3, 14));
        assertThat(r.etiqueta()).isEqualTo("Ayer");
    }

    @Test
    void ultimos7DiasIncluyeHoy() {
        Rango r = Rango.de(Atajo.ULTIMOS_7_DIAS, HOY);
        assertThat(r.desde()).isEqualTo(LocalDate.of(2026, 3, 9));
        assertThat(r.hasta()).isEqualTo(LocalDate.of(2026, 3, 15));
        assertThat(r.etiqueta()).isEqualTo("Últimos 7 días");
    }

    @Test
    void esteMes() {
        Rango r = Rango.de(Atajo.ESTE_MES, HOY);
        assertThat(r.desde()).isEqualTo(LocalDate.of(2026, 3, 1));
        assertThat(r.hasta()).isEqualTo(LocalDate.of(2026, 3, 15));
        assertThat(r.etiqueta()).isEqualTo("Este mes");
    }

    @Test
    void mesAnterior() {
        Rango r = Rango.de(Atajo.MES_ANTERIOR, HOY);
        assertThat(r.desde()).isEqualTo(LocalDate.of(2026, 2, 1));
        assertThat(r.hasta()).isEqualTo(LocalDate.of(2026, 2, 28));
        assertThat(r.etiqueta()).isEqualTo("Mes anterior");
    }

    @Test
    void mesAnteriorDesdeEneroVaADiciembreDelAnioAnterior() {
        Rango r = Rango.de(Atajo.MES_ANTERIOR, LocalDate.of(2026, 1, 15));
        assertThat(r.desde()).isEqualTo(LocalDate.of(2025, 12, 1));
        assertThat(r.hasta()).isEqualTo(LocalDate.of(2025, 12, 31));
    }

    @Test
    void personalizadoConservaOrdenCorrecto() {
        Rango r = Rango.personalizado(LocalDate.of(2026, 3, 1), LocalDate.of(2026, 3, 10));
        assertThat(r.desde()).isEqualTo(LocalDate.of(2026, 3, 1));
        assertThat(r.hasta()).isEqualTo(LocalDate.of(2026, 3, 10));
    }

    @Test
    void personalizadoInvierteFechasAlRevés() {
        Rango r = Rango.personalizado(LocalDate.of(2026, 3, 10), LocalDate.of(2026, 3, 1));
        assertThat(r.desde()).isEqualTo(LocalDate.of(2026, 3, 1));
        assertThat(r.hasta()).isEqualTo(LocalDate.of(2026, 3, 10));
    }
}
