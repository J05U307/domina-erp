package com.domina.erp.inventario.dto;

import com.domina.erp.shared.enums.Estado;

import java.math.BigDecimal;

public record InsumoResponse(
        Long id,
        UnidadMedidaResumenResponse unidadBase,
        String nombre,
        String descripcion,
        BigDecimal stockActual,
        BigDecimal stockMinimo,
        Estado estado) {
}
