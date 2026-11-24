package com.domina.erp.ui.modulos.reportes;

import com.domina.erp.reportes.dto.ReporteVentasResponse;
import com.domina.erp.reportes.dto.ReporteVentasResponse.Caja;
import com.domina.erp.reportes.dto.ReporteVentasResponse.Cajero;
import com.domina.erp.reportes.dto.ReporteVentasResponse.Categoria;
import com.domina.erp.reportes.dto.ReporteVentasResponse.Dia;
import com.domina.erp.reportes.dto.ReporteVentasResponse.Hora;
import com.domina.erp.reportes.dto.ReporteVentasResponse.Kpis;
import com.domina.erp.reportes.dto.ReporteVentasResponse.MedioPago;
import com.domina.erp.reportes.dto.ReporteVentasResponse.Producto;
import com.domina.erp.reportes.dto.ReporteVentasResponse.Sesion;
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

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

/**
 * Reglas puras del Reporte de Ventas (sin JavaFX): top de productos, horas punta, rango de horas
 * del gráfico, textos de ganancia/diferencia y el {@link DocumentoReporte} para exportar.
 *
 * <ul>
 *   <li><b>Horas punta</b>: las {@value #HORAS_PUNTA} horas con mayor total (desempate: la más
 *       temprana), solo entre las que tuvieron ventas.</li>
 *   <li><b>Horas visibles</b>: el gráfico y la exportación muestran desde la primera hasta la última
 *       hora con ventas (las madrugadas sin ventas no ocupan espacio); sin ventas, ninguna.</li>
 *   <li><b>Diferencia de caja</b>: verde si cuadra, ámbar si sobra, rojo si falta; neutra si la
 *       sesión sigue abierta (sin contado).</li>
 * </ul>
 */
final class LogicaReporteVentas {

    static final String TITULO = "Reporte de ventas";
    static final String NOTA_ESTIMADA = "Incluye ventas antiguas con costo estimado";
    static final int TOP_PRODUCTOS = 10;
    static final int HORAS_PUNTA = 3;
    private static final String BASE_ARCHIVO = "reporte-ventas";

    private LogicaReporteVentas() {
    }

    static boolean hayVentas(ReporteVentasResponse r) {
        return r != null && r.kpis().cantidadVentas() > 0;
    }

    /** Los primeros {@value #TOP_PRODUCTOS} (el backend ya los ordena de más a menos unidades). */
    static List<Producto> top(List<Producto> productos) {
        return productos.size() <= TOP_PRODUCTOS ? productos : productos.subList(0, TOP_PRODUCTOS);
    }

    /** "Capuchino · Grande"; sin variante (o igual al producto), solo el producto. */
    static String nombreProducto(Producto p) {
        String v = p.variante();
        if (v == null || v.isBlank() || v.equalsIgnoreCase(p.producto())) {
            return p.producto();
        }
        return p.producto() + " · " + v;
    }

    // ===== Horas =====

    /** Horas punta: las de mayor total con ventas (máximo {@value #HORAS_PUNTA}). */
    static Set<Integer> horasPunta(List<Hora> horas) {
        return horas.stream()
                .filter(h -> h.cantidad() > 0 && h.total() != null && h.total().signum() > 0)
                .sorted(Comparator.comparing(Hora::total).reversed().thenComparingInt(Hora::hora))
                .limit(HORAS_PUNTA)
                .map(Hora::hora)
                .collect(Collectors.toCollection(TreeSet::new));
    }

    /** De la primera a la última hora con ventas (vacía si no hubo ninguna). */
    static List<Hora> horasVisibles(List<Hora> horas) {
        int primera = -1;
        int ultima = -1;
        for (int i = 0; i < horas.size(); i++) {
            if (horas.get(i).cantidad() > 0) {
                if (primera < 0) {
                    primera = i;
                }
                ultima = i;
            }
        }
        return primera < 0 ? List.of() : horas.subList(primera, ultima + 1);
    }

    /** Etiqueta del eje: "8 h", "13 h". */
    static String etiquetaHora(int hora) {
        return hora + " h";
    }

    /** "13:00–13:59". */
    static String franjaHora(int hora) {
        return String.format("%02d:00–%02d:59", hora, hora);
    }

