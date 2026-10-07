package com.domina.erp.catalogo.dto;

import com.domina.erp.catalogo.entity.TipoProducto;
import com.domina.erp.shared.enums.Estado;

public record ProductoResponse(
        Long id,
        CategoriaResumenResponse categoria,
        String nombre,
        String descripcion,
        TipoProducto tipoProducto,
        Estado estado) {
}
