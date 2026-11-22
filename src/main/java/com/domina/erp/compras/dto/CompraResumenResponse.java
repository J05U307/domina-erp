package com.domina.erp.compras.dto;

import com.domina.erp.compras.entity.EstadoCompra;
import com.domina.erp.compras.entity.TipoComprobante;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Fila del listado de compras. */
public record CompraResumenResponse(
        Long id,
        LocalDateTime fecha,
        Long idProveedor,
        String proveedor,
        TipoComprobante tipoDocumento,
        String numeroDocumento,
        BigDecimal total,
        EstadoCompra estado,
        boolean tieneComprobante,
        String usuario) {
}
