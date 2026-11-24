package com.domina.erp.ui.componentes.tabla.celdas;

import com.domina.erp.ui.infra.Formato;

import java.math.BigDecimal;
import java.util.function.Function;

/** Cantidad con símbolo de unidad ("250 g"), alineada a la derecha. */
public class CeldaCantidad<T> extends CeldaBase<T> {

    private final Function<T, BigDecimal> valor;
    private final Function<T, String> unidad;

    public CeldaCantidad(Function<T, BigDecimal> valor, Function<T, String> unidad) {
        this.valor = valor;
        this.unidad = unidad;
        getStyleClass().addAll("dm-celda__texto", "dm-celda--numero");
    }

    @Override
    protected void mostrar(T item) {
        setGraphic(null);
        setText(Formato.cantidad(valor.apply(item), unidad == null ? null : unidad.apply(item)));
    }
}
