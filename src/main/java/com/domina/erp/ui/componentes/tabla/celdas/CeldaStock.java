package com.domina.erp.ui.componentes.tabla.celdas;

import com.domina.erp.ui.componentes.bloques.BarraStock;

import java.math.BigDecimal;
import java.util.function.Function;
import java.util.function.Predicate;

/** {@link BarraStock} (actual vs mínimo) + cantidad con unidad. */
public class CeldaStock<T> extends CeldaBase<T> {

    private final Function<T, BigDecimal> actual;
    private final Function<T, BigDecimal> minimo;
    private final Function<T, String> unidad;
    private final Predicate<T> activo;
    private final BarraStock barra = new BarraStock();

    public CeldaStock(Function<T, BigDecimal> actual, Function<T, BigDecimal> minimo,
                      Function<T, String> unidad, Predicate<T> activo) {
        this.actual = actual;
        this.minimo = minimo;
        this.unidad = unidad;
        this.activo = activo;
        getStyleClass().add("dm-celda--stock");
    }

    @Override
    protected void mostrar(T item) {
        barra.mostrar(actual.apply(item), minimo.apply(item),
                unidad == null ? null : unidad.apply(item), activo == null || activo.test(item));
        soloGrafico();
        setGraphic(barra);
    }
}
