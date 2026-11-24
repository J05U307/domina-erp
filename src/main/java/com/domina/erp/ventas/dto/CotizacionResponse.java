package com.domina.erp.ventas.dto;

import java.math.BigDecimal;
import java.util.List;

/**
 * Precios vigentes del carrito sin guardar nada. {@code lineas}: las vendibles, en el orden
 * recibido; {@code total} = Σ subtotales de esas líneas; {@code noDisponibles}: las que ya no se
 * pueden vender (variante/producto inactivo, sin receta o sin insumo de reventa).
 */
public record CotizacionResponse(
        List<LineaCotizadaResponse> lineas,
        BigDecimal total,
        List<LineaNoDisponibleResponse> noDisponibles) {
}
