package com.domina.erp.ventas.dto;

import java.math.BigDecimal;

/** Variante vendible en el POS con su precio vigente (incluye IGV). */
public record VarianteVentaResponse(Long idVariante, String nombre, BigDecimal precio) {
}
