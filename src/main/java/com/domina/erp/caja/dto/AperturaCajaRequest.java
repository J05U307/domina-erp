package com.domina.erp.caja.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

/** Abrir la caja de esta PC. Monto inicial ≥ 0 (se redondea a 2 decimales HALF_UP). */
public record AperturaCajaRequest(
        @NotNull(message = "El monto inicial es obligatorio")
        @DecimalMin(value = "0", message = "El monto inicial no puede ser negativo")
        @Digits(integer = 10, fraction = 4, message = "El monto inicial no es válido")
        BigDecimal montoInicial) {
}
