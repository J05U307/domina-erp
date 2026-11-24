package com.domina.erp.ui.modulos.ventas.pos;

import com.domina.erp.ui.tema.Iconos;
import org.kordamp.ikonli.Ikon;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Filtro local de {@link RejillaProductos}: búsqueda sin tildes ni mayúsculas
 * por producto, variante o categoría (todas las palabras deben aparecer) y
 * filtro por categoría.
 */
public final class LogicaRejilla {

    /** Valor de la pestaña que muestra todas las categorías. */
    public static final String TODAS = "Todos";

    private LogicaRejilla() {
    }

    /** Categorías en orden de aparición, sin repetir. */
    public static List<String> categorias(List<ProductoPos> productos) {
        Set<String> r = new LinkedHashSet<>();
        productos.forEach(p -> r.add(p.categoria()));
        return new ArrayList<>(r);
    }

    public static List<ProductoPos> filtrar(List<ProductoPos> productos, String categoria, String texto) {
        String[] palabras = normalizar(texto).split("\\s+");
        List<ProductoPos> r = new ArrayList<>();
        for (ProductoPos p : productos) {
            boolean enCategoria = categoria == null || TODAS.equals(categoria) || categoria.equals(p.categoria());
            if (enCategoria && coincide(p, palabras)) {
                r.add(p);
            }
        }
        return r;
    }

    private static boolean coincide(ProductoPos p, String[] palabras) {
        StringBuilder sb = new StringBuilder(p.nombre()).append(' ').append(p.categoria());
        p.variantes().forEach(v -> sb.append(' ').append(v.nombre()));
        String heno = normalizar(sb.toString());
        for (String palabra : palabras) {
            if (!palabra.isEmpty() && !heno.contains(palabra)) {
                return false;
            }
        }
        return true;
    }

    /**
     * Ícono por el nombre de la categoría (no hay fotos): fríos → gota (primero,
     * para que «Café frío» no salga como caliente), calientes → taza, postres → regalo, comidas → sol, reventa/empaquetados →
     * paquete; el resto, etiqueta.
     */
    public static Ikon iconoCategoria(String categoria) {
        String c = normalizar(categoria);
        if (contieneAlguna(c, "fri", "helad", "frapp", "jugo", "agua", "gaseosa", "limonada")) {
            return Iconos.CATEGORIA_FRIA;
        }
        if (contieneAlguna(c, "calient", "cafe", "espresso", "infusion", "chocolate") || c.equals("te")) {
            return Iconos.CATEGORIA_CALIENTE;
        }
        if (contieneAlguna(c, "postre", "dulce", "torta", "pastel", "galleta", "keke", "brownie", "reposteria")) {
            return Iconos.CATEGORIA_DULCE;
        }
        if (contieneAlguna(c, "comida", "sandwich", "sanguche", "desayuno", "salado", "snack", "empanada")) {
            return Iconos.CATEGORIA_COMIDA;
        }
        if (contieneAlguna(c, "reventa", "empaquet", "envasad", "otros", "tienda")) {
            return Iconos.CATEGORIA_EMPAQUETADO;
        }
        return Iconos.CATEGORIA;
    }

    private static boolean contieneAlguna(String texto, String... partes) {
        for (String p : partes) {
            if (texto.contains(p)) {
                return true;
            }
        }
        return false;
    }

    /** Minúsculas y sin tildes: "Café Frío" → "cafe frio". */
    public static String normalizar(String texto) {
        if (texto == null) {
            return "";
        }
        String sinTildes = Normalizer.normalize(texto, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return sinTildes.toLowerCase(Locale.ROOT).strip();
    }
}
