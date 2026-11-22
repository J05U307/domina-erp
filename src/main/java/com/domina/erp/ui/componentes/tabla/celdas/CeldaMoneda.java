package com.domina.erp.ui.componentes.tabla.celdas;

import com.domina.erp.ui.infra.Formato;

import java.math.BigDecimal;
import java.util.function.Function;

/** Monto en soles ("S/ 12.50"), alineado a la derecha. */
public class CeldaMoneda<T> extends CeldaBase<T> {

    private final Function<T, BigDecimal> valor;

    public CeldaMoneda(Function<T, BigDecimal> valor) {
        this.valor = valor;
        getStyleClass().addAll("dm-celda__texto", "dm-celda--numero");
    }

    @Override
    protected void mostrar(T item) {
        setGraphic(null);
        setText(Formato.moneda(valor.apply(item)));
    }
}
