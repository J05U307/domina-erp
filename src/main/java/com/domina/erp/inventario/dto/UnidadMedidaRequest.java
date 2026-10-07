package com.domina.erp.inventario.dto;

import com.domina.erp.inventario.entity.Magnitud;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record UnidadMedidaRequest(
        @NotBlank(message = "El nombre de la unidad es obligatorio")
        @Size(max = 50, message = "El nombre no debe superar 50 caracteres")
        String nombre,

        @NotBlank(message = "El símbolo es obligatorio")
        @Size(max = 15, message = "El símbolo no debe superar 15 caracteres")
        String simbolo,

        @NotNull(message = "La magnitud es obligatoria")
        Magnitud magnitud,

        @NotNull(message = "El factor base es obligatorio")
        @Positive(message = "El factor base debe ser mayor que cero")
        BigDecimal factorBase) {
}
