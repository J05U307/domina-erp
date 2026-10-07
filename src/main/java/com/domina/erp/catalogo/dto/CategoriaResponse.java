package com.domina.erp.catalogo.dto;

import com.domina.erp.shared.enums.Estado;

public record CategoriaResponse(
        Long id,
        String nombre,
        String descripcion,
        Estado estado) {
}
