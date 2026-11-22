package com.domina.erp.compras.dto;

import com.domina.erp.compras.entity.EstadoCompra;
import com.domina.erp.compras.entity.TipoComprobante;
import com.domina.erp.terceros.dto.ProveedorResumenResponse;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/** Compra completa con sus líneas. {@code editable} = estado EN_PROCESO. */
public record CompraResponse(
        Long id,
        LocalDateTime fecha,
        ProveedorResumenResponse proveedor,
        String usuario,
        TipoComprobante tipoDocumento,
        String numeroDocumento,
        BigDecimal total,
        EstadoCompra estado,
        boolean editable,
        String comprobanteRef,
        String comprobanteNombre,
        List<DetalleCompraResponse> lineas) {
}
