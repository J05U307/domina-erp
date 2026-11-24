package com.domina.erp.ui.componentes.tabla;

import java.text.Normalizer;
import java.util.Arrays;
import java.util.Locale;
import java.util.Objects;

/**
 * Búsqueda local tolerante: sin tildes, sin mayúsculas y con todas las
 * palabras de la búsqueda presentes en alguno de los campos.
 *
 * <pre>{@code
 * FiltroTexto.coincide("cafe gra", "Café en grano", "kg"); // true
 * }</pre>
 */
public final class FiltroTexto {

    private FiltroTexto() {
    }

    public static boolean coincide(String busqueda, String... campos) {
        if (busqueda == null || busqueda.isBlank()) {
            return true;
        }
        String texto = normalizar(String.join(" ",
                Arrays.stream(campos).filter(Objects::nonNull).toList()));
        for (String palabra : normalizar(busqueda).split("\\s+")) {
            if (!palabra.isEmpty() && !texto.contains(palabra)) {
                return false;
            }
        }
        return true;
    }

    /** Minúsculas y sin tildes: "Café Ñandú" → "cafe nandu". */
    public static String normalizar(String texto) {
        if (texto == null) {
            return "";
        }
        String sinTildes = Normalizer.normalize(texto, Normalizer.Form.NFD).replaceAll("\\p{M}+", "");
        return sinTildes.toLowerCase(Locale.ROOT).trim();
    }
}
