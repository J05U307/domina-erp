package com.domina.erp.ventas.dto;

import java.math.BigDecimal;

/** Insumo sin stock suficiente para la venta (cantidades en su unidad base). */
public record FaltanteStock(Long idInsumo, String insumo, BigDecimal requerido, BigDecimal disponible, String unidad) {
}