    /** Serie del gráfico por hora: "13" → total (horas visibles, en orden; el eje no cabe "13 h"). */
    static Map<String, Number> serieHoras(List<Hora> horas) {
        Map<String, Number> serie = new LinkedHashMap<>();
        for (Hora h : horasVisibles(horas)) {
            serie.put(String.valueOf(h.hora()), h.total());
        }
        return serie;
    }

    /** "Horas punta: 13 h, 19 h y 20 h" ("" si no hubo ventas). */
    static String textoHorasPunta(Set<Integer> punta) {
        if (punta.isEmpty()) {
            return "";
        }
        List<String> t = punta.stream().map(LogicaReporteVentas::etiquetaHora).toList();
        String lista = t.size() == 1 ? t.get(0)
                : String.join(", ", t.subList(0, t.size() - 1)) + " y " + t.get(t.size() - 1);
        return (t.size() == 1 ? "Hora punta: " : "Horas punta: ") + lista;
    }

    // ===== Series =====

    /** Serie del gráfico por día: etiqueta → total (todos los días del periodo). */
    static Map<String, Number> serieDias(List<Dia> dias) {
        List<String> etiquetas = LogicaReportes.etiquetasDias(dias.stream().map(Dia::fecha).toList());
        Map<String, Number> serie = new LinkedHashMap<>();
        for (int i = 0; i < dias.size(); i++) {
            serie.put(etiquetas.get(i), dias.get(i).total());
        }
        return serie;
    }

    /** Medio → total cobrado (sin los medios en 0). */
    static Map<String, Number> serieMedios(List<MedioPago> medios) {
        Map<String, Number> serie = new LinkedHashMap<>();
        for (MedioPago m : medios) {
            if (m.total() != null && m.total().signum() > 0) {
                serie.merge(m.medio(), m.total(), (a, b) -> ((BigDecimal) a).add((BigDecimal) b));
            }
        }
        return serie;
    }

    // ===== Textos =====

    /** "S/ 12.50" o "~ S/ 12.50" si el costo es estimado. */
    static String textoGanancia(BigDecimal ganancia, boolean estimada) {
        String s = Formato.moneda(ganancia);
        return estimada ? "~ " + s : s;
    }

    /** "32.5 %" (un decimal). */
    static String textoMargen(BigDecimal margenPct) {
        BigDecimal m = margenPct == null ? BigDecimal.ZERO : margenPct;
        return m.setScale(1, RoundingMode.HALF_UP).toPlainString() + " %";
    }

    /** Tono de la ganancia: rojo si es pérdida, verde si no. */
    static Tono tonoGanancia(BigDecimal ganancia) {
        return ganancia != null && ganancia.signum() < 0 ? Tono.PELIGRO : Tono.EXITO;
    }

    /** Verde si cuadra, ámbar si sobra, rojo si falta; neutro si aún no hay diferencia (sesión abierta). */
    static Tono tonoDiferencia(BigDecimal diferencia) {
        if (diferencia == null) {
            return Tono.NEUTRO;
        }
        int c = diferencia.signum();
        return c == 0 ? Tono.EXITO : c > 0 ? Tono.ADVERTENCIA : Tono.PELIGRO;
    }

    /** "Cuadra", "Sobra S/ 5.00", "Falta S/ 5.00" o "—" si no hay diferencia. */
    static String textoDiferencia(BigDecimal diferencia) {
        if (diferencia == null) {
            return "—";
        }
        int c = diferencia.signum();
        if (c == 0) {
            return "Cuadra";
        }
        return (c > 0 ? "Sobra " : "Falta ") + Formato.moneda(diferencia.abs());
    }

    /** Clase de texto según el tono de la diferencia. */
    static String claseTexto(Tono tono) {
        return switch (tono) {
            case EXITO -> "texto-exito";
            case PELIGRO -> "texto-peligro";
            case ADVERTENCIA -> "texto-advertencia";
            default -> "texto-muted";
        };
    }

    /** "S/ 12.50" o "—" (montos de una sesión abierta). */
    static String montoOGuion(BigDecimal monto) {
        return monto == null ? "—" : Formato.moneda(monto);
    }

