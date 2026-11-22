package com.domina.erp.ui.shell;

import com.domina.erp.seguridad.Roles;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ModalCambiarPasswordTest {

    @Test
    void confirmacionDebeCoincidir() {
        assertNull(ModalCambiarPassword.validarConfirmacion("secreto1", "secreto1"));
        assertEquals(ModalCambiarPassword.NO_COINCIDEN, ModalCambiarPassword.validarConfirmacion("secreto1", "secreto2"));
        assertNull(ModalCambiarPassword.validarConfirmacion("secreto1", ""), "vacío lo cubre obligatorio");
    }

    @Test
    void soloAdministradorMientrasElBackendLoExija() {
        assertTrue(ModalCambiarPassword.disponiblePara(Roles.ADMINISTRADOR));
        assertFalse(ModalCambiarPassword.disponiblePara(Roles.CAJERO));
        assertFalse(ModalCambiarPassword.disponiblePara(Roles.ALMACEN));
    }
}
