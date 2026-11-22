package com.domina.erp.compras.dto;

import com.domina.erp.inventario.dto.UnidadMedidaResumenResponse;

import java.math.BigDecimal;

/**
 * Línea calculada. {@code cantidadBase} está en {@code unidadBase} (la del insumo);
 * {@code costoUnitario} es por {@code unidadCompra}.
 */
public record DetalleCompraResponse(
        Long id,
        Long idInsumo,
        String insumo,
        UnidadMedidaResumenResponse unidadCompra,
        UnidadMedidaResumenResponse unidadBase,
        BigDecimal cantidadCompra,
        BigDecimal factorConversion,
        BigDecimal cantidadBase,
        BigDecimal costoUnitario,
        BigDecimal subtotal) {
}
