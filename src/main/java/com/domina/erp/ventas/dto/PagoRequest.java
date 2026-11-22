package com.domina.erp.ventas.dto;

import java.math.BigDecimal;

/**
 * Un pago del cobro. {@code monto}: cuánto del total cubre este pago (&gt; 0).
 * {@code montoRecibido}: solo EFECTIVO, opcional (null = exacto); debe ser ≥ monto y el vuelto
 * lo calcula el Service. En digitales/tarjeta se ignora. {@code referencia}: n.º de operación,
 * opcional (máx. 100).
 */
public record PagoRequest(Long idMedioPago, BigDecimal monto, BigDecimal montoRecibido, String referencia) {
}
