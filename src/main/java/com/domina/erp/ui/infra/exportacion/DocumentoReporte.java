package com.domina.erp.ui.infra.exportacion;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Modelo genérico de un reporte exportable (CSV/PDF), independiente de JavaFX
 * y del backend.
 *
 * @param nombreArchivo nombre sugerido SIN extensión ("reporte-ventas-2026-11")
 * @param titulo        "Reporte de ventas"
 * @param subtitulo     periodo, p. ej. "01/11/2026 al 22/11/2026" (puede ser null)
 * @param filtros       filtros aplicados (puede estar vacío)
 * @param generadoEn    fecha y hora de generación
 * @param usuario       quien lo genera (puede ser null)
 * @param secciones     KPIs y tablas, en orden
 */
public record DocumentoReporte(String nombreArchivo, String titulo, String subtitulo, List<FiltroReporte> filtros,
                               LocalDateTime generadoEn, String usuario, List<SeccionReporte> secciones) {

    public DocumentoReporte {
        nombreArchivo = nombreArchivo == null || nombreArchivo.isBlank() ? "reporte" : nombreArchivo;
        filtros = filtros == null ? List.of() : List.copyOf(filtros);
        generadoEn = generadoEn == null ? LocalDateTime.now() : generadoEn;
        secciones = List.copyOf(secciones);
    }
}
