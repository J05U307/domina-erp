package com.domina.erp.ui.componentes.complejos;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class LogicaEditorTest {

    @Test
    void parseaIndiceYPropiedad() {
        LogicaEditor.RefLinea r = LogicaEditor.parsearCampo("detalles[2].cantidad");
        assertEquals(2, r.indice());
        assertEquals("cantidad", r.propiedad());
    }

    @Test
    void parseaIndiceSinPropiedad() {
        LogicaEditor.RefLinea r = LogicaEditor.parsearCampo("detalles[10]");
        assertEquals(10, r.indice());
        assertNull(r.propiedad());
    }

    @Test
    void camposSinIndiceDevuelvenNulo() {
        assertNull(LogicaEditor.parsearCampo("nombre"));
        assertNull(LogicaEditor.parsearCampo(null));
        assertNull(LogicaEditor.parsearCampo("detalles[x].cantidad"));
        assertNull(LogicaEditor.parsearCampo("detalles[99999999999999999999].a"));
    }

    @Test
    void buscaLineaPorClave() {
        List<String> l = List.of("a-1", "b-2", "c-3");
        assertEquals(1, LogicaEditor.buscarPorClave(l, s -> s.substring(2), "2"));
        assertEquals(-1, LogicaEditor.buscarPorClave(l, s -> s.substring(2), "9"));
    }

    @Test
    void siguienteCeldaEditable() {
        boolean[] ed = {false, true, false, true, false};
        assertArrayEquals(new int[]{0, 3}, LogicaEditor.siguiente(0, 1, ed, 3, true));
        assertArrayEquals(new int[]{1, 1}, LogicaEditor.siguiente(0, 3, ed, 3, true));
        assertNull(LogicaEditor.siguiente(2, 3, ed, 3, true));
        assertArrayEquals(new int[]{0, 3}, LogicaEditor.siguiente(1, 1, ed, 3, false));
        assertNull(LogicaEditor.siguiente(0, 1, ed, 3, false));
        assertNull(LogicaEditor.siguiente(0, 0, new boolean[]{false, false}, 3, true));
    }

    @Test
    void primeraEditable() {
        assertEquals(2, LogicaEditor.primeraEditable(new boolean[]{false, false, true}));
        assertEquals(-1, LogicaEditor.primeraEditable(new boolean[]{false}));
    }
}
