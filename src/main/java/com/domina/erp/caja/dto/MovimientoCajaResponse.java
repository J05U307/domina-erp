package com.domina.erp.caja.dto;

import com.domina.erp.caja.entity.TipoMovimientoCaja;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record MovimientoCajaResponse(
        Long id,
        Long idSesion,
        String caja,
        TipoMovimientoCaja tipo,
        BigDecimal monto,
        String motivo,
        LocalDateTime fecha,
        String usuario) {
}
