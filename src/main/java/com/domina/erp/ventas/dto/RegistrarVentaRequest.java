package com.domina.erp.ventas.dto;

import java.util.List;

/** Cobro del POS (opción B): la venta se crea ya CONFIRMADA. {@code idCliente} opcional. */
public record RegistrarVentaRequest(Long idCliente, List<LineaVentaRequest> detalles, List<PagoRequest> pagos) {
}
