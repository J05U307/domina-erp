package com.domina.erp.ui.modulos.ventas.pos;

import java.math.BigDecimal;

/**
 * Línea de la venta en curso: una variante y su cantidad entera (≥ 1). Es
 * inmutable: cambiar la cantidad o el precio reemplaza la línea en la lista.
 */
public record LineaCarrito(VariantePos variante, int cantidad) {

    public LineaCarrito {
        if (variante == null) {
            throw new IllegalArgumentException("La línea necesita una variante");
        }
        if (cantidad < 1) {
            throw new IllegalArgumentException("La cantidad debe ser un entero mayor o igual a 1");
        }
    }

    public BigDecimal precio() {
        return variante.precio();
    }

    /** Precio × cantidad (los precios ya incluyen IGV). */
    public BigDecimal subtotal() {
        return variante.precio().multiply(BigDecimal.valueOf(cantidad));
    }

    public LineaCarrito conCantidad(int nueva) {
        return new LineaCarrito(variante, nueva);
    }
}
