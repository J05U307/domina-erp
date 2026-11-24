package com.domina.erp.ui.componentes.complejos;

import org.junit.jupiter.api.Test;

import static com.domina.erp.ui.componentes.complejos.NavegacionPasos.Estado.*;
import static org.junit.jupiter.api.Assertions.*;

class NavegacionPasosTest {

    @Test
    void avanzaYRetrocedeSinPasarseDeLosLimites() {
        NavegacionPasos n = new NavegacionPasos(3);
        assertFalse(n.puedeRetroceder());
        assertTrue(n.avanzar());
        assertTrue(n.avanzar());
        assertTrue(n.esUltimo());
        assertFalse(n.avanzar());
        assertTrue(n.retroceder());
        assertEquals(1, n.actual());
    }

    @Test
    void estadosDelIndicador() {
        NavegacionPasos n = new NavegacionPasos(3);
        n.avanzar();
        assertEquals(COMPLETADO, n.estado(0));
        assertEquals(ACTUAL, n.estado(1));
        assertEquals(PENDIENTE, n.estado(2));
    }

    @Test
    void noSePuedeSaltarHaciaAdelante() {
        NavegacionPasos n = new NavegacionPasos(4);
        n.avanzar();
        assertFalse(n.irA(3));
        assertTrue(n.irA(0));
        assertEquals(0, n.actual());
    }

    @Test
    void exigeAlMenosUnPaso() {
        assertThrows(IllegalArgumentException.class, () -> new NavegacionPasos(0));
    }
}
