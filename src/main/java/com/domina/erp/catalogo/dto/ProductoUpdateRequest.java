package com.domina.erp.catalogo.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ProductoUpdateRequest(
        @NotNull(message = "La categoría es obligatoria")
        Long idCategoria,

        @NotBlank(message = "El nombre del producto es obligatorio")
        @Size(max = 120, message = "El nombre no debe superar 120 caracteres")
        String nombre,

        @Size(max = 250, message = "La descripción no debe superar 250 caracteres")
        String descripcion) {
}
