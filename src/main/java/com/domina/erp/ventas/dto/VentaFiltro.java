package com.domina.erp.ventas.dto;

import com.domina.erp.ventas.entity.EstadoVenta;

import java.time.LocalDate;

/** Todos opcionales. {@code desde}/{@code hasta} inclusivos por día. */
public record VentaFiltro(
        LocalDate desde,
        LocalDate hasta,
        Long idCliente,
        Long idUsuario,
        EstadoVenta estado,
        Long idSesionCaja) {
}
