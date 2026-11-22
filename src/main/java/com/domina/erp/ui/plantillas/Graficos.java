package com.domina.erp.ui.plantillas;

import com.domina.erp.ui.componentes.bloques.Tarjeta;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.geometry.Side;
import javafx.scene.Node;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.util.Duration;
import javafx.util.StringConverter;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * Gráficos con el estilo de la app ({@code componentes/graficos.css}): series
 * con {@code -dm-grafico-1..6}, sin bordes duros, leyenda abajo y tooltip con
 * el valor al pasar el mouse. Sin animación de datos (las de JavaFX fallan al
 * reemplazar datos).
 *
 * <pre>{@code
 * LineChart<String, Number> ventas = Graficos.lineas(Formato::moneda,
 *         Graficos.serie("Ventas", Map.of("Lun", 120, "Mar", 90)));
 * Graficos.datos(ventas, Graficos.serie("Ventas", nuevos));     // al recargar
 * PieChart medios = Graficos.torta(v -> v + " ventas", Map.of("Efectivo", 30, "Tarjeta", 12));
 * Tarjeta t = Graficos.tarjeta("Ventas de la semana", ventas);
 * }</pre>
 */
public final class Graficos {

    /** Formato de valores por defecto: número sin decimales innecesarios. */
    public static final Function<Number, String> NUMERO = n -> CalculosDashboard.aDecimal(n)
            .stripTrailingZeros().toPlainString();

    private static final String CLAVE_FORMATO = "dm-grafico.formato";
    private static final double ALTO = 260;

    private Graficos() {
    }

    /** Serie a partir de categoría → valor (en el orden del mapa; usa {@code LinkedHashMap}). */
    public static XYChart.Series<String, Number> serie(String nombre, Map<String, ? extends Number> datos) {
        XYChart.Series<String, Number> s = new XYChart.Series<>();
        s.setName(nombre);
        datos.forEach((k, v) -> s.getData().add(new XYChart.Data<>(k, v)));
        return s;
    }

    @SafeVarargs
    public static LineChart<String, Number> lineas(Function<Number, String> formato,
                                                   XYChart.Series<String, Number>... series) {
        LineChart<String, Number> g = new LineChart<>(new CategoryAxis(), ejeY(formato));
        g.setCreateSymbols(true);
        preparar(g, "dm-grafico--lineas", formato);
        datos(g, series);
        return g;
    }

    @SafeVarargs
    public static BarChart<String, Number> barras(Function<Number, String> formato,
                                                  XYChart.Series<String, Number>... series) {
        BarChart<String, Number> g = new BarChart<>(new CategoryAxis(), ejeY(formato));
        g.setCategoryGap(18);
        g.setBarGap(4);
        preparar(g, "dm-grafico--barras", formato);
        datos(g, series);
        return g;
    }

    public static PieChart torta(Function<Number, String> formato, Map<String, ? extends Number> datos) {
        PieChart g = new PieChart();
        g.setLabelsVisible(false);
        g.setStartAngle(90);
        preparar(g, "dm-grafico--torta", formato);
        datos(g, datos);
        return g;
    }

    /** Reemplaza las series de un gráfico de líneas o barras (e instala los tooltips). */
    @SafeVarargs
    @SuppressWarnings("unchecked")
    public static void datos(XYChart<String, Number> grafico, XYChart.Series<String, Number>... series) {
        grafico.setData(FXCollections.observableArrayList(Arrays.asList(series)));
        grafico.setLegendVisible(series.length > 1);
        Function<Number, String> formato = (Function<Number, String>) grafico.getProperties().get(CLAVE_FORMATO);
        for (XYChart.Series<String, Number> s : series) {
            for (XYChart.Data<String, Number> d : s.getData()) {
                String texto = CalculosDashboard.textoTooltip(series.length > 1 ? s.getName() : null,
                        d.getXValue(), formato.apply(d.getYValue()));
                alTenerNodo(d::getNode, n -> instalarTooltip(n, texto));
            }
        }
    }

