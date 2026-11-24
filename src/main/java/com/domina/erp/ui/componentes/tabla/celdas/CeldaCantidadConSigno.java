package com.domina.erp.ui.componentes.tabla.celdas;

import com.domina.erp.ui.infra.Formato;

import java.math.BigDecimal;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * Cantidad con signo para movimientos: "+5 kg" en verde si es entrada,
 * "−2 kg" en rojo si es salida. El valor se muestra en absoluto; el signo lo
 * decide {@code esEntrada}.
 */
public class CeldaCantidadConSigno<T> extends CeldaBase<T> {

    public static final String MENOS = "−";

    private final Function<T, BigDecimal> valor;
    private final Function<T, String> unidad;
    private final Predicate<T> esEntrada;

    public CeldaCantidadConSigno(Function<T, BigDecimal> valor, Function<T, String> unidad, Predicate<T> esEntrada) {
        this.valor = valor;
        this.unidad = unidad;
        this.esEntrada = esEntrada;
        getStyleClass().addAll("dm-celda--numero", "dm-celda--con-signo");
    }

    @Override
    protected void mostrar(T item) {
        setGraphic(null);
        BigDecimal v = valor.apply(item);
        getStyleClass().removeAll("dm-celda--positivo", "dm-celda--negativo");
        if (v == null) {
            setText("");
            return;
        }
        boolean entrada = esEntrada.test(item);
        getStyleClass().add(entrada ? "dm-celda--positivo" : "dm-celda--negativo");
        setText((entrada ? "+" : MENOS) + Formato.cantidad(v.abs(), unidad == null ? null : unidad.apply(item)));
    }
}
