package com.domina.erp.inventario.dto;

import com.domina.erp.inventario.entity.TipoMovimiento;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record MovimientoInventarioResponse(
        Long id,
        Long idInsumo,
        String insumo,
        String unidad,
        TipoMovimiento tipo,
        BigDecimal cantidad,
        LocalDateTime fecha,
        String motivo,
        String usuario) {
}
