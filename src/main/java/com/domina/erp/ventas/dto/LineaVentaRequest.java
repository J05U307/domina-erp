package com.domina.erp.ventas.dto;

import java.math.BigDecimal;

/**
 * Una línea del carrito: variante y cantidad. La cantidad debe ser un entero ≥ 1 (V1 no vende
 * fracciones; un decimal se rechaza con {@code VALIDACION}). La UI nunca envía precios.
 */
public record LineaVentaRequest(Long idVariante, BigDecimal cantidad) {

    /** Atajo para el POS, que solo maneja unidades enteras. */
    public LineaVentaRequest(Long idVariante, int cantidad) {
        this(idVariante, BigDecimal.valueOf(cantidad));
    }
}
