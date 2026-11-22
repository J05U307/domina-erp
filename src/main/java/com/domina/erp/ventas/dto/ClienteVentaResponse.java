package com.domina.erp.ventas.dto;

/** Cliente de la venta (para detalle y ticket). */
public record ClienteVentaResponse(Long id, String nombre, String numeroDocumento) {
}
