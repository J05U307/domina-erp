package com.domina.erp.ui.shell;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PantallaConfiguracionInicialTest {

    @Test
    void contrasenasCoincidenSoloSiSonIguales() {
        assertTrue(PantallaConfiguracionInicial.contrasenasCoinciden("secreta1", "secreta1"));
        assertFalse(PantallaConfiguracionInicial.contrasenasCoinciden("secreta1", "secreta1 "));
        assertFalse(PantallaConfiguracionInicial.contrasenasCoinciden("secreta1", "otra"));
        assertFalse(PantallaConfiguracionInicial.contrasenasCoinciden(null, null));
    }
}
