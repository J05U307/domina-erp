package com.domina.erp.inventario.dto;

import com.domina.erp.inventario.entity.TipoMovimiento;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** {@code costoUnitario}: por unidad base al registrar el movimiento (null si es anterior a V4). */
public record MovimientoInventarioResponse(
        Long id,
        Long idInsumo,
        String insumo,
        String unidad,
        TipoMovimiento tipo,
        BigDecimal cantidad,
        LocalDateTime fecha,
        String motivo,
        String usuario,
        BigDecimal costoUnitario) {

    /** Constructor anterior a V4 (sin costo unitario). */
    public MovimientoInventarioResponse(Long id, Long idInsumo, String insumo, String unidad, TipoMovimiento tipo,
                                        BigDecimal cantidad, LocalDateTime fecha, String motivo, String usuario) {
        this(id, idInsumo, insumo, unidad, tipo, cantidad, fecha, motivo, usuario, null);
    }
}
