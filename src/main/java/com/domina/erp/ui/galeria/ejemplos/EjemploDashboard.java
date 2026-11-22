package com.domina.erp.ui.galeria.ejemplos;

import com.domina.erp.ui.componentes.basicos.Tono;
import com.domina.erp.ui.componentes.bloques.TarjetaKpi;
import com.domina.erp.ui.componentes.entradas.RangoFechas;
import com.domina.erp.ui.comun.menu.PaginaMenu;
import com.domina.erp.ui.infra.Formato;
import com.domina.erp.ui.infra.Tareas;
import com.domina.erp.ui.plantillas.Graficos;
import com.domina.erp.ui.plantillas.PantallaDashboard;
import com.domina.erp.ui.tema.Iconos;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.PieChart;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.TextStyle;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.function.Function;

/** {@code PantallaDashboard} con rango de fechas, KPIs y los tres gráficos (datos ficticios). */
public class EjemploDashboard extends PantallaDashboard {

    private static final Function<Number, String> SOLES = n -> Formato.moneda(new BigDecimal(n.toString()));

    private TarjetaKpi ventas;
    private TarjetaKpi ticket;
    private TarjetaKpi bajoStock;
    private LineChart<String, Number> porDia;
    private BarChart<String, Number> porCategoria;
    private PieChart porMedio;

    private record Resumen(Map<String, Number> dias, Map<String, Number> categorias, Map<String, Number> anteriores,
                           Map<String, Number> medios, long tickets, long bajo) { }

    @Override public PaginaMenu pagina() { return PaginaMenu.REPORTE_VENTAS; }

    @Override protected RangoFechas.Atajo rangoInicial() { return RangoFechas.Atajo.ULTIMOS_7_DIAS; }

    @Override
    protected void armar() {
        ventas = kpi("Ventas", Iconos.POS, Tono.PRIMARIO);
        ticket = kpi("Ticket promedio", Iconos.HISTORIAL, Tono.INFO);
        bajoStock = kpi("Insumos bajo stock", Iconos.ALERTA, Tono.ADVERTENCIA);
        kpi("Caja", Iconos.CAJA, Tono.EXITO).setTexto("Abierta");
        porDia = Graficos.lineas(SOLES);
        porCategoria = Graficos.barras(SOLES);
        porMedio = Graficos.torta(SOLES, Map.of());
        tarjetaAncha("Ventas por día", porDia);
        tarjeta("Ventas por medio de pago", porMedio);
        tarjeta("Ventas por categoría", porCategoria);
    }

    @Override
    protected void cargar(RangoFechas.Rango r) {
        tarea(Tareas.ejecutar(() -> generar(r), res -> {
            double total = res.dias().values().stream().mapToDouble(Number::doubleValue).sum();
            ventas.setValor(BigDecimal.valueOf(total), Formato::moneda);
            ticket.setValor(BigDecimal.valueOf(total / res.tickets()), Formato::moneda);
            bajoStock.setValor(res.bajo());
            Graficos.datos(porDia, Graficos.serie("Ventas", res.dias()));
            Graficos.datos(porCategoria, Graficos.serie("Este periodo", res.categorias()),
                    Graficos.serie("Periodo anterior", res.anteriores()));
            Graficos.datos(porMedio, res.medios());
        }));
    }

    /** Hace de Controller: datos ficticios estables para cada rango. */
    private static Resumen generar(RangoFechas.Rango r) {
        LocalDate desde = r == null ? LocalDate.now().minusDays(6) : r.desde();
        LocalDate hasta = r == null ? LocalDate.now() : r.hasta();
        Random azar = new Random(desde.toEpochDay() * 31 + hasta.toEpochDay());
        Map<String, Number> dias = new LinkedHashMap<>();
        for (LocalDate d = desde; !d.isAfter(hasta); d = d.plusDays(1)) {
            dias.put(d.getDayOfWeek().getDisplayName(TextStyle.SHORT, Locale.of("es")) + " " + d.getDayOfMonth(),
                    400 + azar.nextInt(900));
        }
        Map<String, Number> cat = new LinkedHashMap<>();
        Map<String, Number> antes = new LinkedHashMap<>();
        for (String c : new String[]{"Calientes", "Frías", "Postres", "Sándwiches"}) {
            cat.put(c, 300 + azar.nextInt(1500));
            antes.put(c, 300 + azar.nextInt(1500));
        }
        Map<String, Number> medios = new LinkedHashMap<>();
        medios.put("Efectivo", 40 + azar.nextInt(30));
        medios.put("Tarjeta", 20 + azar.nextInt(30));
        medios.put("Yape / Plin", 15 + azar.nextInt(25));
        return new Resumen(dias, cat, antes, medios, 30L * dias.size(), azar.nextInt(6));
    }
}
