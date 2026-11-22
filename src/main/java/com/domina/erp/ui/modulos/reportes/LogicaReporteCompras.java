package com.domina.erp.ui.modulos.reportes;

import com.domina.erp.reportes.dto.ReporteComprasResponse;
import com.domina.erp.reportes.dto.ReporteComprasResponse.Compra;
import com.domina.erp.reportes.dto.ReporteComprasResponse.Dia;
import com.domina.erp.reportes.dto.ReporteComprasResponse.InsumoComprado;
import com.domina.erp.reportes.dto.ReporteComprasResponse.Proveedor;
import com.domina.erp.ui.componentes.basicos.Estados;
import com.domina.erp.ui.infra.exportacion.ColumnaReporte;
import com.domina.erp.ui.infra.exportacion.DocumentoReporte;
import com.domina.erp.ui.infra.exportacion.KpiReporte;
import com.domina.erp.ui.infra.exportacion.KpisReporte;
import com.domina.erp.ui.infra.exportacion.SeccionReporte;
import com.domina.erp.ui.infra.exportacion.TablaReporte;
import com.domina.erp.ui.infra.exportacion.TipoColumna;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Reglas puras del Reporte de Compras: textos, series del gráfico y {@link DocumentoReporte}. */
final class LogicaReporteCompras {

    static final String TITULO = "Reporte de compras";
    private static final String BASE_ARCHIVO = "reporte-compras";

    private LogicaReporteCompras() {
    }

    /** Serie del gráfico de compras por día: etiqueta → total (mantiene el orden). */
    static Map<String, Number> serieDias(List<Dia> dias) {
        List<String> etiquetas = LogicaReportes.etiquetasDias(dias.stream().map(Dia::fecha).toList());
        Map<String, Number> serie = new LinkedHashMap<>();
        for (int i = 0; i < dias.size(); i++) {
            serie.put(etiquetas.get(i), dias.get(i).total());
        }
        return serie;
    }

    /** ¿Hubo alguna compra en el periodo? (el gráfico solo se muestra si sí). */
    static boolean hayCompras(ReporteComprasResponse r) {
        return r.kpis().cantidad() > 0;
    }

    /** Total del proveedor con más compras: base de las barras de proporción. */
    static BigDecimal maximo(List<Proveedor> proveedores) {
        return proveedores.stream().map(Proveedor::total).max(BigDecimal::compareTo).orElse(BigDecimal.ZERO);
    }

    /** "Factura F001-123" / "Sin comprobante". */
    static String comprobante(Compra c) {
        String tipo = c.tipoComprobante() == null ? null : Estados.texto(c.tipoComprobante());
        String numero = c.numeroComprobante();
        boolean haySerie = numero != null && !numero.isBlank();
        if (tipo == null) {
            return haySerie ? numero : "Sin comprobante";
        }
        return haySerie ? tipo + " " + numero : tipo;
    }

    static DocumentoReporte documento(ReporteComprasResponse r, String usuario, LocalDateTime ahora) {
        BigDecimal total = r.kpis().total();
        List<SeccionReporte> secciones = new ArrayList<>();
        secciones.add(new KpisReporte("Resumen", List.of(
                new KpiReporte("Total comprado (S/)", total, TipoColumna.MONEDA),
                new KpiReporte("N.º de compras", r.kpis().cantidad(), TipoColumna.NUMERO),
                new KpiReporte("Proveedores", r.kpis().proveedores(), TipoColumna.NUMERO))));

        List<List<Object>> dias = new ArrayList<>();
        long compras = 0;
        for (Dia d : r.porDia()) {
            dias.add(Arrays.asList(d.fecha(), d.cantidad(), d.total()));
            compras += d.cantidad();
        }
        secciones.add(new TablaReporte("Compras por día", List.of(ColumnaReporte.fecha("Fecha"),
                ColumnaReporte.numero("N.º de compras"), ColumnaReporte.moneda("Total (S/)")), dias,
                Arrays.asList("Total", compras, total)));

        if (!r.porProveedor().isEmpty()) {
            List<List<Object>> prov = new ArrayList<>();
            for (Proveedor p : r.porProveedor()) {
                prov.add(Arrays.asList(p.proveedor(), p.cantidad(), p.total(),
                        LogicaReportes.porcentaje(p.total(), total)));
            }
            secciones.add(new TablaReporte("Compras por proveedor", List.of(ColumnaReporte.texto("Proveedor"),
                    ColumnaReporte.numero("N.º de compras"), ColumnaReporte.moneda("Total (S/)"),
                    ColumnaReporte.porcentaje("% del total")), prov));
        }
        if (!r.insumosMasComprados().isEmpty()) {
            List<List<Object>> ins = new ArrayList<>();
            for (InsumoComprado i : r.insumosMasComprados()) {
                ins.add(Arrays.asList(i.insumo(), i.cantidad(), i.unidad(), i.importe()));
            }
            secciones.add(new TablaReporte("Insumos más comprados", List.of(ColumnaReporte.texto("Insumo"),
                    ColumnaReporte.numero("Cantidad"), ColumnaReporte.texto("Unidad"),
                    ColumnaReporte.moneda("Importe (S/)")), ins));
        }
        if (!r.compras().isEmpty()) {
            List<List<Object>> lista = new ArrayList<>();
            for (Compra c : r.compras()) {
                lista.add(Arrays.asList(c.fecha(), c.proveedor(), comprobante(c), c.total()));
            }
            secciones.add(new TablaReporte("Compras del periodo", List.of(ColumnaReporte.fecha("Fecha"),
                    ColumnaReporte.texto("Proveedor"), ColumnaReporte.texto("Comprobante"),
                    ColumnaReporte.moneda("Total (S/)")), lista, Arrays.asList("Total", null, null, total)));
        }
        return new DocumentoReporte(LogicaReportes.nombreArchivo(BASE_ARCHIVO, r.desde(), r.hasta()), TITULO,
                LogicaReportes.periodo(r.desde(), r.hasta()), List.of(), ahora, usuario, secciones);
    }
}
