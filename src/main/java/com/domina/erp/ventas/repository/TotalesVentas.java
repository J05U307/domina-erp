package com.domina.erp.ventas.repository;

import java.math.BigDecimal;

/** Proyección JPQL: cantidad de ventas y suma de sus totales ({@code total} null si no hay ventas). */
public record TotalesVentas(Long cantidad, BigDecimal total) {
}
