package com.domina.erp.terceros.dto;

import com.domina.erp.shared.enums.Estado;

/** {@code buscar}: nombre o razón social, o número de documento. */
public record ProveedorFiltro(
        String buscar,
        Estado estado) {
}
