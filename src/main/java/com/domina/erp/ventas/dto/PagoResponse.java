package com.domina.erp.ventas.dto;

import com.domina.erp.configuracion.entity.TipoMedioPago;

import java.math.BigDecimal;

/** {@code montoRecibido} y {@code vuelto}: solo en EFECTIVO (null en los demás). */
public record PagoResponse(
        Long id,
        Long idMedioPago,
        String medio,
        TipoMedioPago tipo,
        BigDecimal monto,
        BigDecimal montoRecibido,
        BigDecimal vuelto,
        String referencia) {
}
