package com.domina.erp.caja.dto;

import com.domina.erp.caja.entity.EstadoSesionCaja;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Fila del historial de sesiones. Los montos de cierre son null mientras está ABIERTA. */
public record SesionCajaResumenResponse(
        Long id,
        Long idCaja,
        String caja,
        EstadoSesionCaja estado,
        LocalDateTime fechaApertura,
        String usuarioApertura,
        BigDecimal montoInicial,
        LocalDateTime fechaCierre,
        String usuarioCierre,
        BigDecimal montoEsperado,
        BigDecimal montoContado,
        BigDecimal diferencia,
        String observacionCierre) {
}
