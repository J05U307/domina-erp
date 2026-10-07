package com.domina.erp.shared.exception;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NegocioExceptionTest {

    @Test
    void guardaCodigoMensajeYDetalles() {
        NegocioException ex = new NegocioException(
                "STOCK_INSUFICIENTE",
                "No hay stock suficiente",
                List.of(new DetalleError("cafe", "disponible 5, requerido 10")));

        assertEquals("STOCK_INSUFICIENTE", ex.getCodigo());
        assertEquals("No hay stock suficiente", ex.getMessage());
        assertEquals(1, ex.getDetalles().size());
        assertEquals("cafe", ex.getDetalles().get(0).campo());
    }

    @Test
    void seLanzaYCapturaComoNegocioException() {
        NegocioException ex = assertThrows(NegocioException.class, () -> {
            throw NoAutorizadoException.sinSesion();
        });
        assertEquals("SIN_SESION", ex.getCodigo());
    }

    @Test
    void derivadasUsanSusCodigos() {
        assertEquals("VALIDACION", new ValidacionException("x").getCodigo());
        assertEquals("NO_ENCONTRADO", new NoEncontradoException("x").getCodigo());
        assertEquals("REGLA_NEGOCIO", new ReglaNegocioException("x").getCodigo());
        assertEquals("CONFLICTO", new ConflictoException("x").getCodigo());
        assertEquals("SIN_SESION", NoAutorizadoException.sinSesion().getCodigo());
        assertEquals("SIN_PERMISO", NoAutorizadoException.sinPermiso("ADMINISTRADOR").getCodigo());
    }

    @Test
    void reglaYConflictoAceptanCodigoPropio() {
        assertTrue(new ReglaNegocioException("CAJA_CERRADA", "No hay caja abierta")
                .getCodigo().equals("CAJA_CERRADA"));
        assertTrue(new ConflictoException("CAJA_YA_ABIERTA", "Ya existe una sesión abierta")
                .getCodigo().equals("CAJA_YA_ABIERTA"));
    }
}
