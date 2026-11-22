package com.domina.erp.ui.infra.exportacion;

import java.util.List;

/** Sección de indicadores (se dibuja como tarjetas en el PDF). */
public record KpisReporte(String titulo, List<KpiReporte> kpis) implements SeccionReporte {

    public KpisReporte {
        kpis = List.copyOf(kpis);
    }
}
