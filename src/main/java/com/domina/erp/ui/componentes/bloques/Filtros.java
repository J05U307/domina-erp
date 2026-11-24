package com.domina.erp.ui.componentes.bloques;

import com.domina.erp.ui.componentes.entradas.RangoFechas;

import java.time.LocalDate;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/**
 * Valores de una {@link BarraFiltros} en un momento dado (inmutable).
 *
 * <pre>{@code
 * Estado estado = filtros.valor("estado");
 * boolean bajo = filtros.activo("bajoStock");
 * String q = filtros.texto();
 * }</pre>
 */
public final class Filtros {

    public static final String BUSQUEDA = "busqueda";
    public static final Filtros VACIO = new Filtros(Map.of());

    private final Map<String, Object> valores;

    public Filtros(Map<String, Object> valores) {
        this.valores = Collections.unmodifiableMap(new HashMap<>(valores));
    }

    /** Texto de búsqueda recortado ({@code ""} si no hay). */
    public String texto() {
        Object v = valores.get(BUSQUEDA);
        return v == null ? "" : v.toString().trim();
    }

    /** Texto de búsqueda o {@code null} si está vacío (para los Filtro DTO del backend). */
    public String textoONulo() {
        String t = texto();
        return t.isEmpty() ? null : t;
    }

    @SuppressWarnings("unchecked")
    public <T> T valor(String clave) {
        return (T) valores.get(clave);
    }

    public boolean activo(String clave) {
        return Boolean.TRUE.equals(valores.get(clave));
    }

    public LocalDate desde(String clave) {
        Object v = valores.get(clave);
        return v instanceof RangoFechas.Rango r ? r.desde() : null;
    }

    public LocalDate hasta(String clave) {
        Object v = valores.get(clave);
        return v instanceof RangoFechas.Rango r ? r.hasta() : null;
    }

    public Filtros con(String clave, Object valor) {
        Map<String, Object> m = new HashMap<>(valores);
        m.put(clave, valor);
        return new Filtros(m);
    }

    public Map<String, Object> comoMapa() {
        return valores;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof Filtros f && f.valores.equals(valores);
    }

    @Override
    public int hashCode() {
        return valores.hashCode();
    }
}
