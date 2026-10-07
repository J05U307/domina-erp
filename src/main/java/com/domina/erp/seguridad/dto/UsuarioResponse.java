package com.domina.erp.seguridad.dto;

import com.domina.erp.shared.enums.Estado;

public record UsuarioResponse(
        Long id,
        RolResumenResponse rol,
        String nombres,
        String apellidos,
        String username,
        Estado estado) {
}
