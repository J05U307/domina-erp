package com.domina.erp.catalogo.dto;

import com.domina.erp.catalogo.entity.TipoProducto;
import com.domina.erp.shared.enums.Estado;

import java.math.BigDecimal;

public record VarianteResponse(
        Long id,
        Long idProducto,
        String productoNombre,
        String nombre,
        BigDecimal precio,
        InsumoResumenResponse insumoReventa,
        TipoProducto tipoProducto,
        boolean vendible,
        Estado estado) {
}
