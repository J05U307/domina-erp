package com.domina.erp.ui.infra;

import org.junit.jupiter.api.Test;

import java.util.Optional;

import static com.domina.erp.ui.shell.PaginaMenu.*;
import static org.junit.jupiter.api.Assertions.*;

class HistorialNavegacionTest {

    @Test
    void vuelveEnOrdenInverso() {
        HistorialNavegacion h = new HistorialNavegacion();
        h.registrar(INICIO);
        h.registrar(INSUMOS);
        assertEquals(Optional.of(INSUMOS), h.anterior(MOVIMIENTOS, p -> true));
        assertEquals(Optional.of(INICIO), h.anterior(INSUMOS, p -> true));
        assertEquals(Optional.empty(), h.anterior(INICIO, p -> true));
    }

    @Test
    void noRepiteNiGuardaNulos() {
        HistorialNavegacion h = new HistorialNavegacion();
        h.registrar(null);
        h.registrar(INICIO);
        h.registrar(INICIO);
        assertEquals(1, h.tamano());
    }

    @Test
    void saltaPaginasNoPermitidasOIgualesALaActual() {
        HistorialNavegacion h = new HistorialNavegacion();
        h.registrar(INICIO);
        h.registrar(USUARIOS);
        h.registrar(INSUMOS);
        assertEquals(Optional.of(INICIO), h.anterior(INSUMOS, p -> p != USUARIOS));
        assertEquals(0, h.tamano());
    }

    @Test
    void limitaElTamano() {
        HistorialNavegacion h = new HistorialNavegacion();
        for (int i = 0; i < HistorialNavegacion.MAXIMO + 10; i++) {
            h.registrar(i % 2 == 0 ? INICIO : INSUMOS);
        }
        assertEquals(HistorialNavegacion.MAXIMO, h.tamano());
        h.limpiar();
        assertEquals(0, h.tamano());
    }
}
