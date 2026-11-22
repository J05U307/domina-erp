package com.domina.erp.ventas.dto;

import com.domina.erp.ventas.entity.EstadoVenta;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Fila del listado de ventas. {@code cliente} null = ocasional; {@code medios}: "Efectivo + Yape". */
public record VentaResumenResponse(
        Long id,
        LocalDateTime fecha,
        EstadoVenta estado,
        String cliente,
        String usuario,
        String caja,
        Long idSesionCaja,
        BigDecimal total,
        String medios) {
}
