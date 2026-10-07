package com.domina.erp.seguridad.dto;

import com.domina.erp.shared.enums.Estado;

public record RolResponse(
        Long id,
        String nombre,
        String descripcion,
        Estado estado) {
}
