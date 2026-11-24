package com.domina.erp.ui.componentes.complejos;

import com.domina.erp.ui.infra.Comando;
import com.domina.erp.ui.shell.PaginaMenu;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class LogicaPaletaTest {

    private static List<Comando> paginas() {
        List<Comando> l = new ArrayList<>();
        for (PaginaMenu p : PaginaMenu.values()) {
            l.add(new Comando("Ir a " + p.titulo(), p.modulo(), p.icono(), p.palabrasClave(), () -> { }));
        }
        return l;
    }

    @Test
    void busquedaVaciaDevuelveTodoEnOrden() {
        List<Comando> todos = paginas();
        assertThat(LogicaPaleta.filtrar(todos, "  ")).isEqualTo(todos);
    }

    @Test
    void insuPonePrimeroIrAInsumos() {
        List<Comando> r = LogicaPaleta.filtrar(paginas(), "insu");
        assertThat(r.get(0).titulo()).isEqualTo("Ir a Insumos");
    }

    @Test
    void stockEncuentraInsumosPorPalabraClave() {
        List<String> titulos = LogicaPaleta.filtrar(paginas(), "stock").stream().map(Comando::titulo).toList();
        assertThat(titulos).contains("Ir a Insumos", "Ir a Reporte de Inventario");
    }

    @Test
    void tituloVaAntesQuePalabraClave() {
        List<Comando> l = List.of(
                new Comando("Nuevo insumo", null, null, List.of("agregar"), () -> { }),
                new Comando("Ir a Movimientos", null, null, List.of("insumos"), () -> { }));
        assertThat(LogicaPaleta.filtrar(l, "insumo").get(0).titulo()).isEqualTo("Nuevo insumo");
    }

    @Test
    void ignoraTildesYMayusculasYExigeTodasLasPalabras() {
        List<Comando> r = LogicaPaleta.filtrar(paginas(), "CATEGORIAS");
        assertThat(r).extracting(Comando::titulo).containsExactly("Ir a Categorías");
        assertThat(LogicaPaleta.filtrar(paginas(), "ir insumos zzz")).isEmpty();
    }

    @Test
    void moverEsCiclico() {
        assertThat(LogicaPaleta.mover(0, -1, 5)).isEqualTo(4);
        assertThat(LogicaPaleta.mover(4, 1, 5)).isZero();
        assertThat(LogicaPaleta.mover(0, 1, 0)).isEqualTo(-1);
    }
}
