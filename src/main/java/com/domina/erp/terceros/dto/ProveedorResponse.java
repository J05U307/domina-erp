package com.domina.erp.terceros.dto;

import com.domina.erp.shared.enums.Estado;
import com.domina.erp.terceros.entity.TipoDocumento;

public record ProveedorResponse(
        Long id,
        TipoDocumento tipoDocumento,
        String numeroDocumento,
        String nombreRazonSocial,
        String telefono,
        String correo,
        Estado estado) {
}
