package com.domina.erp.caja.dto;

import com.domina.erp.caja.entity.TipoMovimientoCaja;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/** Ingreso/egreso manual en la sesión abierta de esta PC. Monto &gt; 0; motivo obligatorio. */
public record MovimientoCajaRequest(
        @NotNull(message = "El tipo de movimiento es obligatorio")
        TipoMovimientoCaja tipo,

        @NotNull(message = "El monto es obligatorio")
        @DecimalMin(value = "0", inclusive = false, message = "El monto debe ser mayor que cero")
        @Digits(integer = 10, fraction = 4, message = "El monto no es válido")
        BigDecimal monto,

        @NotBlank(message = "El motivo es obligatorio")
        @Size(max = 250, message = "El motivo no debe superar 250 caracteres")
        String motivo) {
}
