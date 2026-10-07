package com.domina.erp.catalogo.dto;

import com.domina.erp.shared.enums.Estado;

import java.util.List;

public record RecetaResponse(
        Long id,
        Long idVariante,
        Estado estado,
        List<DetalleRecetaResponse> insumos) {
}
