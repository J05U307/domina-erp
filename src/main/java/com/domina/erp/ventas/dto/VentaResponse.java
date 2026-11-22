package com.domina.erp.ventas.dto;

import com.domina.erp.ventas.entity.EstadoVenta;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/** Venta completa. {@code cliente} null = cliente ocasional; {@code vuelto} = Σ vueltos (efectivo). */
public record VentaResponse(
        Long id,
        LocalDateTime fecha,
        EstadoVenta estado,
        ClienteVentaResponse cliente,
        Long idUsuario,
        String usuario,
        Long idCaja,
        String caja,
        Long idSesionCaja,
        List<DetalleVentaResponse> detalles,
        List<PagoResponse> pagos,
        BigDecimal subtotal,
        BigDecimal total,
        BigDecimal vuelto) {
}
