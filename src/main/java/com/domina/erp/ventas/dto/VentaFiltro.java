package com.domina.erp.ventas.dto;

import com.domina.erp.ventas.entity.EstadoVenta;

import java.time.LocalDate;

/**
 * Todos opcionales. {@code desde}/{@code hasta} inclusivos por día; {@code numero} = id exacto de la
 * venta. Para un CAJERO, {@code idUsuario} se ignora y se fuerza al usuario de la sesión.
 */
public record VentaFiltro(
        LocalDate desde,
        LocalDate hasta,
        Long idCliente,
        Long idUsuario,
        EstadoVenta estado,
        Long idSesionCaja,
        Long idCaja,
        Long idMedioPago,
        Long numero) {

    public VentaFiltro(LocalDate desde, LocalDate hasta, Long idCliente, Long idUsuario,
                       EstadoVenta estado, Long idSesionCaja) {
        this(desde, hasta, idCliente, idUsuario, estado, idSesionCaja, null, null, null);
    }
}
