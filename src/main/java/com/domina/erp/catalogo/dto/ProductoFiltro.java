package com.domina.erp.catalogo.dto;

import com.domina.erp.catalogo.entity.TipoProducto;
import com.domina.erp.shared.enums.Estado;

public record ProductoFiltro(
        String buscar,
        Estado estado,
        Long idCategoria,
        TipoProducto tipoProducto) {
}
