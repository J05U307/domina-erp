package com.domina.erp.caja.dto;

import com.domina.erp.configuracion.entity.TipoMedioPago;

import java.math.BigDecimal;

/** Total cobrado con un medio de pago en la sesión ({@code cantidad} = número de pagos). */
public record TotalMedioPago(
        String medio,
        TipoMedioPago tipo,
        BigDecimal total,
        long cantidad) {
}
