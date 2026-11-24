package com.domina.erp.ui.galeria;

import com.domina.erp.ui.componentes.exportacion.BotonExportar;
import com.domina.erp.ui.infra.exportacion.ColumnaReporte;
import com.domina.erp.ui.infra.exportacion.DocumentoReporte;
import com.domina.erp.ui.infra.exportacion.FiltroReporte;
import com.domina.erp.ui.infra.exportacion.KpiReporte;
import com.domina.erp.ui.infra.exportacion.KpisReporte;
import com.domina.erp.ui.infra.exportacion.SeccionReporte;
import com.domina.erp.ui.infra.exportacion.TablaReporte;
import com.domina.erp.ui.infra.exportacion.TipoColumna;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** Sección "Exportación" de la Galería: BotonExportar con un reporte de ventas ficticio. */
public final class SeccionExportacion {

    private static final String NEGOCIO = "Domina Café de Especialidad";

    private SeccionExportacion() {
    }

    /** Reporte de ventas ficticio de noviembre de 2026 (30 días, 6 productos). */
    public static DocumentoReporte ejemplo(int dias) {
        List<List<Object>> porDia = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;
        BigDecimal costo = BigDecimal.ZERO;
        int ventas = 0;
        for (int d = 1; d <= dias; d++) {
            int n = 12 + (d * 7) % 19;
            BigDecimal importe = new BigDecimal(n * 23 + (d * 37) % 90).add(new BigDecimal("0.50"));
            BigDecimal c = importe.multiply(new BigDecimal("0.38")).setScale(2, java.math.RoundingMode.HALF_UP);
            BigDecimal g = importe.subtract(c);
            porDia.add(List.of(LocalDate.of(2026, 11, Math.min(d, 30)), n, importe, c, g));
            total = total.add(importe);
            costo = costo.add(c);
            ventas += n;
        }
        List<Object> totalesDia = List.of("Total", ventas, total, costo, total.subtract(costo));
        TablaReporte tablaDias = new TablaReporte("Ventas por día", List.of(ColumnaReporte.fecha("Fecha"),
                ColumnaReporte.numero("N.º de ventas"), ColumnaReporte.moneda("Total (S/)"),
                ColumnaReporte.moneda("Costo (S/)"), ColumnaReporte.moneda("Ganancia (S/)")), porDia, totalesDia);

        String[] nombres = {"Capuccino - Grande", "Café americano", "Frappé de caramelo", "Brownie con helado",
                "Tostada de palta y huevo; con \"salsa\"", "Té chai latte"};
        List<List<Object>> top = new ArrayList<>();
        for (int i = 0; i < nombres.length; i++) {
            int cant = 420 - i * 55;
            BigDecimal precio = new BigDecimal(9 + i).add(new BigDecimal("0.50"));
            BigDecimal imp = precio.multiply(new BigDecimal(cant));
            top.add(List.of(nombres[i], cant, imp, imp.multiply(new BigDecimal("0.62")), new BigDecimal(62 - i)));
        }
        TablaReporte tablaTop = new TablaReporte("Top productos", List.of(ColumnaReporte.texto("Producto"),
                ColumnaReporte.numero("Cantidad"), ColumnaReporte.moneda("Importe (S/)"),
                ColumnaReporte.moneda("Ganancia (S/)"), ColumnaReporte.porcentaje("Margen")), top);

        KpisReporte kpis = new KpisReporte("Resumen", List.of(
                new KpiReporte("Total vendido", total, TipoColumna.MONEDA),
                new KpiReporte("N.º de ventas", ventas, TipoColumna.NUMERO),
                new KpiReporte("Ticket promedio", total.divide(new BigDecimal(ventas), 2, java.math.RoundingMode.HALF_UP),
                        TipoColumna.MONEDA),
                new KpiReporte("Costo", costo, TipoColumna.MONEDA),
                new KpiReporte("Ganancia", total.subtract(costo), TipoColumna.MONEDA),
                new KpiReporte("Margen", new BigDecimal("62.00"), TipoColumna.PORCENTAJE)));
        return new DocumentoReporte("reporte-ventas-2026-11", "Reporte de ventas", "01/11/2026 al 30/11/2026",
                List.of(new FiltroReporte("Caja", "Todas"), new FiltroReporte("Medio de pago", "Todos")),
                LocalDateTime.of(2026, 11, 30, 21, 5), "Administrador",
                List.<SeccionReporte>of(kpis, tablaDias, tablaTop));
    }

    static SeccionGaleria crear() {
        return SeccionGaleria.nueva("exportacion", "Exportación",
                        "BotonExportar: menú CSV / PDF para cualquier DocumentoReporte (KPIs y tablas). "
                                + "CSV con ; y BOM UTF-8; PDF A4 con PDFBox. Elige destino con DialogosArchivo.")
                .fila("BotonExportar", new BotonExportar(() -> ejemplo(30), "reporte-ventas-2026-11", NEGOCIO));
    }
}
