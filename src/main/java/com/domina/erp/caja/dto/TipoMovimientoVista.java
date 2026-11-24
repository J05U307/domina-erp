package com.domina.erp.caja.dto;

/**
 * Tipo que se muestra en la lista unificada de movimientos de caja. No es un valor de BD:
 * INGRESO/EGRESO vienen de {@code movimiento_caja.tipo}; VENTA es cada pago de una venta CONFIRMADA.
 */
public enum TipoMovimientoVista {
    VENTA,
    INGRESO,
    EGRESO
}
