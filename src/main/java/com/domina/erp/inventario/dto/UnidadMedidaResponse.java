package com.domina.erp.inventario.dto;

import com.domina.erp.inventario.entity.Magnitud;
import com.domina.erp.shared.enums.Estado;

import java.math.BigDecimal;

public record UnidadMedidaResponse(
        Long id,
        String nombre,
        String simbolo,
        Magnitud magnitud,
        BigDecimal factorBase,
        Estado estado) {
}
