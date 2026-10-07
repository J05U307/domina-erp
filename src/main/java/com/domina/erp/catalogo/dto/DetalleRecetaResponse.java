package com.domina.erp.catalogo.dto;

import java.math.BigDecimal;

public record DetalleRecetaResponse(
        Long idInsumo,
        String nombre,
        BigDecimal cantidad,
        String unidad) {
}
