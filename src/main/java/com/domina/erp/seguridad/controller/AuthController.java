package com.domina.erp.seguridad.controller;

import com.domina.erp.seguridad.dto.LoginRequest;
import com.domina.erp.seguridad.dto.UsuarioSesionResponse;
import com.domina.erp.seguridad.service.AuthService;
import org.springframework.stereotype.Component;

@Component
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    public UsuarioSesionResponse iniciarSesion(LoginRequest request) {
        return authService.iniciarSesion(request);
    }

    public void cerrarSesion() {
        authService.cerrarSesion();
    }

    public UsuarioSesionResponse usuarioActual() {
        return authService.usuarioActual();
    }
}
