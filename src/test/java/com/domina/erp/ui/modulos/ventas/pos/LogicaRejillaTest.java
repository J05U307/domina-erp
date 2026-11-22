package com.domina.erp.ui.modulos.ventas.pos;

import com.domina.erp.ui.tema.Iconos;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class LogicaRejillaTest {

    private static ProductoPos p(long id, String nombre, String cat, String... variantes) {
        List<VariantePos> vs = new java.util.ArrayList<>();
        for (String v : variantes) {
            vs.add(new VariantePos(id * 10 + vs.size(), nombre, v, BigDecimal.ONE));
        }
        return new ProductoPos(id, nombre, cat, vs);
    }

    private final List<ProductoPos> productos = List.of(
            p(1, "Capuccino", "Calientes", "Mediano", "Grande"),
            p(2, "Café frío", "Fríos", ""),
            p(3, "Brownie", "Postres", ""));

    @Test
    void buscaSinTildesPorProductoVarianteYCategoria() {
        assertThat(LogicaRejilla.filtrar(productos, LogicaRejilla.TODAS, "CAFE")).extracting(ProductoPos::nombre)
                .containsExactly("Café frío");
        assertThat(LogicaRejilla.filtrar(productos, LogicaRejilla.TODAS, "grande")).hasSize(1);
        assertThat(LogicaRejilla.filtrar(productos, LogicaRejilla.TODAS, "postres")).hasSize(1);
        assertThat(LogicaRejilla.filtrar(productos, LogicaRejilla.TODAS, "capu grande")).hasSize(1);
        assertThat(LogicaRejilla.filtrar(productos, LogicaRejilla.TODAS, "capu frio")).isEmpty();
        assertThat(LogicaRejilla.filtrar(productos, LogicaRejilla.TODAS, "  ")).hasSize(3);
    }

    @Test
    void filtraPorCategoria() {
        assertThat(LogicaRejilla.categorias(productos)).containsExactly("Calientes", "Fríos", "Postres");
        assertThat(LogicaRejilla.filtrar(productos, "Fríos", "")).extracting(ProductoPos::id).containsExactly(2L);
        assertThat(LogicaRejilla.filtrar(productos, "Fríos", "brownie")).isEmpty();
    }

    @Test
    void iconoPorCategoria() {
        assertThat(LogicaRejilla.iconoCategoria("Bebidas calientes")).isEqualTo(Iconos.CATEGORIA_CALIENTE);
        assertThat(LogicaRejilla.iconoCategoria("Café frío")).isEqualTo(Iconos.CATEGORIA_FRIA);
        assertThat(LogicaRejilla.iconoCategoria("Postres")).isEqualTo(Iconos.CATEGORIA_DULCE);
        assertThat(LogicaRejilla.iconoCategoria("Sándwiches")).isEqualTo(Iconos.CATEGORIA_COMIDA);
        assertThat(LogicaRejilla.iconoCategoria("Varios")).isEqualTo(Iconos.CATEGORIA);
    }
}
