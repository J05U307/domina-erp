package com.domina.erp.compras.dto;

import com.domina.erp.compras.entity.EstadoCompra;

import java.time.LocalDate;

/**
 * Todos opcionales. {@code desde}/{@code hasta} inclusivos por día; {@code buscar}: número de
 * comprobante o nombre del proveedor.
 */
public record CompraFiltro(
        LocalDate desde,
        LocalDate hasta,
        Long idProveedor,
        EstadoCompra estado,
        String buscar) {
}
