package com.domina.erp.ui.componentes.bloques;

import com.domina.erp.shared.exception.DetalleError;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Lógica pura que reparte los {@link DetalleError} del backend entre los
 * campos de un formulario. Un detalle cae en el campo cuya clave coincide con
 * {@code detalle.campo()} (o con su alias, o con el último segmento de una
 * ruta como {@code detalles[0].cantidad}); el resto va a una lista general.
 *
 * <pre>{@code
 * var r = MapeoErrores.resolver(ex.getDetalles(), Set.of("nombre"), Map.of("idUnidadBase", "unidad"));
 * r.porCampo(); // {nombre=..., unidad=...}
 * r.generales(); // mensajes sin campo
 * }</pre>
 */
public final class MapeoErrores {

    public record Resultado(Map<String, String> porCampo, List<String> generales) {
        public boolean vacio() {
            return porCampo.isEmpty() && generales.isEmpty();
        }
    }

    private MapeoErrores() {
    }

    public static Resultado resolver(List<DetalleError> detalles, Set<String> claves, Map<String, String> alias) {
        Map<String, String> porCampo = new LinkedHashMap<>();
        List<String> generales = new ArrayList<>();
        if (detalles == null) {
            return new Resultado(porCampo, generales);
        }
        for (DetalleError d : detalles) {
            String clave = claveDe(d.campo(), claves, alias);
            if (clave != null) {
                porCampo.putIfAbsent(clave, d.mensaje());
            } else if (d.campo() == null || d.campo().isBlank()) {
                generales.add(d.mensaje());
            } else {
                generales.add(d.campo() + ": " + d.mensaje());
            }
        }
        return new Resultado(porCampo, generales);
    }

    private static String claveDe(String campo, Set<String> claves, Map<String, String> alias) {
        if (campo == null || campo.isBlank()) {
            return null;
        }
        if (alias != null && alias.containsKey(campo)) {
            return alias.get(campo);
        }
        if (claves.contains(campo)) {
            return campo;
        }
        int punto = campo.lastIndexOf('.');
        if (punto >= 0) {
            String ultimo = campo.substring(punto + 1);
            if (alias != null && alias.containsKey(ultimo)) {
                return alias.get(ultimo);
            }
            if (claves.contains(ultimo)) {
                return ultimo;
            }
        }
        return null;
    }
}
