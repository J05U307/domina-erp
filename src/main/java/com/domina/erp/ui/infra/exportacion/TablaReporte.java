package com.domina.erp.ui.infra.exportacion;

import java.util.ArrayList;
import java.util.List;

/**
 * Tabla de un reporte. Cada fila tiene un valor por columna ({@code String},
 * {@code Number}, {@code LocalDate}/{@code LocalDateTime} o {@code null}).
 * {@code totales} es opcional (misma longitud que las columnas; {@code null}
 * en las celdas sin total; la primera suele ser el texto "Total").
 */
public record TablaReporte(String titulo, List<ColumnaReporte> columnas, List<List<Object>> filas,
                           List<Object> totales) implements SeccionReporte {

    public TablaReporte {
        columnas = List.copyOf(columnas);
        List<List<Object>> copia = new ArrayList<>();
        for (List<Object> fila : filas) {
            if (fila.size() != columnas.size()) {
                throw new IllegalArgumentException("La fila tiene " + fila.size() + " celdas y la tabla "
                        + columnas.size() + " columnas");
            }
            copia.add(new ArrayList<>(fila));
        }
        filas = java.util.Collections.unmodifiableList(copia);
        if (totales != null) {
            if (totales.size() != columnas.size()) {
                throw new IllegalArgumentException("Los totales deben tener una celda por columna");
            }
            totales = new ArrayList<>(totales);
        }
    }

    public TablaReporte(String titulo, List<ColumnaReporte> columnas, List<List<Object>> filas) {
        this(titulo, columnas, filas, null);
    }
}
