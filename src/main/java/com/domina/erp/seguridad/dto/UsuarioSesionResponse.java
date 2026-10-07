package com.domina.erp.seguridad.dto;

public record UsuarioSesionResponse(
        Long id,
        String username,
        String nombres,
        String apellidos,
        String rol) {
}
