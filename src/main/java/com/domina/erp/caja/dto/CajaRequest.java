package com.domina.erp.caja.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Crear o renombrar una caja (solo ADMINISTRADOR). El nombre es único. */
public record CajaRequest(
        @NotBlank(message = "El nombre de la caja es obligatorio")
        @Size(max = 80, message = "El nombre de la caja no debe superar 80 caracteres")
        String nombre) {
}
