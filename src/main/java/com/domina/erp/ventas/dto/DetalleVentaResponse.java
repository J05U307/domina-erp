package com.domina.erp.ventas.dto;

import java.math.BigDecimal;

public record DetalleVentaResponse(
        Long id,
        Long idVariante,
        String producto,
        String variante,
        int cantidad,
        BigDecimal precioUnitario,
        BigDecimal subtotal) {
}
