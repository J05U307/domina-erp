package com.domina.erp.ui.infra.exportacion;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Exporta un {@link DocumentoReporte} a CSV.
 *
 * <p><b>Decisión:</b> un solo archivo con TODAS las secciones una tras otra
 * (cada una con su título en la primera celda y separada de la anterior por
 * una línea en blanco), de modo que el archivo sea autosuficiente. Estructura:
 * título, periodo, filtros, "Generado", luego cada sección (KPIs como pares
 * etiqueta;valor; tablas con encabezado, filas y fila de totales).</p>
 *
 * <p>Formato: separador {@code ;}, UTF-8 con BOM (Excel muestra bien tildes y
 * ñ), fin de línea CRLF, comillas solo cuando la celda contiene {@code ;},
 * comillas o saltos de línea; decimales con punto y sin separador de miles,
 * montos sin "S/", fechas dd/MM/yyyy. Sin dependencias de JavaFX.</p>
 */
public final class ExportadorCsv {

    public static final char SEPARADOR = ';';
    public static final String SALTO = "\r\n";
    private static final String BOM = "﻿";

    private ExportadorCsv() {
    }

    /** Contenido completo del CSV (con BOM inicial). */
    public static String generar(DocumentoReporte doc) {
        StringBuilder sb = new StringBuilder(BOM);
        linea(sb, doc.titulo());
        if (doc.subtitulo() != null && !doc.subtitulo().isBlank()) {
            linea(sb, "Periodo", doc.subtitulo());
        }
        for (FiltroReporte f : doc.filtros()) {
            linea(sb, f.etiqueta(), f.valor());
        }
        linea(sb, "Generado", FormatoReporte.csv(doc.generadoEn(), TipoColumna.FECHA)
                + " " + String.format("%02d:%02d", doc.generadoEn().getHour(), doc.generadoEn().getMinute()));
        if (doc.usuario() != null && !doc.usuario().isBlank()) {
            linea(sb, "Usuario", doc.usuario());
        }
        for (SeccionReporte seccion : doc.secciones()) {
            sb.append(SALTO);
            if (seccion.titulo() != null && !seccion.titulo().isBlank()) {
                linea(sb, seccion.titulo());
            }
            switch (seccion) {
                case KpisReporte k -> {
                    for (KpiReporte kpi : k.kpis()) {
                        linea(sb, kpi.etiqueta(), FormatoReporte.csv(kpi.valor(), kpi.tipo()));
                    }
                }
                case TablaReporte t -> tabla(sb, t);
            }
        }
        return sb.toString();
    }

    /** Escribe el archivo en UTF-8 (el BOM va dentro del texto). */
    public static void generar(DocumentoReporte doc, Path destino) {
        try {
            Files.write(destino, generar(doc).getBytes(StandardCharsets.UTF_8));
        } catch (IOException ex) {
            throw new UncheckedIOException("No se pudo escribir el CSV " + destino, ex);
        }
    }

    private static void tabla(StringBuilder sb, TablaReporte t) {
        linea(sb, t.columnas().stream().map(ColumnaReporte::nombre).toArray(String[]::new));
        for (List<Object> fila : t.filas()) {
            celdas(sb, t, fila);
        }
        if (t.totales() != null) {
            celdas(sb, t, t.totales());
        }
    }

    private static void celdas(StringBuilder sb, TablaReporte t, List<Object> fila) {
        List<String> textos = new ArrayList<>();
        for (int i = 0; i < fila.size(); i++) {
            textos.add(FormatoReporte.csv(fila.get(i), t.columnas().get(i).tipo()));
        }
        linea(sb, textos.toArray(String[]::new));
    }

    private static void linea(StringBuilder sb, String... celdas) {
        for (int i = 0; i < celdas.length; i++) {
            if (i > 0) {
                sb.append(SEPARADOR);
            }
            sb.append(escapar(celdas[i]));
        }
        sb.append(SALTO);
    }

    /** Entrecomilla si hay {@code ;}, comillas o saltos de línea; duplica las comillas. */
    static String escapar(String texto) {
        if (texto == null) {
            return "";
        }
        if (texto.indexOf(SEPARADOR) >= 0 || texto.indexOf('"') >= 0
                || texto.indexOf('\n') >= 0 || texto.indexOf('\r') >= 0) {
            return '"' + texto.replace("\"", "\"\"") + '"';
        }
        return texto;
    }
}
