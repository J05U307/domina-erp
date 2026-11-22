package com.domina.erp.ui.componentes.bloques;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

/**
 * Valores de un formulario, con getters tipados por clave.
 *
 * <pre>{@code
 * Valores v = formulario.valores();
 * new CategoriaRequest(v.texto("nombre"), v.textoONulo("descripcion"));
 * Long idUnidad = v.idDe("idUnidadBase", UnidadMedidaResponse::id);
 * }</pre>
 */
public final class Valores {

    private final Map<String, Object> datos;

    public Valores(Map<String, Object> datos) {
        this.datos = Collections.unmodifiableMap(new HashMap<>(datos));
    }

    public Object get(String clave) {
        return datos.get(clave);
    }

    /** Texto recortado; {@code ""} si está vacío. */
    public String texto(String clave) {
        String t = textoONulo(clave);
        return t == null ? "" : t;
    }

    /** Texto recortado; {@code null} si está vacío. */
    public String textoONulo(String clave) {
        Object v = datos.get(clave);
        if (v == null) {
            return null;
        }
        String t = v.toString().trim();
        return t.isEmpty() ? null : t;
    }

    public BigDecimal decimal(String clave) {
        Object v = datos.get(clave);
        return v instanceof BigDecimal b ? b : null;
    }

    public LocalDate fecha(String clave) {
        Object v = datos.get(clave);
        return v instanceof LocalDate f ? f : null;
    }

    public boolean booleano(String clave) {
        return Boolean.TRUE.equals(datos.get(clave));
    }

    @SuppressWarnings("unchecked")
    public <E extends Enum<E>> E enumeracion(String clave) {
        return (E) datos.get(clave);
    }

    @SuppressWarnings("unchecked")
    public <T> T objeto(String clave) {
        return (T) datos.get(clave);
    }

    /** Id del objeto elegido en un combo ({@code null} si no hay). */
    public <T> Long idDe(String clave, Function<T, Long> id) {
        T obj = objeto(clave);
        return obj == null ? null : id.apply(obj);
    }

    public Map<String, Object> comoMapa() {
        return datos;
    }
}
