package com.domina.erp.compras.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

import java.math.BigDecimal;

/**
 * Línea de compra tal como la ingresa el usuario. {@code costoUnitario} es por unidad de COMPRA.
 * Factor, cantidad base y subtotal los calcula el Service.
 */
public record LineaCompraRequest(
        @NotNull(message = "El insumo es obligatorio")
        Long idInsumo,

        @NotNull(message = "La unidad de compra es obligatoria")
        Long idUnidadCompra,

        @NotNull(message = "La cantidad es obligatoria")
        @Positive(message = "La cantidad debe ser mayor que cero")
        BigDecimal cantidadCompra,

        @NotNull(message = "El costo unitario es obligatorio")
        @PositiveOrZero(message = "El costo unitario no puede ser negativo")
        BigDecimal costoUnitario) {
}
