package com.domina.erp.ui.modulos.ventas.pos;

import com.domina.erp.ui.infra.Formato;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;

/**
 * Producto de la rejilla del POS con sus variantes vendibles (record de UI).
 *
 * @param id        id del producto
 * @param nombre    nombre ("Capuccino")
 * @param categoria nombre de la categoría ("Calientes"); en blanco = "Otros"
 * @param variantes variantes activas y vendibles (al menos una)
 */
public record ProductoPos(long id, String nombre, String categoria, List<VariantePos> variantes) {

    public ProductoPos {
        nombre = nombre == null ? "" : nombre.strip();
        categoria = categoria == null || categoria.isBlank() ? "Otros" : categoria.strip();
        variantes = variantes == null ? List.of() : List.copyOf(variantes);
    }

    public boolean tieneVariasVariantes() {
        return variantes.size() > 1;
    }

    public BigDecimal precioMinimo() {
        return variantes.stream().map(VariantePos::precio).min(Comparator.naturalOrder()).orElse(BigDecimal.ZERO);
    }

    public BigDecimal precioMaximo() {
        return variantes.stream().map(VariantePos::precio).max(Comparator.naturalOrder()).orElse(BigDecimal.ZERO);
    }

    /** "S/ 8.50 – 10.50" si los precios varían, o "S/ 6.00" si son iguales. */
    public String textoPrecio() {
        BigDecimal min = precioMinimo();
        BigDecimal max = precioMaximo();
        if (min.compareTo(max) == 0) {
            return Formato.moneda(min);
        }
        return Formato.moneda(min) + " – " + Formato.decimal2(max);
    }
}
