package com.domina.erp.ui.modulos.reportes;

import com.domina.erp.ui.infra.Formato;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.List;
import java.util.Locale;

/** Reglas puras comunes a las pantallas de reportes (sin JavaFX). */
final class LogicaReportes {

    private static final Locale ES = Locale.of("es", "PE");
    private static final DateTimeFormatter ARCHIVO = DateTimeFormatter.ofPattern("yyyyMMdd");
    private static final DateTimeFormatter DIA_MES = DateTimeFormatter.ofPattern("dd/MM");

    private LogicaReportes() {
    }

    /** "01/11/2026 al 22/11/2026" (o solo la fecha si es un único día). */
    static String periodo(LocalDate desde, LocalDate hasta) {
        if (desde == null || hasta == null) {
            return null;
        }
        return desde.equals(hasta) ? Formato.fecha(desde) : Formato.fecha(desde) + " al " + Formato.fecha(hasta);
    }

    /** "reporte-compras-20261101-20261122" (sin extensión). */
    static String nombreArchivo(String base, LocalDate desde, LocalDate hasta) {
        if (desde == null || hasta == null) {
            return base;
        }
        return desde.equals(hasta) ? base + "-" + ARCHIVO.format(desde)
                : base + "-" + ARCHIVO.format(desde) + "-" + ARCHIVO.format(hasta);
    }

    /**
     * Etiquetas del eje de un gráfico por día: "lun 17" hasta 10 días; solo el día del mes ("17")
     * si el periodo cabe en un mes; "17/11" si cruza meses. Siempre únicas y en el mismo orden.
     */
    static List<String> etiquetasDias(List<LocalDate> dias) {
        if (dias.isEmpty()) {
            return List.of();
        }
        boolean mismoMes = dias.stream().allMatch(d -> d.getMonth() == dias.get(0).getMonth()
                && d.getYear() == dias.get(0).getYear());
        return dias.stream().map(d -> {
            if (dias.size() <= 10) {
                return d.getDayOfWeek().getDisplayName(TextStyle.SHORT, ES).replace(".", "") + " " + d.getDayOfMonth();
            }
            return mismoMes ? String.valueOf(d.getDayOfMonth()) : DIA_MES.format(d);
        }).toList();
    }

    /** Parte de {@code valor} sobre {@code maximo} entre 0 y 1 (0 si no hay máximo). */
    static double proporcion(BigDecimal valor, BigDecimal maximo) {
        if (valor == null || maximo == null || maximo.signum() <= 0) {
            return 0;
        }
        double p = valor.doubleValue() / maximo.doubleValue();
        return Math.max(0, Math.min(1, p));
    }

    /** Porcentaje (0–100, escala 2) de {@code parte} sobre {@code total}; 0 si el total es 0. */
    static BigDecimal porcentaje(BigDecimal parte, BigDecimal total) {
        if (parte == null || total == null || total.signum() == 0) {
            return BigDecimal.ZERO.setScale(2);
        }
        return parte.multiply(BigDecimal.valueOf(100)).divide(total, 2, RoundingMode.HALF_UP);
    }

    /** "45 %", "12.5 %": un decimal solo si hace falta. */
    static String textoPorcentaje(BigDecimal porcentaje) {
        BigDecimal p = (porcentaje == null ? BigDecimal.ZERO : porcentaje).setScale(1, RoundingMode.HALF_UP);
        return p.stripTrailingZeros().toPlainString() + " %";
    }

    static BigDecimal suma(List<BigDecimal> valores) {
        BigDecimal t = BigDecimal.ZERO;
        for (BigDecimal v : valores) {
            if (v != null) {
                t = t.add(v);
            }
        }
        return t;
    }

    /** "3 compras" / "1 compra". */
    static String contar(long n, String singular, String plural) {
        return n + " " + (n == 1 ? singular : plural);
    }
}
