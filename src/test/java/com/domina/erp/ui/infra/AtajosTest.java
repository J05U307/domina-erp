package com.domina.erp.ui.infra;

import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCombination;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class AtajosTest {

    private final List<String> ejecutados = new ArrayList<>();
    private Atajos atajos;
    private boolean overlay;

    @BeforeEach
    void preparar() {
        atajos = new Atajos();
        atajos.setHayOverlay(() -> overlay);
        atajos.registrar(Atajos.ctrl(KeyCode.N), () -> ejecutados.add("nuevo"))
              .registrar(Atajos.tecla(KeyCode.F5), () -> ejecutados.add("refrescar"));
    }

    @Test
    void ejecutaElAtajoQueCoincideYConsume() {
        boolean consumido = atajos.despachar(c -> c.equals(Atajos.tecla(KeyCode.F5)));
        assertThat(consumido).isTrue();
        assertThat(ejecutados).containsExactly("refrescar");
    }

    @Test
    void sinCoincidenciaNoConsume() {
        assertThat(atajos.despachar(c -> false)).isFalse();
        assertThat(ejecutados).isEmpty();
    }

    @Test
    void conOverlayAbiertoNoSeDispara() {
        overlay = true;
        assertThat(atajos.despachar(c -> true)).isFalse();
        assertThat(ejecutados).isEmpty();
    }

    @Test
    void registrarLaMismaCombinacionReemplaza() {
        atajos.registrar(Atajos.ctrl(KeyCode.N), () -> ejecutados.add("otro"));
        assertThat(atajos.cantidadDePagina()).isEqualTo(2);
        atajos.despachar(c -> c.equals(Atajos.ctrl(KeyCode.N)));
        assertThat(ejecutados).containsExactly("otro");
    }

    @Test
    void quitarTodosDePaginaDejaSinAtajos() {
        atajos.quitarTodosDePagina();
        assertThat(atajos.cantidadDePagina()).isZero();
        assertThat(atajos.despachar(c -> true)).isFalse();
    }

    @Test
    void ctrlUsaShortcutParaQueFuncioneEnTodosLosSistemas() {
        assertThat(Atajos.ctrl(KeyCode.F).getShortcut()).isEqualTo(KeyCombination.ModifierValue.DOWN);
        assertThat(Atajos.ctrl(KeyCode.F).getControl()).isEqualTo(KeyCombination.ModifierValue.UP);
        assertThat(Atajos.alt(KeyCode.LEFT).getAlt()).isEqualTo(KeyCombination.ModifierValue.DOWN);
    }

    @Test
    void globalFuncionaSinAtajosDePaginaYSobreviveALaLimpieza() {
        Atajos a = new Atajos();
        a.setHayOverlay(() -> false);
        a.registrarGlobal(Atajos.ctrl(KeyCode.K), () -> ejecutados.add("paleta"));
        a.quitarTodosDePagina();
        assertThat(a.despachar(c -> c.equals(Atajos.ctrl(KeyCode.K)))).isTrue();
        assertThat(ejecutados).containsExactly("paleta");
    }

    @Test
    void bloqueadoSuspendeGlobalesYDePagina() {
        atajos.registrarGlobal(Atajos.ctrl(KeyCode.K), () -> ejecutados.add("paleta"));
        atajos.setBloqueado(true);
        assertThat(atajos.despachar(c -> true)).isFalse();
        assertThat(ejecutados).isEmpty();
    }
}
