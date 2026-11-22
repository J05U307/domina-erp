package com.domina.erp.ui.plantillas;

import com.domina.erp.ui.componentes.basicos.Tono;
import com.domina.erp.ui.componentes.bloques.EncabezadoPagina;
import com.domina.erp.ui.componentes.bloques.Tarjeta;
import com.domina.erp.ui.componentes.bloques.TarjetaKpi;
import com.domina.erp.ui.componentes.entradas.RangoFechas;
import com.domina.erp.ui.tema.Tokens;
import javafx.scene.Node;
import javafx.scene.layout.VBox;
import org.kordamp.ikonli.Ikon;

/**
 * Tablero (Inicio, Reportes): encabezado con {@link RangoFechas} opcional →
 * fila de {@link TarjetaKpi} → rejilla responsiva de tarjetas con gráficos
 * ({@link Graficos}) o tablas.
 *
 * <p>La subclase arma las piezas en {@link #armar()} con {@link #kpi},
 * {@link #tarjeta} y {@link #tarjetaAncha}, y carga los datos en
 * {@link #cargar(RangoFechas.Rango)}: se llama al construir, al cambiar el
 * rango, con {@code F5} y al volver a la página. Las tareas que lance deben
 * pasar por {@link #tarea} para cancelarse al salir.</p>
 *
 * <pre>{@code
 * public class PantallaInicio extends PantallaDashboard {
 *     private TarjetaKpi ventas;
 *     private LineChart<String, Number> semana;
 *     public PaginaMenu pagina() { return PaginaMenu.REPORTE_VENTAS; }
 *     protected RangoFechas.Atajo rangoInicial() { return RangoFechas.Atajo.ULTIMOS_7_DIAS; }
 *     protected void armar() {
 *         ventas = kpi("Ventas", Iconos.POS, Tono.PRIMARIO);
 *         semana = Graficos.lineas(Formato::moneda);
 *         tarjetaAncha("Ventas por día", semana);
 *     }
 *     protected void cargar(RangoFechas.Rango r) {
 *         tarea(Tareas.ejecutar(() -> ctrl.resumen(r.desde(), r.hasta()), res -> {
 *             ventas.setValor(res.total(), Formato::moneda);
 *             Graficos.datos(semana, Graficos.serie("Ventas", res.porDia()));
 *         }));
 *     }
 * }
 * }</pre>
 */
public abstract class PantallaDashboard extends PantallaBase {

    /** Separación entre tarjetas del tablero. */
    public static final double HUECO = Tokens.ESPACIO_LG;

    private EncabezadoPagina encabezado;
    private FilaKpis<Object> kpis;
    private RejillaDashboard rejilla;
    private RangoFechas rango;

    /** Crea KPIs y tarjetas (no carga datos). */
    protected abstract void armar();

    /** Carga (o recarga) los datos del rango ({@code null} si la página no tiene rango). */
    protected abstract void cargar(RangoFechas.Rango rango);

    /** Rango inicial del encabezado; {@code null} = sin selector de fechas. */
    protected RangoFechas.Atajo rangoInicial() {
        return null;
    }

    protected String subtitulo() {
        return null;
    }

    protected Ikon icono() {
        return null;
    }

    @Override
    protected Node construir() {
        encabezado = Piezas.encabezado(titulo(), subtitulo(), icono());
        RangoFechas.Atajo inicial = rangoInicial();
        if (inicial != null) {
            rango = new RangoFechas(inicial);
            rango.valorProperty().addListener((o, a, b) -> cargar(b));
            encabezado.acciones().agregarNodo(rango.nodo());
        }
        kpis = new FilaKpis<>();
        rejilla = new RejillaDashboard();
        VBox raiz = Piezas.raiz(encabezado, kpis.nodo(), rejilla);
        raiz.getStyleClass().add("dm-tablero");
        armar();
        boolean hayKpis = !((javafx.scene.layout.Pane) kpis.nodo()).getChildren().isEmpty();
        kpis.nodo().setVisible(hayKpis);
        kpis.nodo().setManaged(hayKpis);
        cargar(rangoActual());
        return Piezas.raizConScroll(raiz);
    }

    @Override
    protected void refrescar() {
        cargar(rangoActual());
    }

    // ===== Para subclases =====

    /** Agrega un KPI a la fila superior (su valor lo pone {@link #cargar}). */
    protected final TarjetaKpi kpi(String titulo, Ikon icono, Tono tono) {
        return kpis.agregar(new TarjetaKpi(titulo, icono, tono));
    }

    /** Tarjeta de una columna con título. */
    protected final Tarjeta tarjeta(String titulo, Node contenido) {
        return agregar(Graficos.tarjeta(titulo, contenido), 1);
    }

    /** Tarjeta de dos columnas (en ventanas angostas, una). */
    protected final Tarjeta tarjetaAncha(String titulo, Node contenido) {
        return agregar(Graficos.tarjeta(titulo, contenido), 2);
    }

    /** Tarjeta propia en la rejilla, con el ancho pedido (1 a 3 columnas). */
    protected final Tarjeta agregar(Tarjeta tarjeta, int columnas) {
        rejilla.agregar(tarjeta, columnas);
        return tarjeta;
    }

    /**
     * Tarjeta propia cuyo ancho depende de las columnas de la rejilla (1 a 3),
     * para que dos tarjetas compartan fila sin dejar hueco: p. ej.
     * {@code cols -> cols >= 3 ? 2 : 1} junto a otra de una columna.
     */
    protected final Tarjeta agregar(Tarjeta tarjeta, java.util.function.IntUnaryOperator anchoSegunColumnas) {
        rejilla.agregar(tarjeta, anchoSegunColumnas);
        return tarjeta;
    }

    /** Rango elegido ({@code null} sin selector o "Todas las fechas"). */
    protected final RangoFechas.Rango rangoActual() {
        return rango == null ? null : rango.getValor();
    }

    protected final EncabezadoPagina encabezado() {
        return encabezado;
    }
}
