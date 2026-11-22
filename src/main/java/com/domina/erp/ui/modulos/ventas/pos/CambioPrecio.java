package com.domina.erp.ui.modulos.ventas.pos;

import com.domina.erp.ui.infra.Formato;

import java.math.BigDecimal;

/**
 * Precio de una línea del carrito que cambió al consultar los precios
 * vigentes (decisión 8: se actualiza y se avisa, sin pedir confirmación).
 */
public record CambioPrecio(VariantePos variante, BigDecimal anterior, BigDecimal nuevo) {

    /** "El precio de Latte Grande cambió de S/ 9.00 a S/ 10.00". */
    public String mensaje() {
        return "El precio de " + variante.nombreCompleto() + " cambió de " + Formato.moneda(anterior)
                + " a " + Formato.moneda(nuevo);
    }
}
