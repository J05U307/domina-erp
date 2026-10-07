package com.domina.erp.seguridad.dto;

import com.domina.erp.shared.enums.Estado;

public record UsuarioFiltro(
        String buscar,
        Estado estado) {
}
