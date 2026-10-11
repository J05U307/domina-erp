package com.domina.erp.inventario.dto;

import com.domina.erp.inventario.entity.TipoMovimiento;

import java.time.LocalDate;

public record MovimientoFiltro(
        LocalDate desde,
        LocalDate hasta,
        TipoMovimiento tipo) {
}
