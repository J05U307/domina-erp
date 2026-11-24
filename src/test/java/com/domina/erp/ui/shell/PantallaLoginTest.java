package com.domina.erp.ui.shell;

import org.junit.jupiter.api.Test;

import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.*;

class PantallaLoginTest {

    @Test
    void validacionLocalExigeAmbosCampos() {
        assertTrue(PantallaLogin.datosCompletos("admin", "x"));
        assertFalse(PantallaLogin.datosCompletos(" ", "x"));
        assertFalse(PantallaLogin.datosCompletos("admin", ""));
        assertFalse(PantallaLogin.datosCompletos(null, null));
    }

    @Test
    void errorGenericoSiNoEsDeNegocio() {
        assertEquals(PantallaLogin.MENSAJE_GENERICO, PantallaLogin.mensajeError(new RuntimeException("x")));
    }

    @Test
    void saludoSegunLaHora() {
        assertEquals("Buenos días", PantallaLogin.saludo(LocalTime.of(8, 0)));
        assertEquals("Buenas tardes", PantallaLogin.saludo(LocalTime.of(15, 30)));
        assertEquals("Buenas noches", PantallaLogin.saludo(LocalTime.of(22, 0)));
        assertEquals("Buenas noches", PantallaLogin.saludo(LocalTime.of(3, 0)));
    }
}
