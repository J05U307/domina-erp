package com.domina.erp.compras.dto;

import com.domina.erp.compras.entity.TipoComprobante;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.List;

/**
 * Crear y actualizar compra (borrador). {@code fecha} null = ahora; no puede ser futura.
 * Comprobante ({@code tipoDocumento}, {@code numeroDocumento}) opcional; un número exige tipo.
 * {@code lineas} puede ser null o vacía en borrador; confirmar exige al menos una.
 */
public record CompraRequest(
        @NotNull(message = "El proveedor es obligatorio")
        Long idProveedor,

        LocalDate fecha,

        TipoComprobante tipoDocumento,

        @Size(max = 50, message = "El número de comprobante no debe superar 50 caracteres")
        String numeroDocumento,

        List<@Valid @NotNull(message = "La línea no puede ser nula") LineaCompraRequest> lineas) {
}
