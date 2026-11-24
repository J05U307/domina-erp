package com.domina.erp.ui.modulos.ventas.pos;

import java.math.BigDecimal;
import java.util.Objects;

/**
 * Variante vendible tal como la muestra el POS (record de UI, sin dependencia
 * del backend). {@code nombre} es el de la variante ("Grande"); si está en
 * blanco o es igual al producto, la variante se presenta solo con el nombre
 * del producto.
 *
 * @param id       id de la variante
 * @param producto nombre del producto ("Capuccino")
 * @param nombre   nombre de la variante ("Grande")
 * @param precio   precio vigente (incluye IGV)
 */
public record VariantePos(long id, String producto, String nombre, BigDecimal precio) {

    public VariantePos {
        producto = producto == null ? "" : producto.strip();
        nombre = nombre == null ? "" : nombre.strip();
        precio = precio == null ? BigDecimal.ZERO : precio;
    }

    /** "Capuccino Grande" (o solo "Agua" si la variante no tiene nombre propio). */
    public String nombreCompleto() {
        if (nombre.isEmpty() || nombre.equalsIgnoreCase(producto)) {
            return producto;
        }
        return producto.isEmpty() ? nombre : producto + " " + nombre;
    }

    /** Copia con otro precio (cuando el backend informa el precio vigente). */
    public VariantePos conPrecio(BigDecimal nuevo) {
        return new VariantePos(id, producto, nombre, nuevo);
    }

    /** Misma variante (por id), sin importar el precio. */
    public boolean mismaQue(VariantePos otra) {
        return otra != null && otra.id == id;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof VariantePos v && v.id == id && v.precio.compareTo(precio) == 0
                && v.producto.equals(producto) && v.nombre.equals(nombre);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, producto, nombre, precio.stripTrailingZeros());
    }
}
