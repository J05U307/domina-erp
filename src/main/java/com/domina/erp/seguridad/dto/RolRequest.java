package com.domina.erp.seguridad.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RolRequest(
        @NotBlank(message = "El nombre del rol es obligatorio")
        @Size(max = 50, message = "El nombre no debe superar 50 caracteres")
        String nombre,

        @Size(max = 200, message = "La descripción no debe superar 200 caracteres")
        String descripcion) {
}
