package com.domina.erp.ui.modulos.ventas.pos;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Operaciones puras sobre las líneas del carrito (las usa {@link CarritoVenta}).
 * Las listas que reciben no se modifican: devuelven una lista nueva.
 */
public final class LogicaCarrito {

    private LogicaCarrito() {
    }

    /** Agrega 1 unidad: suma a la línea de la misma variante o crea una línea al final. */
    public static List<LineaCarrito> agregar(List<LineaCarrito> lineas, VariantePos variante) {
        List<LineaCarrito> r = new ArrayList<>(lineas);
        int i = indiceDe(r, variante);
        if (i >= 0) {
            r.set(i, r.get(i).conCantidad(r.get(i).cantidad() + 1));
        } else {
            r.add(new LineaCarrito(variante, 1));
        }
        return r;
    }

    /** Posición de la línea de esa variante (por id), o -1. */
    public static int indiceDe(List<LineaCarrito> lineas, VariantePos variante) {
        for (int i = 0; i < lineas.size(); i++) {
            if (lineas.get(i).variante().mismaQue(variante)) {
                return i;
            }
        }
        return -1;
    }

    /** Σ subtotales. */
    public static BigDecimal total(List<LineaCarrito> lineas) {
        BigDecimal t = BigDecimal.ZERO;
        for (LineaCarrito l : lineas) {
            t = t.add(l.subtotal());
        }
        return t;
    }

    /** Σ cantidades (ítems). */
    public static int unidades(List<LineaCarrito> lineas) {
        int n = 0;
        for (LineaCarrito l : lineas) {
            n += l.cantidad();
        }
        return n;
    }

    /**
     * Lee una cantidad escrita a mano: solo enteros ≥ 1 (decisión 4).
     * Devuelve {@code null} si el texto no es válido.
     */
    public static Integer parsearCantidad(String texto) {
        if (texto == null) {
            return null;
        }
        String t = texto.strip();
        if (t.isEmpty() || t.length() > 5 || !t.chars().allMatch(Character::isDigit)) {
            return null;
        }
        int v = Integer.parseInt(t);
        return v >= 1 ? v : null;
    }

    /**
     * Cambios de precio respecto a {@code vigentes} (id variante → precio).
     * Las variantes que no están en el mapa se dejan igual.
     */
    public static List<CambioPrecio> cambios(List<LineaCarrito> lineas, Map<Long, BigDecimal> vigentes) {
        List<CambioPrecio> r = new ArrayList<>();
        for (LineaCarrito l : lineas) {
            BigDecimal nuevo = vigentes.get(l.variante().id());
            if (nuevo != null && nuevo.compareTo(l.precio()) != 0) {
                r.add(new CambioPrecio(l.variante().conPrecio(nuevo), l.precio(), nuevo));
            }
        }
        return r;
    }

    /** Aplica los precios vigentes a las líneas (las demás quedan igual). */
    public static List<LineaCarrito> conPrecios(List<LineaCarrito> lineas, Map<Long, BigDecimal> vigentes) {
        List<LineaCarrito> r = new ArrayList<>(lineas.size());
        for (LineaCarrito l : lineas) {
            BigDecimal nuevo = vigentes.get(l.variante().id());
            r.add(nuevo != null && nuevo.compareTo(l.precio()) != 0
                    ? new LineaCarrito(l.variante().conPrecio(nuevo), l.cantidad()) : l);
        }
        return r;
    }
}
