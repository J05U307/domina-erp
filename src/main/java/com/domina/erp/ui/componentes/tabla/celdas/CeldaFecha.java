package com.domina.erp.ui.componentes.tabla.celdas;

import com.domina.erp.ui.infra.Formato;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.Temporal;
import java.util.function.Function;

/**
 * Fecha ("17/11/2026") o fecha y hora ("17/11/2026 09:30"). Acepta
 * {@link LocalDate} o {@link LocalDateTime}; un {@code LocalDate} en una
 * columna con hora se muestra solo como fecha.
 */
public class CeldaFecha<T> extends CeldaBase<T> {

    private final Function<T, ? extends Temporal> valor;
    private final boolean conHora;

    public CeldaFecha(Function<T, ? extends Temporal> valor, boolean conHora) {
        this.valor = valor;
        this.conHora = conHora;
        getStyleClass().addAll("dm-celda__texto", "dm-celda--fecha");
    }

    @Override
    protected void mostrar(T item) {
        setGraphic(null);
        setText(formatear(valor.apply(item), conHora));
    }

    public static String formatear(Temporal t, boolean conHora) {
        if (t instanceof LocalDateTime ldt) {
            return conHora ? Formato.fechaHora(ldt) : Formato.fecha(ldt);
        }
        if (t instanceof LocalDate ld) {
            return Formato.fecha(ld);
        }
        return t == null ? "" : t.toString();
    }
}
