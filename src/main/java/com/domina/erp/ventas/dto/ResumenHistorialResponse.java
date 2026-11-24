package com.domina.erp.ventas.dto;

import java.math.BigDecimal;

/** Totales del filtro actual del Historial de Ventas ("12 ventas · S/ 540.20"); total escala 2. */
public record ResumenHistorialResponse(long cantidad, BigDecimal total) {
}
