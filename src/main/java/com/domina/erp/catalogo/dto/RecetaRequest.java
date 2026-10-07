package com.domina.erp.catalogo.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public record RecetaRequest(
        @NotEmpty(message = "La receta debe tener al menos un insumo")
        List<@Valid DetalleRecetaRequest> insumos) {
}
