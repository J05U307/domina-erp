package com.domina.erp.ventas.dto;

import com.domina.erp.catalogo.dto.CategoriaResumenResponse;
import com.domina.erp.catalogo.entity.TipoProducto;

import java.util.List;

/** Tarjeta de la rejilla del POS: producto activo con sus variantes activas y vendibles (por nombre). */
public record ProductoVentaResponse(
        Long idProducto,
        String producto,
        CategoriaResumenResponse categoria,
        TipoProducto tipoProducto,
        List<VarianteVentaResponse> variantes) {
}
