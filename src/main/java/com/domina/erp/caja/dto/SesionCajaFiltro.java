package com.domina.erp.caja.dto;

import com.domina.erp.caja.entity.EstadoSesionCaja;

import java.time.LocalDate;

/** Todos opcionales. {@code desde}/{@code hasta} inclusivos por día, sobre la fecha de apertura. */
public record SesionCajaFiltro(
        Long idCaja,
        LocalDate desde,
        LocalDate hasta,
        EstadoSesionCaja estado) {
}
