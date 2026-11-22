package com.domina.erp.caja.dto;

import com.domina.erp.configuracion.entity.TipoMedioPago;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Fila de la lista unificada de movimientos de caja (solo lectura: no se guarda en ningún lado).
 *
 * @param clave         identificador único en la lista: "M-{id movimiento}" o "P-{id pago}"
 * @param id            id del movimiento manual o del pago, según {@code origen}
 * @param descripcion   motivo del movimiento o "Venta N.º X · Medio"
 * @param monto         con signo: egreso negativo; ingresos y pagos positivos
 * @param medioPago     nombre del medio (solo VENTA)
 * @param tipoMedioPago tipo del medio (solo VENTA)
 * @param entraACaja    true para ingresos/egresos y pagos en EFECTIVO; false para digital/tarjeta/otros
 * @param usuario       quien registró el movimiento o la venta
 * @param idVenta       solo VENTA
 */
public record MovimientoUnificadoResponse(
        String clave,
        Long id,
        OrigenMovimientoCaja origen,
        TipoMovimientoVista tipo,
        LocalDateTime fecha,
        String descripcion,
        BigDecimal monto,
        String medioPago,
        TipoMedioPago tipoMedioPago,
        boolean entraACaja,
        String usuario,
        String caja,
        Long idSesion,
        Long idVenta) {
}
