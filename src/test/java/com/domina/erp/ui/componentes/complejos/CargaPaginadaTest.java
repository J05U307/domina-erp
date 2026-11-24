package com.domina.erp.ui.componentes.complejos;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class CargaPaginadaTest {

    @Test
    void acumulaPaginasYCalculaLaSiguiente() {
        CargaPaginada<String> c = new CargaPaginada<>(2);
        assertEquals(0, c.paginaAPedir());
        assertTrue(c.aplicar(0, List.of("a", "b"), true));
        assertTrue(c.hayMas());
        assertEquals(1, c.paginaAPedir());
        assertTrue(c.aplicar(1, List.of("c"), false));
        assertFalse(c.hayMas());
        assertEquals(List.of("a", "b", "c"), c.elementos());
    }

    @Test
    void ignoraRespuestasAtrasadas() {
        CargaPaginada<String> c = new CargaPaginada<>(2);
        c.aplicar(0, List.of("a"), true);
        assertFalse(c.aplicar(0, List.of("x"), true));
        assertFalse(c.aplicar(5, List.of("y"), true));
        assertEquals(List.of("a"), c.elementos());
    }

    @Test
    void reiniciarVuelveALaPrimeraPagina() {
        CargaPaginada<String> c = new CargaPaginada<>(2);
        c.aplicar(0, List.of("a"), true);
        c.reiniciar();
        assertEquals(0, c.paginaAPedir());
        assertFalse(c.hayMas());
        assertTrue(c.elementos().isEmpty());
    }
}
