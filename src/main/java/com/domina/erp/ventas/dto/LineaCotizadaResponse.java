package com.domina.erp.ventas.dto;

import java.math.BigDecimal;

/** Línea cotizada con el precio vigente. */
public record LineaCotizadaResponse(
        Long idVariante,
        String producto,
        String variante,
        int cantidad,
        BigDecimal precioUnitario,
        BigDecimal subtotal) {
}
