package com.domina.erp.reportes.dto;

import java.time.LocalDate;

/**
 * Periodo del reporte: {@code desde} y {@code hasta} obligatorios e inclusivos por día (zona del
 * sistema). {@code idCaja} opcional: solo lo usa el reporte de ventas (ventas y sesiones de esa caja).
 */
public record FiltroReporte(LocalDate desde, LocalDate hasta, Long idCaja) {

    public FiltroReporte(LocalDate desde, LocalDate hasta) {
        this(desde, hasta, null);
    }
}
