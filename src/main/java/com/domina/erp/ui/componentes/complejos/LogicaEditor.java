package com.domina.erp.ui.componentes.complejos;

import java.util.List;
import java.util.Objects;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Lógica pura de {@link EditorLineas} (sin JavaFX) para poder probarla.
 */
final class LogicaEditor {

    /** Línea y propiedad a las que apunta un campo de error del backend. */
    record RefLinea(int indice, String propiedad) {
    }

    private static final Pattern INDICE = Pattern.compile("^.*?\\[(\\d+)\\](?:\\.(.+))?$");

    private LogicaEditor() {
    }

    /**
     * Interpreta {@code "detalles[2].cantidad"} como línea 2, propiedad
     * {@code cantidad}. Devuelve {@code null} si el campo no trae índice.
     */
    static RefLinea parsearCampo(String campo) {
        if (campo == null) {
            return null;
        }
        Matcher m = INDICE.matcher(campo.trim());
        if (!m.matches()) {
            return null;
        }
        try {
            return new RefLinea(Integer.parseInt(m.group(1)), m.group(2));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** Índice de la primera línea con esa clave, o -1. */
    static <T> int buscarPorClave(List<T> lineas, Function<T, Object> clave, Object buscada) {
        for (int i = 0; i < lineas.size(); i++) {
            if (Objects.equals(clave.apply(lineas.get(i)), buscada)) {
                return i;
            }
        }
        return -1;
    }

    /**
     * Siguiente celda editable al pulsar Tab/Enter: primero en la misma fila,
     * luego en la fila siguiente (o la anterior si {@code adelante} es false).
     *
     * @param editables {@code editables[c]} indica si la columna c es editable
     * @return {@code {fila, columna}} o {@code null} si no hay más
     */
    static int[] siguiente(int fila, int columna, boolean[] editables, int filas, boolean adelante) {
        int paso = adelante ? 1 : -1;
        int c = columna + paso;
        while (c >= 0 && c < editables.length) {
            if (editables[c]) {
                return new int[]{fila, c};
            }
            c += paso;
        }
        int f = fila + paso;
        if (f < 0 || f >= filas) {
            return null;
        }
        c = adelante ? 0 : editables.length - 1;
        while (c >= 0 && c < editables.length) {
            if (editables[c]) {
                return new int[]{f, c};
            }
            c += paso;
        }
        return null;
    }

    /** Primera columna editable, o -1. */
    static int primeraEditable(boolean[] editables) {
        for (int i = 0; i < editables.length; i++) {
            if (editables[i]) {
                return i;
            }
        }
        return -1;
    }

    /**
     * Aviso para errores de línea del backend: el motivo concreto ("Línea 2: …");
     * con varias líneas, cada motivo en su renglón (sin repetir).
     */
    static String textoErroresLineas(java.util.Map<Integer, String> errores) {
        java.util.List<Integer> filas = new java.util.ArrayList<>(errores.keySet());
        java.util.Collections.sort(filas);
        java.util.LinkedHashSet<String> textos = new java.util.LinkedHashSet<>();
        for (Integer f : filas) {
            textos.add("Línea " + (f + 1) + ": " + errores.get(f));
        }
        return String.join("\n", textos);
    }
}
