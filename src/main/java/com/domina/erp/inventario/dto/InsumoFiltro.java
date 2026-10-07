package com.domina.erp.inventario.dto;

import com.domina.erp.shared.enums.Estado;

public record InsumoFiltro(
        String buscar,
        Estado estado,
        Boolean bajoStock) {
}
