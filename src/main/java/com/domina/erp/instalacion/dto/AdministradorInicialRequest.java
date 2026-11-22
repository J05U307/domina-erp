package com.domina.erp.instalacion.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Datos del primer administrador, capturados en la pantalla "Configuración inicial".
 * Las longitudes coinciden con {@code UsuarioCreateRequest}; la igualdad entre
 * {@code password} y {@code confirmacion} la valida el Service.
 */
public record AdministradorInicialRequest(
        @NotBlank(message = "Los nombres son obligatorios")
        @Size(max = 100, message = "Los nombres no deben superar 100 caracteres")
        String nombres,

        @NotBlank(message = "Los apellidos son obligatorios")
        @Size(max = 100, message = "Los apellidos no deben superar 100 caracteres")
        String apellidos,

        @NotBlank(message = "El usuario es obligatorio")
        @Size(max = 60, message = "El usuario no debe superar 60 caracteres")
        String username,

        @NotBlank(message = "La contraseña es obligatoria")
        @Size(min = 6, max = 100, message = "La contraseña debe tener entre 6 y 100 caracteres")
        String password,

        @NotBlank(message = "Confirma la contraseña")
        String confirmacion) {
}
