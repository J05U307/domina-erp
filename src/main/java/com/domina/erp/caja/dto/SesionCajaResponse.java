package com.domina.erp.caja.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Sesión ABIERTA de la caja de esta PC con su cuadre en vivo.
 * {@code montoEsperado = montoInicial + totalVentasEfectivo + totalIngresos − totalEgresos}.
 * {@code otrosMedios}: pagos NO efectivo (Yape, Plin, tarjeta, otros) por medio; no suman al
 * esperado. {@code totalOtrosMedios} = suma de {@code otrosMedios}.
 * {@code abiertaDesdeOtroDia}: se abrió antes de hoy (la UI avisa; se cierra normalmente).
 */
public record SesionCajaResponse(
        Long id,
        CajaResponse caja,
        Long idUsuarioApertura,
        String usuarioApertura,
        LocalDateTime fechaApertura,
        BigDecimal montoInicial,
        BigDecimal totalVentasEfectivo,
        BigDecimal totalIngresos,
        BigDecimal totalEgresos,
        BigDecimal montoEsperado,
        List<TotalMedioPago> otrosMedios,
        BigDecimal totalOtrosMedios,
        boolean abiertaDesdeOtroDia) {
}
