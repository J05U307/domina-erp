package com.domina.erp.ui.infra.exportacion;

/** Bloque de un {@link DocumentoReporte}: un conjunto de KPIs o una tabla. */
public sealed interface SeccionReporte permits KpisReporte, TablaReporte {

    /** Título de la sección (puede ser {@code null} o vacío). */
    String titulo();
}
