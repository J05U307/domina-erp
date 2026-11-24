package com.domina.erp.terceros.dto;

import com.domina.erp.shared.enums.Estado;
import com.domina.erp.terceros.entity.TipoCliente;

/** {@code buscar}: nombres, apellidos, nombre completo, razón social o número de documento. */
public record ClienteFiltro(
        String buscar,
        Estado estado,
        TipoCliente tipo) {
}
