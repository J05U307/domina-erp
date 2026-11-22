package com.domina.erp.ui.componentes.entradas;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CampoArchivoCompactoTest {

    @Test
    void compactoSoloPorDebajoDelUmbral() {
        assertTrue(CampoArchivo.esCompacto(268));
        assertFalse(CampoArchivo.esCompacto(CampoArchivo.ANCHO_COMPACTO));
        assertFalse(CampoArchivo.esCompacto(600));
        assertFalse(CampoArchivo.esCompacto(0));   // aún sin medir
    }
}
