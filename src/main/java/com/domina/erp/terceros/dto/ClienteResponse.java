package com.domina.erp.terceros.dto;

import com.domina.erp.shared.enums.Estado;
import com.domina.erp.terceros.entity.TipoCliente;
import com.domina.erp.terceros.entity.TipoDocumento;

public record ClienteResponse(
        Long id,
        TipoCliente tipoCliente,
        TipoDocumento tipoDocumento,
        String numeroDocumento,
        String nombres,
        String apellidos,
        String razonSocial,
        String nombreMostrado,
        String telefono,
        String correo,
        Estado estado) {
}
