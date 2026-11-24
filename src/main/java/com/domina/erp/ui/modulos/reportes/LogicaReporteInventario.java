package com.domina.erp.ui.modulos.reportes;

import com.domina.erp.reportes.dto.ReporteInventarioResponse;
import com.domina.erp.reportes.dto.ReporteInventarioResponse.EstadoStock;
import com.domina.erp.reportes.dto.ReporteInventarioResponse.Insumo;
import com.domina.erp.reportes.dto.ReporteInventarioResponse.Movimiento;
import com.domina.erp.ui.componentes.basicos.Estados;
import com.domina.erp.ui.componentes.basicos.Tono;
import com.domina.erp.ui.infra.Formato;
import com.domina.erp.ui.infra.exportacion.ColumnaReporte;
import com.domina.erp.ui.infra.exportacion.DocumentoReporte;
import com.domina.erp.ui.infra.exportacion.FiltroReporte;
import com.domina.erp.ui.infra.exportacion.KpiReporte;
import com.domina.erp.ui.infra.exportacion.KpisReporte;
import com.domina.erp.ui.infra.exportacion.SeccionReporte;
import com.domina.erp.ui.infra.exportacion.TablaReporte;
import com.domina.erp.ui.infra.exportacion.TipoColumna;
import com.domina.erp.ui.tema.Iconos;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** Reglas puras del Reporte de Inventario: filtro, textos, estados y {@link DocumentoReporte}. */
final class LogicaReporteInventario {

    static final String TITULO = "Reporte de inventario";
    private static final String BASE_ARCHIVO = "reporte-inventario";

    private LogicaReporteInventario() {
    }

    /** Con "Solo bajo stock" quedan los insumos BAJO y SIN_STOCK. */
    static List<Insumo> filtrar(List<Insumo> insumos, boolean soloBajoStock) {
        if (!soloBajoStock) {
            return insumos;
        }
        return insumos.stream().filter(i -> i.estado() != EstadoStock.OK).toList();
    }

    /** Texto, tono e ícono del estado de un insumo en el reporte. */
    static Estados.Presentacion presentacion(EstadoStock estado) {
        return switch (estado) {
            case OK -> new Estados.Presentacion("En orden", Tono.EXITO, null);
            case BAJO -> new Estados.Presentacion("Bajo stock", Tono.ADVERTENCIA, Iconos.ALERTA);
            case SIN_STOCK -> new Estados.Presentacion("Sin stock", Tono.PELIGRO, Iconos.ERROR);
        };
    }

    static String textoEstado(EstadoStock estado) {
        return presentacion(estado).texto();
    }

    /** "12 insumos" / "3 de 12 insumos" según el filtro. */
    static String resumenInsumos(int mostrados, int total) {
        return mostrados == total ? LogicaReportes.contar(total, "insumo", "insumos")
                : mostrados + " de " + LogicaReportes.contar(total, "insumo", "insumos");
    }

    /** Valor total (S/) de la lista mostrada. */
    static BigDecimal valorTotal(List<Insumo> insumos) {
        return LogicaReportes.suma(insumos.stream().map(Insumo::valor).toList());
    }

    /** Signo visual del valor de un movimiento: las salidas (merma, ajuste de salida) restan. */
    static boolean esPerdida(Movimiento m) {
        return !m.tipo().esEntrada();
    }

    /** "~ S/ 12.50" cuando el costo es estimado (movimiento anterior al costo guardado). */
    static String textoValor(Movimiento m) {
        String s = Formato.moneda(m.valor());
        return m.estimado() ? "~ " + s : s;
    }

    static boolean hayEstimados(List<Movimiento> movimientos) {
        return movimientos.stream().anyMatch(Movimiento::estimado);
    }

    /** Documento para exportar: KPIs, tabla de insumos, totales del periodo y tabla de mermas y ajustes. */
    static DocumentoReporte documento(ReporteInventarioResponse r, boolean soloBajoStock, String usuario,
                                      LocalDateTime ahora) {
        List<Insumo> insumos = filtrar(r.insumos(), soloBajoStock);
        List<SeccionReporte> secciones = new ArrayList<>();
        secciones.add(new KpisReporte("Resumen", List.of(
                new KpiReporte("Insumos activos", r.kpis().activos(), TipoColumna.NUMERO),
                new KpiReporte("Bajo stock", r.kpis().bajoStock(), TipoColumna.NUMERO),
                new KpiReporte("Sin stock", r.kpis().sinStock(), TipoColumna.NUMERO),
                new KpiReporte("Valor del inventario (S/)", r.kpis().valorInventario(), TipoColumna.MONEDA))));

        List<List<Object>> filas = new ArrayList<>();
        for (Insumo i : insumos) {
            filas.add(java.util.Arrays.asList(i.nombre(), i.unidad(), i.stock(), i.minimo(), i.costoPromedio(),
                    i.valor(), textoEstado(i.estado())));
        }
        secciones.add(new TablaReporte(soloBajoStock ? "Insumos con bajo stock" : "Insumos",
                List.of(ColumnaReporte.texto("Insumo"), ColumnaReporte.texto("Unidad"),
                        ColumnaReporte.numero("Stock"), ColumnaReporte.numero("Mínimo"),
                        ColumnaReporte.moneda("Costo promedio (S/)"), ColumnaReporte.moneda("Valor (S/)"),
                        ColumnaReporte.texto("Estado")),
                filas, java.util.Arrays.asList("Total", null, null, null, null, valorTotal(insumos), null)));

        var t = r.totalesMovimientos();
        secciones.add(new KpisReporte("Mermas y ajustes del periodo", List.of(
                new KpiReporte("Mermas (S/)", t.mermas(), TipoColumna.MONEDA),
                new KpiReporte("Ajustes de entrada (S/)", t.ajustesEntrada(), TipoColumna.MONEDA),
                new KpiReporte("Ajustes de salida (S/)", t.ajustesSalida(), TipoColumna.MONEDA),
                new KpiReporte("Movimientos", t.cantidad(), TipoColumna.NUMERO))));
        if (!r.mermasYAjustes().isEmpty()) {
            List<List<Object>> mov = new ArrayList<>();
            for (Movimiento m : r.mermasYAjustes()) {
                mov.add(java.util.Arrays.asList(m.fecha(), m.insumo(), Estados.texto(m.tipo()), m.cantidad(),
                        m.unidad(), m.valor(), m.motivo(), m.usuario()));
            }
            secciones.add(new TablaReporte("Detalle de mermas y ajustes", List.of(
                    ColumnaReporte.fecha("Fecha"), ColumnaReporte.texto("Insumo"), ColumnaReporte.texto("Tipo"),
                    ColumnaReporte.numero("Cantidad"), ColumnaReporte.texto("Unidad"),
                    ColumnaReporte.moneda("Valor (S/)"), ColumnaReporte.texto("Motivo"),
                    ColumnaReporte.texto("Usuario")), mov));
        }
        List<FiltroReporte> filtros = new ArrayList<>();
        if (soloBajoStock) {
            filtros.add(new FiltroReporte("Insumos", "Solo bajo stock"));
        }
        return new DocumentoReporte(LogicaReportes.nombreArchivo(BASE_ARCHIVO, r.desde(), r.hasta()), TITULO,
                "Mermas y ajustes: " + LogicaReportes.periodo(r.desde(), r.hasta()), filtros, ahora, usuario,
                secciones);
    }
}