    static boolean hayEstimadas(List<Producto> productos) {
        return productos.stream().anyMatch(Producto::estimada);
    }

    // ===== Exportación =====

    /**
     * Documento para exportar: KPIs y todas las tablas (ventas por día, medios, horas, productos
     * —todos, no solo el top—, categorías, cajeros, cajas y sesiones).
     *
     * @param caja nombre de la caja filtrada ({@code null} = todas)
     */
    static DocumentoReporte documento(ReporteVentasResponse r, String caja, String usuario, LocalDateTime ahora) {
        Kpis k = r.kpis();
        List<SeccionReporte> s = new ArrayList<>();
        s.add(new KpisReporte("Resumen", List.of(
                new KpiReporte("Total vendido (S/)", k.total(), TipoColumna.MONEDA),
                new KpiReporte("N.º de ventas", k.cantidadVentas(), TipoColumna.NUMERO),
                new KpiReporte("Ticket promedio (S/)", k.ticketPromedio(), TipoColumna.MONEDA),
                new KpiReporte("Unidades vendidas", k.unidades(), TipoColumna.NUMERO),
                new KpiReporte("Costo (S/)", k.costo(), TipoColumna.MONEDA),
                new KpiReporte(k.gananciaEstimada() ? "Ganancia (S/, estimada)" : "Ganancia (S/)", k.ganancia(),
                        TipoColumna.MONEDA),
                new KpiReporte("Margen", k.margenPct(), TipoColumna.PORCENTAJE))));

        List<List<Object>> dias = new ArrayList<>();
        for (Dia d : r.porDia()) {
            dias.add(Arrays.asList(d.fecha(), d.cantidad(), d.total()));
        }
        s.add(new TablaReporte("Ventas por día", List.of(ColumnaReporte.fecha("Fecha"),
                ColumnaReporte.numero("N.º de ventas"), ColumnaReporte.moneda("Total (S/)")), dias,
                Arrays.asList("Total", k.cantidadVentas(), k.total())));

        if (!r.porMedioPago().isEmpty()) {
            BigDecimal totalMedios = LogicaReportes.suma(r.porMedioPago().stream().map(MedioPago::total).toList());
            List<List<Object>> filas = new ArrayList<>();
            for (MedioPago m : r.porMedioPago()) {
                filas.add(Arrays.asList(m.medio(), m.cantidad(), m.total(),
                        LogicaReportes.porcentaje(m.total(), totalMedios)));
            }
            s.add(new TablaReporte("Ventas por medio de pago", List.of(ColumnaReporte.texto("Medio de pago"),
                    ColumnaReporte.numero("N.º de ventas"), ColumnaReporte.moneda("Total (S/)"),
                    ColumnaReporte.porcentaje("% del total")), filas,
                    Arrays.asList("Total", null, totalMedios, null)));
        }

        List<Hora> horas = horasVisibles(r.porHora());
        if (!horas.isEmpty()) {
            Set<Integer> punta = horasPunta(r.porHora());
            List<List<Object>> filas = new ArrayList<>();
            for (Hora h : horas) {
                filas.add(Arrays.asList(franjaHora(h.hora()), h.cantidad(), h.total(),
                        punta.contains(h.hora()) ? "Sí" : ""));
            }
            s.add(new TablaReporte("Ventas por hora del día", List.of(ColumnaReporte.texto("Hora"),
                    ColumnaReporte.numero("N.º de ventas"), ColumnaReporte.moneda("Total (S/)"),
                    ColumnaReporte.texto("Hora punta")), filas));
        }

        if (!r.topProductos().isEmpty()) {
            List<List<Object>> filas = new ArrayList<>();
            for (Producto p : r.topProductos()) {
                filas.add(Arrays.asList(nombreProducto(p), p.categoria(), p.unidades(), p.importe(), p.costo(),
                        p.ganancia(), p.estimada() ? "Estimada" : ""));
            }
            s.add(new TablaReporte("Productos vendidos", List.of(ColumnaReporte.texto("Producto"),
                    ColumnaReporte.texto("Categoría"), ColumnaReporte.numero("Unidades"),
                    ColumnaReporte.moneda("Importe (S/)"), ColumnaReporte.moneda("Costo (S/)"),
                    ColumnaReporte.moneda("Ganancia (S/)"), ColumnaReporte.texto("Costo")), filas,
                    Arrays.asList("Total", null, k.unidades(), k.total(), k.costo(), k.ganancia(), null)));
        }

        if (!r.porCategoria().isEmpty()) {
            List<List<Object>> filas = new ArrayList<>();
            for (Categoria c : r.porCategoria()) {
                filas.add(Arrays.asList(c.categoria(), c.unidades(), c.importe(), c.ganancia(),
                        c.estimada() ? "Estimada" : ""));
            }
            s.add(new TablaReporte("Ventas por categoría", List.of(ColumnaReporte.texto("Categoría"),
                    ColumnaReporte.numero("Unidades"), ColumnaReporte.moneda("Importe (S/)"),
                    ColumnaReporte.moneda("Ganancia (S/)"), ColumnaReporte.texto("Costo")), filas));
        }

        if (!r.porCajero().isEmpty()) {
            List<List<Object>> filas = new ArrayList<>();
            for (Cajero c : r.porCajero()) {
                filas.add(Arrays.asList(c.cajero(), c.cantidad(), c.total(), c.ticketPromedio()));
            }
            s.add(new TablaReporte("Ventas por cajero", List.of(ColumnaReporte.texto("Cajero"),
                    ColumnaReporte.numero("N.º de ventas"), ColumnaReporte.moneda("Total (S/)"),
                    ColumnaReporte.moneda("Ticket promedio (S/)")), filas));
        }

        if (!r.porCaja().isEmpty()) {
            List<List<Object>> filas = new ArrayList<>();
            for (Caja c : r.porCaja()) {
                filas.add(Arrays.asList(c.caja(), c.cantidad(), c.total(),
                        LogicaReportes.porcentaje(c.total(), k.total())));
            }
            s.add(new TablaReporte("Ventas por caja", List.of(ColumnaReporte.texto("Caja"),
                    ColumnaReporte.numero("N.º de ventas"), ColumnaReporte.moneda("Total (S/)"),
                    ColumnaReporte.porcentaje("% del total")), filas));
        }

        if (!r.sesionesCaja().isEmpty()) {
            List<List<Object>> filas = new ArrayList<>();
            for (Sesion x : r.sesionesCaja()) {
                filas.add(Arrays.asList(x.caja(), Formato.fechaHora(x.apertura()), x.usuarioApertura(),
                        x.cierre() == null ? "En curso" : Formato.fechaHora(x.cierre()), x.usuarioCierre(),
                        x.montoInicial(), x.esperado(), x.contado(), x.diferencia(),
                        x.estado() == null ? null : Estados.texto(x.estado())));
            }
            s.add(new TablaReporte("Sesiones de caja", List.of(ColumnaReporte.texto("Caja"),
                    ColumnaReporte.texto("Apertura"), ColumnaReporte.texto("Abrió"),
                    ColumnaReporte.texto("Cierre"), ColumnaReporte.texto("Cerró"),
                    ColumnaReporte.moneda("Inicial (S/)"), ColumnaReporte.moneda("Esperado (S/)"),
                    ColumnaReporte.moneda("Contado (S/)"), ColumnaReporte.moneda("Diferencia (S/)"),
                    ColumnaReporte.texto("Estado")), filas));
        }

        List<FiltroReporte> filtros = new ArrayList<>();
        filtros.add(new FiltroReporte("Caja", caja == null || caja.isBlank() ? "Todas" : caja));
        return new DocumentoReporte(LogicaReportes.nombreArchivo(BASE_ARCHIVO, r.desde(), r.hasta()), TITULO,
                LogicaReportes.periodo(r.desde(), r.hasta()), filtros, ahora, usuario, s);
    }

    /** Nombre sugerido del archivo antes de tener datos (o con los del último reporte). */
    static String nombreArchivo(ReporteVentasResponse r) {
        return r == null ? BASE_ARCHIVO : LogicaReportes.nombreArchivo(BASE_ARCHIVO, r.desde(), r.hasta());
    }
}
