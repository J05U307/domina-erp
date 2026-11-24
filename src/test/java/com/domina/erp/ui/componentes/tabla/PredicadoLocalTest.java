package com.domina.erp.ui.componentes.tabla;

import com.domina.erp.shared.enums.Estado;
import com.domina.erp.ui.componentes.bloques.Filtros;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiPredicate;
import java.util.function.Function;
import java.util.function.Predicate;

import static org.assertj.core.api.Assertions.assertThat;

class PredicadoLocalTest {

    private record Cat(String nombre, String descripcion, Estado estado, boolean bajo) {
    }

    private static final Cat CAFE = new Cat("Café", "Bebidas calientes", Estado.ACTIVO, false);
    private static final Cat POSTRES = new Cat("Postres", "Dulces", Estado.INACTIVO, true);

    private static final List<Function<Cat, String>> CAMPOS = List.of(Cat::nombre, Cat::descripcion);
    private static final Map<String, BiPredicate<Cat, Object>> FILTROS = Map.of(
            "estado", (c, v) -> c.estado() == v,
            "bajo", (c, v) -> c.bajo());

    private static Filtros filtros(Object... pares) {
        Map<String, Object> m = new HashMap<>();
        for (int i = 0; i < pares.length; i += 2) {
            m.put((String) pares[i], pares[i + 1]);
        }
        return new Filtros(m);
    }

    @Test
    void busquedaSinTildesEnVariosCampos() {
        Predicate<Cat> p = PredicadoLocal.de(filtros(Filtros.BUSQUEDA, "cafe beb"), CAMPOS, FILTROS);
        assertThat(p.test(CAFE)).isTrue();
        assertThat(p.test(POSTRES)).isFalse();
    }

    @Test
    void filtroConValorNuloOFalsoSeIgnora() {
        Predicate<Cat> p = PredicadoLocal.de(filtros("estado", null, "bajo", false), CAMPOS, FILTROS);
        assertThat(p.test(CAFE)).isTrue();
        assertThat(p.test(POSTRES)).isTrue();
    }

    @Test
    void filtrosActivosSeCombinan() {
        assertThat(PredicadoLocal.de(filtros("estado", Estado.ACTIVO), CAMPOS, FILTROS).test(POSTRES)).isFalse();
        assertThat(PredicadoLocal.de(filtros("bajo", true), CAMPOS, FILTROS).test(CAFE)).isFalse();
        assertThat(PredicadoLocal.de(filtros("bajo", true, "estado", Estado.INACTIVO), CAMPOS, FILTROS)
                .test(POSTRES)).isTrue();
    }

    @Test
    void sinFiltrosPasaTodo() {
        assertThat(PredicadoLocal.de(Filtros.VACIO, CAMPOS, FILTROS).test(CAFE)).isTrue();
        assertThat(PredicadoLocal.de(null, List.<Function<Cat, String>>of(), Map.of()).test(POSTRES)).isTrue();
    }
}
