package com.domina.erp.ventas.dto;

import java.math.BigDecimal;

/** {@code categoria}: nombre de la categoría del producto (detalle de venta). */
public record DetalleVentaResponse(
        Long id,
        Long idVariante,
        String producto,
        String variante,
        int cantidad,
        BigDecimal precioUnitario,
        BigDecimal subtotal,
        String categoria) {
}
