package com.domina.erp.configuracion.dto;

import com.domina.erp.configuracion.entity.TipoMedioPago;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record MedioPagoRequest(
        @NotBlank(message = "El nombre del medio de pago es obligatorio")
        @Size(max = 50, message = "El nombre no debe superar 50 caracteres")
        String nombre,

        @NotNull(message = "El tipo de medio de pago es obligatorio")
        TipoMedioPago tipo) {
}
