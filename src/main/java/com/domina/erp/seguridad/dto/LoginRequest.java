package com.domina.erp.seguridad.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LoginRequest(
        @NotBlank(message = "El usuario es obligatorio")
        @Size(max = 60, message = "El usuario no debe superar 60 caracteres")
        String username,

        @NotBlank(message = "La contraseña es obligatoria")
        String password) {
}