    /** Reemplaza los datos de una torta (e instala los tooltips con valor y porcentaje). */
    @SuppressWarnings("unchecked")
    public static void datos(PieChart grafico, Map<String, ? extends Number> datos) {
        List<PieChart.Data> lista = new ArrayList<>();
        double total = 0;
        for (Map.Entry<String, ? extends Number> e : datos.entrySet()) {
            double v = e.getValue() == null ? 0 : e.getValue().doubleValue();
            total += v;
            lista.add(new PieChart.Data(e.getKey(), v));
        }
        grafico.setData(FXCollections.observableArrayList(lista));
        Function<Number, String> formato = (Function<Number, String>) grafico.getProperties().get(CLAVE_FORMATO);
        for (Map.Entry<String, ? extends Number> e : datos.entrySet()) {
            PieChart.Data d = lista.stream().filter(x -> x.getName().equals(e.getKey())).findFirst().orElseThrow();
            String texto = CalculosDashboard.textoTooltip(null, e.getKey(),
                    formato.apply(e.getValue()) + " · " + CalculosDashboard.porcentaje(e.getValue(), total));
            alTenerNodo(d::getNode, n -> instalarTooltip(n, texto));
        }
    }

    /** Tarjeta con título (y subtítulo opcional) para el tablero; el contenido crece. */
    public static Tarjeta tarjeta(String titulo, String subtitulo, Node contenido) {
        Label t = new Label(titulo);
        t.getStyleClass().addAll("texto-subtitulo", "dm-tablero__titulo");
        VBox cabecera = new VBox(2, t);
        if (subtitulo != null && !subtitulo.isBlank()) {
            Label s = new Label(subtitulo);
            s.getStyleClass().addAll("texto-muted", "texto-pequeno");
            cabecera.getChildren().add(s);
        }
        Tarjeta tarjeta = new Tarjeta(cabecera, contenido);
        tarjeta.getStyleClass().add("dm-tablero__tarjeta");
        VBox.setVgrow(contenido, Priority.ALWAYS);
        return tarjeta;
    }

    public static Tarjeta tarjeta(String titulo, Node contenido) {
        return tarjeta(titulo, null, contenido);
    }

    // ===== Interno =====

    private static NumberAxis ejeY(Function<Number, String> formato) {
        NumberAxis y = new NumberAxis();
        y.setForceZeroInRange(true);
        y.setMinorTickVisible(false);
        y.setTickMarkVisible(false);
        y.setTickLabelFormatter(new StringConverter<>() {
            @Override
            public String toString(Number n) {
                return formato.apply(n);
            }

            @Override
            public Number fromString(String s) {
                return null;
            }
        });
        return y;
    }

    private static void preparar(javafx.scene.chart.Chart g, String variante, Function<Number, String> formato) {
        g.getStyleClass().addAll("dm-grafico", variante);
        g.getProperties().put(CLAVE_FORMATO, formato == null ? NUMERO : formato);
        g.setAnimated(false);
        g.setLegendSide(Side.BOTTOM);
        g.setPrefHeight(ALTO);
        g.setMinHeight(200);
        if (g instanceof XYChart<?, ?> xy) {
            xy.setVerticalGridLinesVisible(false);
            xy.setAlternativeRowFillVisible(false);
            xy.getXAxis().setTickMarkVisible(false);
        }
    }

    /** El nodo de un dato se crea al agregarlo al gráfico; por si acaso, se reintenta en el siguiente pulso. */
    private static void alTenerNodo(java.util.function.Supplier<Node> nodo, java.util.function.Consumer<Node> accion) {
        Node n = nodo.get();
        if (n != null) {
            accion.accept(n);
        } else {
            Platform.runLater(() -> {
                Node m = nodo.get();
                if (m != null) {
                    accion.accept(m);
                }
            });
        }
    }

    private static void instalarTooltip(Node nodo, String texto) {
        Tooltip t = new Tooltip(texto);
        t.getStyleClass().add("dm-grafico__tooltip");
        t.setShowDelay(Duration.millis(80));
        t.setHideDelay(Duration.millis(60));
        Tooltip.install(nodo, t);
    }
}
