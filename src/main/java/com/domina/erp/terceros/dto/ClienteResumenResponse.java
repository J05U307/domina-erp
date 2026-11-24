package com.domina.erp.terceros.dto;

import com.domina.erp.terceros.entity.TipoCliente;
import com.domina.erp.terceros.entity.TipoDocumento;

/** Versión ligera para combos (POS). */
public record ClienteResumenResponse(
        Long id,
        TipoCliente tipoCliente,
        String nombreMostrado,
        TipoDocumento tipoDocumento,
        String numeroDocumento) {
}
