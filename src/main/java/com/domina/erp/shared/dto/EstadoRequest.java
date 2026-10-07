package com.domina.erp.shared.dto;

import com.domina.erp.shared.enums.Estado;
import jakarta.validation.constraints.NotNull;

public record EstadoRequest(
        @NotNull(message = "El estado es obligatorio")
        Estado estado) {
}
