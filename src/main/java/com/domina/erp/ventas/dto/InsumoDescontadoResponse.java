package com.domina.erp.ventas.dto;

import java.math.BigDecimal;

/**
 * Insumo que salió del inventario por una venta: suma de sus movimientos {@code SALIDA_VENTA}
 * con ese {@code idVenta}. {@code cantidad} es positiva, en la unidad base del insumo
 * ({@code unidad} = símbolo, p. ej. "g").
 */
public record InsumoDescontadoResponse(Long idInsumo, String insumo, BigDecimal cantidad, String unidad) {
}
