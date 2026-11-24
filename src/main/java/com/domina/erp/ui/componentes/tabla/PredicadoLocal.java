package com.domina.erp.ui.componentes.tabla;

import com.domina.erp.ui.componentes.bloques.Filtros;

import java.util.List;
import java.util.Map;
import java.util.function.BiPredicate;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * Arma el predicado de una lista en memoria a partir de los {@link Filtros}
 * de la barra (lógica pura, compartida por {@link TablaDatos} y
 * {@code ListaTarjetas}).
 * <ul>
 *   <li>La búsqueda usa {@link FiltroTexto#coincide} sobre los campos dados.</li>
 *   <li>Cada filtro local se aplica solo si su valor no es {@code null} ni
 *       {@code Boolean.FALSE} (un check desmarcado = sin filtro).</li>
 * </ul>
 *
 * <pre>{@code
 * PredicadoLocal.de(filtros, List.of(Categoria::nombre),
 *         Map.of("estado", (c, v) -> c.estado() == v));
 * }</pre>
 */
public final class PredicadoLocal {

    private PredicadoLocal() {
    }

    public static <T> Predicate<T> de(Filtros filtros, List<Function<T, String>> camposBusqueda,
                                      Map<String, BiPredicate<T, Object>> filtrosLocales) {
        Filtros f = filtros == null ? Filtros.VACIO : filtros;
        String texto = f.texto();
        return item -> {
            if (item == null) {
                return false;
            }
            if (!texto.isEmpty() && !camposBusqueda.isEmpty()) {
                String[] campos = new String[camposBusqueda.size()];
                for (int i = 0; i < campos.length; i++) {
                    campos[i] = camposBusqueda.get(i).apply(item);
                }
                if (!FiltroTexto.coincide(texto, campos)) {
                    return false;
                }
            }
            for (Map.Entry<String, BiPredicate<T, Object>> e : filtrosLocales.entrySet()) {
                Object valor = f.valor(e.getKey());
                if (valor == null || Boolean.FALSE.equals(valor)) {
                    continue;
                }
                if (!e.getValue().test(item, valor)) {
                    return false;
                }
            }
            return true;
        };
    }
}
