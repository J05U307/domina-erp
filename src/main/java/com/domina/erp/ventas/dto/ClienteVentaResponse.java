package com.domina.erp.ventas.dto;

import com.domina.erp.terceros.entity.TipoDocumento;

/** Cliente de la venta (para detalle y ticket). {@code tipoDocumento} null si no tiene documento. */
public record ClienteVentaResponse(Long id, String nombre, String numeroDocumento, TipoDocumento tipoDocumento) {
}
