package com.domina.erp.configuracion.dto;

import com.domina.erp.configuracion.entity.TipoMedioPago;
import com.domina.erp.shared.enums.Estado;

public record MedioPagoResponse(
        Long id,
        String nombre,
        TipoMedioPago tipo,
        Estado estado) {
}
