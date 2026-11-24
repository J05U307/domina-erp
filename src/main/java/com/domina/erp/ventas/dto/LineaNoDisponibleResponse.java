package com.domina.erp.ventas.dto;

/**
 * Línea que ya no se puede vender. {@code descripcion} = "Producto - Variante" (null si la variante
 * no existe); {@code motivo} legible ("La variante está inactiva", ...).
 */
public record LineaNoDisponibleResponse(Long idVariante, String descripcion, String motivo) {
}
