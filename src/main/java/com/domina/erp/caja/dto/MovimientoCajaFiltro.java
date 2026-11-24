package com.domina.erp.caja.dto;

import com.domina.erp.caja.entity.TipoMovimientoCaja;

import java.time.LocalDate;

/** Todos opcionales. {@code desde}/{@code hasta} inclusivos por día. Sin sesión = todas. */
public record MovimientoCajaFiltro(
        Long idSesion,
        LocalDate desde,
        LocalDate hasta,
        TipoMovimientoCaja tipo) {
}
