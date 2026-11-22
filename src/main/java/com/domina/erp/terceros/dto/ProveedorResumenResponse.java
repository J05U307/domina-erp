package com.domina.erp.terceros.dto;

import com.domina.erp.terceros.entity.TipoDocumento;

/** Versión ligera para combos (Compras). */
public record ProveedorResumenResponse(
        Long id,
        String nombreRazonSocial,
        TipoDocumento tipoDocumento,
        String numeroDocumento) {
}
