package com.domina.erp.shared.session;

import com.domina.erp.seguridad.dto.UsuarioSesionResponse;
import com.domina.erp.shared.exception.NoAutorizadoException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SesionUsuarioTest {

    private final SesionUsuario sesion = new SesionUsuario();

    @Test
    void requerirSesionSinSesionLanza() {
        assertFalse(sesion.haySesion());
        NoAutorizadoException ex = assertThrows(NoAutorizadoException.class, sesion::requerirSesion);
        assertTrue(ex.getCodigo().equals("SIN_SESION"));
    }

    @Test
    void administradorTieneAccesoATodosLosRoles() {
        sesion.iniciar(new UsuarioSesionResponse(
                1L, "admin", "Administrador", "Sistema", "ADMINISTRADOR"));

        assertTrue(sesion.haySesion());
        assertDoesNotThrow(() -> sesion.requerirRol("ADMINISTRADOR"));
        assertDoesNotThrow(() -> sesion.requerirRol("CAJERO"));
        assertDoesNotThrow(() -> sesion.requerirRol("ALMACEN"));
        assertTrue(sesion.tieneRol("CAJERO", "ALMACEN"));
    }

    @Test
    void rolSinPermisoLanzaNoAutorizado() {
        sesion.iniciar(new UsuarioSesionResponse(
                2L, "cajero", "Juan", "Pérez", "CAJERO"));

        assertDoesNotThrow(() -> sesion.requerirRol("CAJERO"));
        NoAutorizadoException ex = assertThrows(NoAutorizadoException.class,
                () -> sesion.requerirRol("ALMACEN"));
        assertTrue(ex.getCodigo().equals("SIN_PERMISO"));
        assertFalse(sesion.tieneRol("ALMACEN"));
    }

    @Test
    void cerrarEliminaLaSesion() {
        sesion.iniciar(new UsuarioSesionResponse(
                2L, "cajero", "Juan", "Pérez", "CAJERO"));
        sesion.cerrar();
        assertFalse(sesion.haySesion());
    }
}
