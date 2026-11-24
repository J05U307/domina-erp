package com.domina.erp.ui.modulos.reportes;

import com.domina.erp.caja.entity.EstadoSesionCaja;
import com.domina.erp.configuracion.entity.TipoMedioPago;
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
import com.domina.erp.ui.componentes.basicos.Tono;
import com.domina.erp.ui.infra.exportacion.DocumentoReporte;
import com.domina.erp.ui.infra.exportacion.KpisReporte;
import com.domina.erp.ui.infra.exportacion.SeccionReporte;
import com.domina.erp.ui.infra.exportacion.TablaReporte;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class LogicaReporteVentasTest {

    private static final LocalDate DESDE = LocalDate.of(2026, 11, 1);
    private static final LocalDate HASTA = LocalDate.of(2026, 11, 3);

    private static BigDecimal d(String v) {
        return new BigDecimal(v);
    }

    private static List<Hora> horas(Map<Integer, String> totales) {
        List<Hora> h = new ArrayList<>();
        for (int i = 0; i < 24; i++) {
            String t = totales.get(i);
            h.add(new Hora(i, t == null ? d("0.00") : d(t), t == null ? 0 : 1));
        }
        return h;
    }

    private static Producto producto(String nombre, String variante, boolean estimada) {
        return new Producto(1L, nombre, variante, "Calientes", d("2"), d("20.00"), d("8.00"), d("12.00"), estimada);
    }

    private static ReporteVentasResponse reporte(boolean conVentas) {
        Kpis k = conVentas
                ? new Kpis(d("100.00"), 4, d("25.00"), d("6"), d("40.00"), d("60.00"), d("60.00"), true)
                : new Kpis(d("0.00"), 0, d("0.00"), d("0"), d("0.00"), d("0.00"), d("0.00"), false);
        List<Dia> dias = List.of(new Dia(DESDE, conVentas ? d("60.00") : d("0.00"), conVentas ? 2 : 0),
                new Dia(DESDE.plusDays(1), d("0.00"), 0),
                new Dia(HASTA, conVentas ? d("40.00") : d("0.00"), conVentas ? 2 : 0));
        if (!conVentas) {
            return new ReporteVentasResponse(DESDE, HASTA, k, dias, List.of(), List.of(), List.of(), List.of(),
                    List.of(), horas(Map.of()), List.of());
        }
        return new ReporteVentasResponse(DESDE, HASTA, k, dias,
                List.of(new MedioPago("Efectivo", TipoMedioPago.EFECTIVO, d("70.00"), 3),
                        new MedioPago("Yape", TipoMedioPago.DIGITAL, d("30.00"), 1)),
                List.of(producto("Capuchino", "Grande", true), producto("Latte", null, false)),
                List.of(new Categoria("Calientes", d("6"), d("100.00"), d("60.00"), true)),
                List.of(new Cajero(2L, "Ana Ruiz", d("100.00"), 4, d("25.00"))),
                List.of(new Caja(1L, "Caja 1", d("100.00"), 4)),
                horas(Map.of(9, "10.00", 13, "50.00", 19, "40.00")),
                List.of(new Sesion(5L, "Caja 1", LocalDateTime.of(2026, 11, 1, 8, 0), null, "Ana Ruiz", null,
                        d("50.00"), d("120.00"), null, null, EstadoSesionCaja.ABIERTA)));
    }

    @Test
    void topCortaEnDiez() {
        List<Producto> muchos = new ArrayList<>();
        for (int i = 0; i < 14; i++) {
            muchos.add(producto("P" + i, null, false));
        }
        assertEquals(10, LogicaReporteVentas.top(muchos).size());
        assertEquals("P0", LogicaReporteVentas.top(muchos).get(0).producto());
        assertEquals(2, LogicaReporteVentas.top(muchos.subList(0, 2)).size());
    }

    @Test
    void nombreProductoConVariante() {
        assertEquals("Capuchino · Grande", LogicaReporteVentas.nombreProducto(producto("Capuchino", "Grande", false)));
        assertEquals("Latte", LogicaReporteVentas.nombreProducto(producto("Latte", null, false)));
        assertEquals("Latte", LogicaReporteVentas.nombreProducto(producto("Latte", " ", false)));
        assertEquals("Latte", LogicaReporteVentas.nombreProducto(producto("Latte", "latte", false)));
    }

    @Test
    void horasPuntaSonLasTresDeMayorTotalConDesempateTemprano() {
        List<Hora> h = horas(Map.of(8, "10.00", 9, "30.00", 13, "50.00", 19, "30.00", 20, "5.00"));
        assertEquals(Set.of(9, 13, 19), LogicaReporteVentas.horasPunta(h));
        List<Hora> empate = horas(Map.of(10, "30.00", 11, "30.00", 12, "30.00", 15, "30.00"));
        assertEquals(Set.of(10, 11, 12), LogicaReporteVentas.horasPunta(empate));
        assertTrue(LogicaReporteVentas.horasPunta(horas(Map.of())).isEmpty());
        assertEquals(Set.of(7), LogicaReporteVentas.horasPunta(horas(Map.of(7, "4.00"))));
    }

    @Test
    void horasVisiblesVanDeLaPrimeraALaUltimaConVentas() {
        List<Hora> visibles = LogicaReporteVentas.horasVisibles(horas(Map.of(8, "1.00", 21, "2.00")));
        assertEquals(14, visibles.size());
        assertEquals(8, visibles.get(0).hora());
        assertEquals(21, visibles.get(13).hora());
        assertTrue(LogicaReporteVentas.horasVisibles(horas(Map.of())).isEmpty());
        assertEquals(List.of("8", "9"), List.copyOf(LogicaReporteVentas.serieHoras(
                horas(Map.of(8, "1.00", 9, "2.00"))).keySet()));
    }

    @Test
    void textoHorasPunta() {
        assertEquals("Horas punta: 9 h, 13 h y 19 h", LogicaReporteVentas.textoHorasPunta(new java.util.TreeSet<>(Set.of(13, 9, 19))));
        assertEquals("Hora punta: 13 h", LogicaReporteVentas.textoHorasPunta(Set.of(13)));
        assertEquals("Horas punta: 9 h y 13 h", LogicaReporteVentas.textoHorasPunta(new java.util.TreeSet<>(Set.of(13, 9))));
        assertEquals("", LogicaReporteVentas.textoHorasPunta(Set.of()));
        assertEquals("08:00–08:59", LogicaReporteVentas.franjaHora(8));
    }

    @Test
    void diferenciaConColorYTexto() {
        assertEquals(Tono.EXITO, LogicaReporteVentas.tonoDiferencia(d("0.00")));
        assertEquals(Tono.ADVERTENCIA, LogicaReporteVentas.tonoDiferencia(d("5.00")));
        assertEquals(Tono.PELIGRO, LogicaReporteVentas.tonoDiferencia(d("-2.50")));
        assertEquals(Tono.NEUTRO, LogicaReporteVentas.tonoDiferencia(null));
        assertEquals("Cuadra", LogicaReporteVentas.textoDiferencia(d("0.00")));
        assertEquals("Sobra S/ 5.00", LogicaReporteVentas.textoDiferencia(d("5.00")));
        assertEquals("Falta S/ 2.50", LogicaReporteVentas.textoDiferencia(d("-2.50")));
        assertEquals("—", LogicaReporteVentas.textoDiferencia(null));
        assertEquals("texto-advertencia", LogicaReporteVentas.claseTexto(Tono.ADVERTENCIA));
        assertEquals("texto-muted", LogicaReporteVentas.claseTexto(Tono.NEUTRO));
    }

    @Test
    void textosDeGananciaYMargen() {
        assertEquals("~ S/ 12.00", LogicaReporteVentas.textoGanancia(d("12.00"), true));
        assertEquals("S/ 12.00", LogicaReporteVentas.textoGanancia(d("12.00"), false));
        assertEquals("32.5 %", LogicaReporteVentas.textoMargen(d("32.46")));
        assertEquals("0.0 %", LogicaReporteVentas.textoMargen(null));
        assertEquals(Tono.PELIGRO, LogicaReporteVentas.tonoGanancia(d("-1.00")));
        assertEquals(Tono.EXITO, LogicaReporteVentas.tonoGanancia(d("1.00")));
    }

    @Test
    void seriesDeDiasYMedios() {
        ReporteVentasResponse r = reporte(true);
        Map<String, Number> dias = LogicaReporteVentas.serieDias(r.porDia());
        assertEquals(3, dias.size());
        assertEquals(d("60.00"), dias.values().iterator().next());
        Map<String, Number> medios = LogicaReporteVentas.serieMedios(List.of(
                new MedioPago("Efectivo", TipoMedioPago.EFECTIVO, d("70.00"), 3),
                new MedioPago("Tarjeta", TipoMedioPago.TARJETA, d("0.00"), 0)));
        assertEquals(List.of("Efectivo"), List.copyOf(medios.keySet()));
    }

    @Test
    void documentoConKpisYTodasLasTablas() {
        DocumentoReporte doc = LogicaReporteVentas.documento(reporte(true), "Caja 1", "Admin",
                LocalDateTime.of(2026, 11, 3, 18, 0));
        assertEquals("reporte-ventas-20261101-20261103", doc.nombreArchivo());
        assertEquals("Reporte de ventas", doc.titulo());
        assertEquals("01/11/2026 al 03/11/2026", doc.subtitulo());
        assertEquals("Caja 1", doc.filtros().get(0).valor());
        List<String> titulos = doc.secciones().stream().map(SeccionReporte::titulo).toList();
        assertEquals(List.of("Resumen", "Ventas por día", "Ventas por medio de pago", "Ventas por hora del día",
                "Productos vendidos", "Ventas por categoría", "Ventas por cajero", "Ventas por caja",
                "Sesiones de caja"), titulos);
        KpisReporte kpis = (KpisReporte) doc.secciones().get(0);
        assertEquals(7, kpis.kpis().size());
        assertEquals("Ganancia (S/, estimada)", kpis.kpis().get(5).etiqueta());
        TablaReporte horas = (TablaReporte) doc.secciones().get(3);
        assertEquals(11, horas.filas().size());               // de 9 h a 19 h
        assertEquals("Sí", horas.filas().get(4).get(3));       // 13 h es punta
        TablaReporte productos = (TablaReporte) doc.secciones().get(4);
        assertEquals("Capuchino · Grande", productos.filas().get(0).get(0));
        assertEquals("Estimada", productos.filas().get(0).get(6));
        assertEquals("", productos.filas().get(1).get(6));
        TablaReporte sesiones = (TablaReporte) doc.secciones().get(8);
        assertEquals("En curso", sesiones.filas().get(0).get(3));
        assertEquals("Abierta", sesiones.filas().get(0).get(9));
        TablaReporte medios = (TablaReporte) doc.secciones().get(2);
        assertEquals(d("70.00"), medios.filas().get(0).get(3));  // % del total
    }

    @Test
    void documentoSinVentasSoloTraeResumenYDias() {
        DocumentoReporte doc = LogicaReporteVentas.documento(reporte(false), null, null, null);
        assertEquals(List.of("Resumen", "Ventas por día"),
                doc.secciones().stream().map(SeccionReporte::titulo).toList());
        assertEquals("Todas", doc.filtros().get(0).valor());
        assertFalse(LogicaReporteVentas.hayVentas(reporte(false)));
        assertTrue(LogicaReporteVentas.hayVentas(reporte(true)));
        assertEquals("reporte-ventas", LogicaReporteVentas.nombreArchivo(null));
    }

    @Test
    void kpisEnFilasParejas() {
        assertEquals(List.of(4, 3), FilaKpisVentas.filas(7, 1000, 225, 16));   // caben 4
        assertEquals(List.of(4, 3), FilaKpisVentas.filas(7, 1600, 240, 16));   // caben 6 → 2 filas
        assertEquals(List.of(7), FilaKpisVentas.filas(7, 1900, 240, 16));
        assertEquals(List.of(3, 2, 2), FilaKpisVentas.filas(7, 800, 240, 16)); // caben 3
        assertEquals(7, FilaKpisVentas.filas(7, 100, 240, 16).size());
        assertTrue(FilaKpisVentas.filas(0, 1000, 240, 16).isEmpty());
    }
}
