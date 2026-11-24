package com.domina.erp.ui.modulos.ventas.pos;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LogicaCarritoTest {

    private static final VariantePos LATTE_G = new VariantePos(22, "Latte", "Grande", new BigDecimal("9.00"));
    private static final VariantePos AGUA = new VariantePos(71, "Agua", "", new BigDecimal("3.00"));

    @Test
    void agregarSumaALaMismaVariante() {
        List<LineaCarrito> l = LogicaCarrito.agregar(List.of(), LATTE_G);
        l = LogicaCarrito.agregar(l, AGUA);
        l = LogicaCarrito.agregar(l, LATTE_G.conPrecio(new BigDecimal("9")));
        assertThat(l).hasSize(2);
        assertThat(l.get(0).cantidad()).isEqualTo(2);
        assertThat(LogicaCarrito.total(l)).isEqualByComparingTo("21.00");
        assertThat(LogicaCarrito.unidades(l)).isEqualTo(3);
    }

    @Test
    void cantidadSoloEnteraMayorOIgualAUno() {
        assertThat(LogicaCarrito.parsearCantidad(" 3 ")).isEqualTo(3);
        assertThat(LogicaCarrito.parsearCantidad("0")).isNull();
        assertThat(LogicaCarrito.parsearCantidad("1.5")).isNull();
        assertThat(LogicaCarrito.parsearCantidad("-2")).isNull();
        assertThat(LogicaCarrito.parsearCantidad("")).isNull();
        assertThatThrownBy(() -> new LineaCarrito(AGUA, 0)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void cambiosDePrecioSeDetectanYAplican() {
        List<LineaCarrito> l = List.of(new LineaCarrito(LATTE_G, 2), new LineaCarrito(AGUA, 1));
        Map<Long, BigDecimal> vigentes = Map.of(22L, new BigDecimal("10.00"), 71L, new BigDecimal("3"));
        List<CambioPrecio> c = LogicaCarrito.cambios(l, vigentes);
        assertThat(c).hasSize(1);
        assertThat(c.get(0).mensaje()).isEqualTo("El precio de Latte Grande cambió de S/ 9.00 a S/ 10.00");
        List<LineaCarrito> nuevas = LogicaCarrito.conPrecios(l, vigentes);
        assertThat(LogicaCarrito.total(nuevas)).isEqualByComparingTo("23.00");
        assertThat(nuevas.get(1)).isSameAs(l.get(1));
    }

    @Test
    void nombreCompletoYRangoDePrecio() {
        assertThat(LATTE_G.nombreCompleto()).isEqualTo("Latte Grande");
        assertThat(AGUA.nombreCompleto()).isEqualTo("Agua");
        ProductoPos p = new ProductoPos(1, "Capuccino", "Calientes", List.of(
                new VariantePos(1, "Capuccino", "Mediano", new BigDecimal("8.5")),
                new VariantePos(2, "Capuccino", "Grande", new BigDecimal("10.50"))));
        assertThat(p.textoPrecio()).isEqualTo("S/ 8.50 – 10.50");
        assertThat(new ProductoPos(2, "Agua", null, List.of(AGUA)).textoPrecio()).isEqualTo("S/ 3.00");
    }
}
