package com.domina.erp.ui.shell;

import org.junit.jupiter.api.Test;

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
}
