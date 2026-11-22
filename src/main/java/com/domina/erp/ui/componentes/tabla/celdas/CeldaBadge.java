package com.domina.erp.ui.componentes.tabla.celdas;

import com.domina.erp.ui.componentes.basicos.Badge;
import com.domina.erp.ui.componentes.basicos.EstadoBadge;
import com.domina.erp.ui.componentes.basicos.Estados;

import java.util.Objects;
import java.util.function.Function;

/**
 * Badge centrado de un enum. Sin mapa usa el registro central
 * {@link Estados} ({@link EstadoBadge}); con mapa, la presentación que dé
 * la función.
 */
public class CeldaBadge<T> extends CeldaBase<T> {

    private final Function<T, ? extends Enum<?>> valor;
    private final Function<Enum<?>, Estados.Presentacion> mapa;
    private Enum<?> previo;

    public CeldaBadge(Function<T, ? extends Enum<?>> valor, Function<Enum<?>, Estados.Presentacion> mapa) {
        this.valor = valor;
        this.mapa = mapa;
        getStyleClass().add("dm-celda--badge");
    }

    @Override
    protected void mostrar(T item) {
        Enum<?> v = valor.apply(item);
        soloGrafico();
        if (v == null) {
            previo = null;
            setGraphic(null);
            return;
        }
        if (getGraphic() == null || !Objects.equals(v, previo)) {
            if (mapa == null) {
                setGraphic(EstadoBadge.de(v));
            } else {
                Estados.Presentacion p = mapa.apply(v);
                if (p == null) {
                    p = Estados.presentacion(v);
                }
                setGraphic(Badge.de(p.texto(), p.tono(), p.icono()));
            }
            previo = v;
        }
    }
}
