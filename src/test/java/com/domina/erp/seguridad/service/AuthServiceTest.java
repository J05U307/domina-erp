package com.domina.erp.seguridad.service;

import com.domina.erp.seguridad.dto.LoginRequest;
import com.domina.erp.seguridad.dto.UsuarioSesionResponse;
import com.domina.erp.shared.exception.NoAutorizadoException;
import com.domina.erp.shared.exception.ReglaNegocioException;
import com.domina.erp.shared.session.SesionUsuario;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@Transactional
class AuthServiceTest {

    @Autowired
    private AuthService authService;

    @Autowired
    private SesionUsuario sesionUsuario;

    @BeforeEach
    void limpiarSesion() {
        sesionUsuario.cerrar();
    }

    @Test
    void iniciaSesionConAdministradorInicial() {
        UsuarioSesionResponse sesion = authService.iniciarSesion(new LoginRequest("admin", "admin123"));

        assertEquals("admin", sesion.username());
        assertEquals("ADMINISTRADOR", sesion.rol());
        assertTrue(sesionUsuario.haySesion());
    }

    @Test
    void rechazaCredencialesInvalidas() {
        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class,
                () -> authService.iniciarSesion(new LoginRequest("admin", "incorrecta")));

        assertEquals("CREDENCIALES_INVALIDAS", ex.getCodigo());
    }

    @Test
    void rechazaUsuarioInexistente() {
        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class,
                () -> authService.iniciarSesion(new LoginRequest("nadie", "clave123")));

        assertEquals("CREDENCIALES_INVALIDAS", ex.getCodigo());
    }

    @Test
    void usuarioActualRequiereSesion() {
        assertThrows(NoAutorizadoException.class, () -> authService.usuarioActual());
    }
}
