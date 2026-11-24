package com.domina.erp.caja.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/**
 * Cerrar la sesión abierta de esta PC. {@code montoContado} = total de efectivo contado (las
 * denominaciones las suma la UI). {@code observacion} obligatoria si la diferencia ≠ 0.
 */
public record CierreCajaRequest(
        @NotNull(message = "El monto contado es obligatorio")
        @DecimalMin(value = "0", message = "El monto contado no puede ser negativo")
        @Digits(integer = 10, fraction = 4, message = "El monto contado no es válido")
        BigDecimal montoContado,

        @Size(max = 500, message = "La observación no debe superar 500 caracteres")
        String observacion) {
}
