package com.domina.erp.inventario.dto;

import com.domina.erp.inventario.entity.TipoMovimiento;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record AjusteInventarioRequest(
        @NotNull(message = "El tipo de ajuste es obligatorio")
        TipoMovimiento tipo,

        @NotNull(message = "La cantidad es obligatoria")
        @Positive(message = "La cantidad debe ser mayor que cero")
        BigDecimal cantidad,

        @NotBlank(message = "El motivo es obligatorio")
        @Size(max = 250, message = "El motivo no debe superar 250 caracteres")
        String motivo) {
}
