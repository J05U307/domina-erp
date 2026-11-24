package com.domina.erp.ui.infra.exportacion;

import java.util.Objects;

/** Indicador: etiqueta y valor (se formatea según {@code tipo}). */
public record KpiReporte(String etiqueta, Object valor, TipoColumna tipo) {

    public KpiReporte {
        Objects.requireNonNull(etiqueta, "etiqueta");
        tipo = tipo == null ? TipoColumna.TEXTO : tipo;
    }
}
