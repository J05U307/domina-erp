package com.domina.erp.inventario.dto;

import com.domina.erp.shared.enums.Estado;

import java.math.BigDecimal;

/** {@code costoPromedio} y {@code ultimoCosto}: por unidad base (escala 6). */
public record InsumoResponse(
        Long id,
        UnidadMedidaResumenResponse unidadBase,
        String nombre,
        String descripcion,
        BigDecimal stockActual,
        BigDecimal stockMinimo,
        Estado estado,
        BigDecimal costoPromedio,
        BigDecimal ultimoCosto) {

    /** Compatibilidad con el constructor anterior (sin costos): costo promedio 0 y sin último costo. */
    public InsumoResponse(Long id, UnidadMedidaResumenResponse unidadBase, String nombre, String descripcion,
                          BigDecimal stockActual, BigDecimal stockMinimo, Estado estado) {
        this(id, unidadBase, nombre, descripcion, stockActual, stockMinimo, estado, BigDecimal.ZERO, null);
    }
}
