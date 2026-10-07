package com.domina.erp.inventario.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record InsumoCreateRequest(
        @NotNull(message = "La unidad base es obligatoria")
        Long idUnidadBase,

        @NotBlank(message = "El nombre del insumo es obligatorio")
        @Size(max = 120, message = "El nombre no debe superar 120 caracteres")
        String nombre,

        @Size(max = 250, message = "La descripción no debe superar 250 caracteres")
        String descripcion,

        @NotNull(message = "El stock mínimo es obligatorio")
        @PositiveOrZero(message = "El stock mínimo no puede ser negativo")
        BigDecimal stockMinimo) {
}
