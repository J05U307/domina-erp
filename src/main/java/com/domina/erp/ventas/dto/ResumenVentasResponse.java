package com.domina.erp.ventas.dto;

import java.math.BigDecimal;

/** Cantidad de ventas confirmadas y suma de sus totales (escala 2). */
public record ResumenVentasResponse(long cantidad, BigDecimal total) {
}
