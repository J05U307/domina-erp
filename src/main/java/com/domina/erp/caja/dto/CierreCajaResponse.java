package com.domina.erp.caja.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Resultado del cierre. {@code diferencia = montoContado − montoEsperado} (positivo = sobra,
 * negativo = falta). {@code otrosMedios}: resumen de pagos no efectivo (no entran al esperado).
 */
public record CierreCajaResponse(
        Long idSesion,
        String caja,
        BigDecimal montoInicial,
        BigDecimal totalVentasEfectivo,
        BigDecimal totalIngresos,
        BigDecimal totalEgresos,
        BigDecimal montoEsperado,
        BigDecimal montoContado,
        BigDecimal diferencia,
        String observacion,
        LocalDateTime fechaApertura,
        LocalDateTime fechaCierre,
        String usuarioApertura,
        String usuarioCierre,
        List<TotalMedioPago> otrosMedios,
        BigDecimal totalOtrosMedios) {
}
