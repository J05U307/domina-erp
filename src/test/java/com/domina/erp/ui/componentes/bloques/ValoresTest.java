package com.domina.erp.ui.componentes.bloques;

import com.domina.erp.shared.enums.Estado;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class ValoresTest {

    /** Objeto de prueba con id, como un DTO de combo. */
    private record Obj(Long id) {
    }

    /** HashMap porque Map.of no admite valores null. */
    private static Valores valores(Object... pares) {
        Map<String, Object> m = new HashMap<>();
        for (int i = 0; i < pares.length; i += 2) {
            m.put((String) pares[i], pares[i + 1]);
        }
        return new Valores(m);
    }

    @Test
    void textoRecortaYVacioDevuelveCadenaVacia() {
        Valores v = valores("nombre", "  Ana  ", "vacio", "   ", "nulo", null);

        assertThat(v.texto("nombre")).isEqualTo("Ana");
        assertThat(v.texto("vacio")).isEmpty();
        assertThat(v.texto("nulo")).isEmpty();
        assertThat(v.texto("ausente")).isEmpty();
    }

    @Test
    void textoONuloDevuelveNullSiVacio() {
        Valores v = valores("nombre", "  Ana  ", "vacio", "   ");

        assertThat(v.textoONulo("nombre")).isEqualTo("Ana");
        assertThat(v.textoONulo("vacio")).isNull();
        assertThat(v.textoONulo("ausente")).isNull();
    }

    @Test
    void decimalSoloDevuelveBigDecimal() {
        Valores v = valores("precio", new BigDecimal("8.50"), "texto", "8.50");

        assertThat(v.decimal("precio")).isEqualByComparingTo("8.50");
        assertThat(v.decimal("texto")).isNull();
        assertThat(v.decimal("ausente")).isNull();
    }

    @Test
    void fechaSoloDevuelveLocalDate() {
        LocalDate hoy = LocalDate.of(2026, 3, 15);
        Valores v = valores("fecha", hoy, "texto", "2026-03-15");

        assertThat(v.fecha("fecha")).isEqualTo(hoy);
        assertThat(v.fecha("texto")).isNull();
    }

    @Test
    void enumeracionDevuelveElValor() {
        Valores v = valores("estado", Estado.ACTIVO);

        assertThat(v.<Estado>enumeracion("estado")).isEqualTo(Estado.ACTIVO);
    }

    @Test
    void idDeConNullDevuelveNull() {
        Valores v = valores("obj", null);

        assertThat(v.idDe("obj", (Obj o) -> o.id())).isNull();
        assertThat(v.idDe("ausente", (Obj o) -> o.id())).isNull();
    }

    @Test
    void idDeConObjetoDevuelveSuId() {
        Valores v = valores("obj", new Obj(42L));

        assertThat(v.idDe("obj", (Obj o) -> o.id())).isEqualTo(42L);
    }
}
