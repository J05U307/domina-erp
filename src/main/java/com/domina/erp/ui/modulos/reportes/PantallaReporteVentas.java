package com.domina.erp.ui.modulos.reportes;

import com.domina.erp.caja.controller.CajaController;
import com.domina.erp.caja.dto.CajaResponse;
import com.domina.erp.reportes.controller.ReporteController;
import com.domina.erp.reportes.dto.FiltroReporte;
import com.domina.erp.reportes.dto.ReporteVentasResponse;
import com.domina.erp.reportes.dto.ReporteVentasResponse.Caja;
import com.domina.erp.reportes.dto.ReporteVentasResponse.Cajero;
import com.domina.erp.reportes.dto.ReporteVentasResponse.Categoria;
import com.domina.erp.reportes.dto.ReporteVentasResponse.Hora;
import com.domina.erp.reportes.dto.ReporteVentasResponse.Kpis;
import com.domina.erp.reportes.dto.ReporteVentasResponse.Producto;
import com.domina.erp.reportes.dto.ReporteVentasResponse.Sesion;
import com.domina.erp.seguridad.dto.UsuarioSesionResponse;
import com.domina.erp.shared.session.SesionUsuario;
import com.domina.erp.ui.componentes.basicos.Tono;
import com.domina.erp.ui.componentes.bloques.Tarjeta;
import com.domina.erp.ui.componentes.bloques.TarjetaKpi;
import com.domina.erp.ui.componentes.entradas.ComboBuscable;
import com.domina.erp.ui.componentes.entradas.RangoFechas;
import com.domina.erp.ui.componentes.estados.EstadoVacio;
import com.domina.erp.ui.componentes.exportacion.BotonExportar;
import com.domina.erp.ui.componentes.tabla.ConfigColumnas;
import com.domina.erp.ui.componentes.tabla.OrigenLocal;
import com.domina.erp.ui.componentes.tabla.TablaDatos;
import com.domina.erp.ui.infra.Errores;
import com.domina.erp.ui.infra.Formato;
import com.domina.erp.ui.infra.Tarea;
import com.domina.erp.ui.infra.Tareas;
import com.domina.erp.ui.plantillas.Graficos;
import com.domina.erp.ui.plantillas.PantallaDashboard;
import com.domina.erp.ui.shell.PaginaMenu;
import com.domina.erp.ui.shell.Pantalla;
import com.domina.erp.ui.tema.Iconos;
import com.domina.erp.ventas.config.NegocioProperties;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import org.kordamp.ikonli.Ikon;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Reporte de Ventas (doc 12 · 09-5 tarea 4.6; CU-17). Solo ADMINISTRADOR.
 *
 * <p>Encabezado con {@link RangoFechas} (por defecto "Este mes"), filtro de caja ("Todas las
 * cajas") y {@link BotonExportar} (CSV/PDF con KPIs y todas las tablas, ver
 * {@link LogicaReporteVentas#documento}). Debajo, siete KPIs en filas parejas
 * ({@link FilaKpisVentas}; si la ganancia incluye ventas sin costo guardado, el KPI lo avisa) y la
 * rejilla del tablero:</p>
 * <pre>
 *  3 columnas: [ventas por día ··][medio de pago] / [por hora ··][categoría] / [top productos ···]
 *              [cajero ··][caja] / [sesiones de caja ···]
 *  2 columnas: [por día ··] / [medio][hora] / [categoría ··] / [top ··] / [cajero][caja] / [sesiones ··]
 * </pre>
 * <p>así ninguna fila deja un hueco. Sin ventas en el periodo, las tarjetas de ventas se ocultan y
 * queda un estado vacío (más las sesiones de caja, si las hubo). Las tablas usan
 * {@link TablaDatos} con origen local: se recargan con cada reporte.</p>
 */
@Component
@Lazy
@Pantalla(PaginaMenu.REPORTE_VENTAS)
public class PantallaReporteVentas extends PantallaDashboard {

    private static final Logger log = LoggerFactory.getLogger(PantallaReporteVentas.class);
    private static final Function<Number, String> SOLES = n -> Formato.moneda(new BigDecimal(n.toString()));
    private static final double ANCHO_KPI = 225;
    private static final double ALTO_MAX_SESIONES = 440;
    private static final String TENUE = "dm-grafico__barra--tenue";

    private final ReporteController reportes;
    private final CajaController cajas;
    private final SesionUsuario sesion;
    private final String negocio;

    private FilaKpisVentas filaKpis;
    private TarjetaKpi kpiTotal;
    private TarjetaKpi kpiVentas;
    private TarjetaKpi kpiTicket;
    private TarjetaKpi kpiUnidades;
    private TarjetaKpi kpiCosto;
    private TarjetaKpi kpiGanancia;
    private TarjetaKpi kpiMargen;

    private ComboBuscable<CajaResponse> comboCaja;
    private BotonExportar exportar;
    private BarChart<String, Number> graficoDias;
    private PieChart graficoMedios;
    private BarChart<String, Number> graficoHoras;
    private Label notaHoras;
    private Label notaTop;
    private Label notaCategorias;
    private EstadoVacio vacio;

    private final List<Tarjeta> tarjetasVentas = new ArrayList<>();
    private Tarjeta tarjetaVacio;
    private Tarjeta tarjetaSesiones;

    private TablaDatos<Producto> tablaTop;
    private TablaDatos<Categoria> tablaCategorias;
    private TablaDatos<Cajero> tablaCajeros;
    private TablaDatos<Caja> tablaCajas;
    private TablaDatos<Sesion> tablaSesiones;
    private volatile List<Producto> datosTop = List.of();
    private volatile List<Categoria> datosCategorias = List.of();
    private volatile List<Cajero> datosCajeros = List.of();
    private volatile List<Caja> datosCajas = List.of();
    private volatile List<Sesion> datosSesiones = List.of();

    private volatile ReporteVentasResponse ultimo;
    private volatile String cajaUltimo;
    private Tarea<?> carga;

    public PantallaReporteVentas(ReporteController reportes, CajaController cajas, SesionUsuario sesion,
                                 NegocioProperties negocio) {
        this.reportes = reportes;
        this.cajas = cajas;
        this.sesion = sesion;
        this.negocio = negocio == null ? null : negocio.nombre();
    }

    @Override
    public PaginaMenu pagina() {
        return PaginaMenu.REPORTE_VENTAS;
    }

    @Override
    protected RangoFechas.Atajo rangoInicial() {
        return RangoFechas.Atajo.ESTE_MES;
    }

    @Override
    protected String subtitulo() {
        return "Ventas confirmadas, ganancia y cuadre de caja del periodo";
    }

    @Override
    protected Ikon icono() {
        return Iconos.REPORTE;
    }

    @Override
    protected Node construir() {
        Node raiz = super.construir();
        // Los KPIs van en su propia fila pareja (la FilaKpis del tablero es un FlowPane que deja
        // huecos con 7 tarjetas): justo debajo del encabezado.
        if (encabezado().getParent() instanceof Pane contenedor) {
            contenedor.getChildren().add(contenedor.getChildren().indexOf(encabezado()) + 1, filaKpis);
        }
        return raiz;
    }

    @Override
    public void alMostrar() {
        super.alMostrar();
        tarea(Tareas.ejecutar(cajas::cajas, comboCaja::setItems,
                e -> log.warn("No se pudieron cargar las cajas del reporte de ventas", e)));
    }

    // ===== Armado =====

    @Override
    protected void armar() {
        comboCaja = new ComboBuscable<CajaResponse>().texto(CajaResponse::nombre)
                .placeholder("Todas las cajas").permitirVacio("Todas las cajas");
        comboCaja.control().setPrefWidth(180);
        comboCaja.valorProperty().addListener((o, a, b) -> cargar(rangoActual()));
        exportar = new BotonExportar(this::documento, () -> LogicaReporteVentas.nombreArchivo(ultimo), negocio);
        exportar.setDisable(true);
        encabezado().acciones().agregarNodo(comboCaja.nodo());
        encabezado().acciones().agregarNodo(exportar);

        filaKpis = new FilaKpisVentas(ANCHO_KPI);
        kpiTotal = filaKpis.agregar(new TarjetaKpi("Total vendido", Iconos.EFECTIVO, Tono.PRIMARIO));
        kpiVentas = filaKpis.agregar(new TarjetaKpi("N.º de ventas", Iconos.TICKET, Tono.INFO));
        kpiTicket = filaKpis.agregar(new TarjetaKpi("Ticket promedio", Iconos.POS, Tono.INFO));
        kpiUnidades = filaKpis.agregar(new TarjetaKpi("Unidades vendidas", Iconos.PRODUCTO, Tono.PRIMARIO));
        kpiCosto = filaKpis.agregar(new TarjetaKpi("Costo", Iconos.INSUMO, Tono.ADVERTENCIA));
        kpiGanancia = filaKpis.agregar(new TarjetaKpi("Ganancia", Iconos.EXITO, Tono.EXITO));
        kpiMargen = filaKpis.agregar(new TarjetaKpi("Margen", Iconos.REPORTE, Tono.EXITO));

        graficoDias = Graficos.barras(SOLES);
        graficoMedios = Graficos.torta(SOLES, java.util.Map.of());
        graficoHoras = Graficos.barras(SOLES);
        graficoHoras.setCategoryGap(6);
        notaHoras = nota();
        VBox horas = new VBox(4, graficoHoras, notaHoras);
        VBox.setVgrow(graficoHoras, Priority.ALWAYS);

        vacio = EstadoVacio.sinDatos(Iconos.REPORTE, "Sin ventas en este periodo",
                "Prueba con otro rango de fechas o con otra caja.", null);
        tarjetaVacio = agregar(new Tarjeta(vacio), columnas -> columnas);
        tarjetaVacio.getStyleClass().add("dm-tablero__tarjeta");
        mostrar(tarjetaVacio, false);

        ventas(agregar(Graficos.tarjeta("Ventas por día", graficoDias), c -> c >= 3 ? 2 : c));
        ventas(agregar(Graficos.tarjeta("Por medio de pago", "Monto cobrado con cada medio", graficoMedios), 1));
        ventas(agregar(Graficos.tarjeta("Por hora del día", "Total vendido en cada hora (0–23 h)", horas),
                c -> c >= 3 ? 2 : 1));

        tablaCategorias = tabla(this::columnasCategorias, () -> datosCategorias, "categoría", "categorías");
        notaCategorias = nota();
        ventas(agregar(Graficos.tarjeta("Por categoría", contenido(tablaCategorias, notaCategorias)),
                c -> c >= 3 ? 1 : c));

        tablaTop = tabla(this::columnasTop, () -> datosTop, "producto", "productos");
        notaTop = nota();
        ventas(agregar(Graficos.tarjeta("Productos más vendidos",
                "Los " + LogicaReporteVentas.TOP_PRODUCTOS + " con más unidades vendidas",
                contenido(tablaTop, notaTop)), c -> c));

        tablaCajeros = tabla(this::columnasCajeros, () -> datosCajeros, "cajero", "cajeros");
        ventas(agregar(Graficos.tarjeta("Por cajero", tablaCajeros.nodo()), c -> c >= 3 ? 2 : 1));
        tablaCajas = tabla(this::columnasCajas, () -> datosCajas, "caja", "cajas");
        ventas(agregar(Graficos.tarjeta("Por caja", tablaCajas.nodo()), 1));

        tablaSesiones = tabla(this::columnasSesiones, () -> datosSesiones, "sesión", "sesiones");
        Node nodoSesiones = tablaSesiones.nodo();
        if (nodoSesiones instanceof javafx.scene.layout.Region r) {
            r.setMaxHeight(ALTO_MAX_SESIONES);
        }
        tarjetaSesiones = agregar(Graficos.tarjeta("Sesiones de caja",
                "Aperturas del periodo: esperado, contado y diferencia al cerrar", nodoSesiones), c -> c);
        mostrar(tarjetaSesiones, false);
    }

    private void ventas(Tarjeta t) {
        tarjetasVentas.add(t);
        mostrar(t, false);
    }

    private <T> TablaDatos<T> tabla(java.util.function.Consumer<ConfigColumnas<T>> columnas, Supplier<List<T>> datos,
                                    String singular, String plural) {
        TablaDatos<T> t = TablaDatos.<T>nueva().columnas(columnas)
                .origen(OrigenLocal.de(datos))
                .sustantivo(singular, plural)
                .vacio(Iconos.REPORTE, "Sin datos en este periodo", null, null);
        t.conectar();
        cancelarAlOcultar(t::cancelar);
        return t;
    }

    private static Node contenido(TablaDatos<?> tabla, Label nota) {
        return new VBox(4, tabla.nodo(), nota);
    }

    private static Label nota() {
        Label l = new Label();
        l.getStyleClass().addAll("texto-muted", "texto-pequeno");
        l.setWrapText(true);
        mostrar(l, false);
        return l;
    }

    private static void mostrar(Node n, boolean visible) {
        n.setVisible(visible);
        n.setManaged(visible);
    }

    // ===== Columnas =====

    private void columnasTop(ConfigColumnas<Producto> c) {
        c.texto("Producto", LogicaReporteVentas::nombreProducto).principal().anchoMinimo(160)
         .texto("Categoría", Producto::categoria).secundaria().prioridad(2)
         .cantidad("Unidades", Producto::unidades)
         .moneda("Importe", Producto::importe)
         .personalizada("Ganancia", p -> ganancia(p.ganancia(), p.estimada()))
            .alinear(ConfigColumnas.Alineacion.DERECHA).anchoMinimo(104);
    }

    private void columnasCategorias(ConfigColumnas<Categoria> c) {
        c.texto("Categoría", Categoria::categoria).principal().anchoMinimo(110)
         .cantidad("Unid.", Categoria::unidades).prioridad(2)
         .moneda("Importe", Categoria::importe)
         .personalizada("Ganancia", x -> ganancia(x.ganancia(), x.estimada()))
            .alinear(ConfigColumnas.Alineacion.DERECHA).anchoMinimo(96);
    }

    private void columnasCajeros(ConfigColumnas<Cajero> c) {
        c.texto("Cajero", Cajero::cajero).principal().anchoMinimo(140)
         .cantidad("Ventas", x -> BigDecimal.valueOf(x.cantidad()))
         .moneda("Total", Cajero::total)
         .moneda("Ticket promedio", Cajero::ticketPromedio).prioridad(2);
    }

    private void columnasCajas(ConfigColumnas<Caja> c) {
        c.texto("Caja", Caja::caja).principal().anchoMinimo(100)
         .cantidad("Ventas", x -> BigDecimal.valueOf(x.cantidad()))
         .moneda("Total", Caja::total);
    }

    private void columnasSesiones(ConfigColumnas<Sesion> c) {
        c.texto("Caja", Sesion::caja).principal().anchoMinimo(130)
         .dobleLinea("Apertura", s -> Formato.fechaHora(s.apertura()), Sesion::usuarioApertura)
         .dobleLinea("Cierre", s -> s.cierre() == null ? "En curso" : Formato.fechaHora(s.cierre()),
                 s -> s.usuarioCierre() == null ? "" : s.usuarioCierre()).prioridad(2)
         .personalizada("Esperado", s -> new Label(LogicaReporteVentas.montoOGuion(s.esperado())))
            .alinear(ConfigColumnas.Alineacion.DERECHA).anchoMinimo(96)
         .personalizada("Contado", s -> new Label(LogicaReporteVentas.montoOGuion(s.contado())))
            .alinear(ConfigColumnas.Alineacion.DERECHA).anchoMinimo(96).prioridad(2)
         .personalizada("Diferencia", PantallaReporteVentas::diferencia)
            .alinear(ConfigColumnas.Alineacion.DERECHA).anchoMinimo(116)
         .estado("Estado", Sesion::estado);
    }

    private static Node ganancia(BigDecimal valor, boolean estimada) {
        Label l = new Label(LogicaReporteVentas.textoGanancia(valor, estimada));
        l.getStyleClass().add(LogicaReporteVentas.tonoGanancia(valor) == Tono.PELIGRO ? "texto-peligro" : "semi-negrita");
        if (estimada) {
            Tooltip.install(l, new Tooltip("Estimada con el costo promedio actual"));
        }
        return l;
    }

    private static Node diferencia(Sesion s) {
        Label l = new Label(LogicaReporteVentas.textoDiferencia(s.diferencia()));
        l.getStyleClass().addAll(LogicaReporteVentas.claseTexto(LogicaReporteVentas.tonoDiferencia(s.diferencia())),
                "semi-negrita");
        return l;
    }

    // ===== Carga =====

    @Override
    protected void cargar(RangoFechas.Rango rango) {
        if (rango == null || comboCaja == null) {
            return;
        }
        CajaResponse caja = comboCaja.getValor();
        FiltroReporte filtro = new FiltroReporte(rango.desde(), rango.hasta(), caja == null ? null : caja.id());
        String nombreCaja = caja == null ? null : caja.nombre();
        if (carga != null) {
            carga.cancelar();
        }
        carga = tarea(Tareas.ejecutar(() -> reportes.reporteVentas(filtro), r -> pintar(r, nombreCaja), e -> {
            log.warn("No se pudo generar el reporte de ventas {}", filtro, Tareas.desenvolver(e));
            Errores.mostrar(e);
        }));
    }

    private void pintar(ReporteVentasResponse r, String nombreCaja) {
        ultimo = r;
        cajaUltimo = nombreCaja;
        exportar.setDisable(false);
        Kpis k = r.kpis();
        kpiTotal.setValor(k.total(), Formato::moneda);
        kpiVentas.setValor(k.cantidadVentas());
        kpiTicket.setValor(k.ticketPromedio(), Formato::moneda);
        kpiUnidades.setValor(k.unidades(), Formato::cantidad);
        kpiCosto.setValor(k.costo(), Formato::moneda);
        kpiGanancia.setValor(k.ganancia(), Formato::moneda);
        kpiGanancia.setAyuda(k.gananciaEstimada() ? LogicaReporteVentas.NOTA_ESTIMADA : null);
        kpiMargen.setValor(k.margenPct(), LogicaReporteVentas::textoMargen);

        boolean hay = LogicaReporteVentas.hayVentas(r);
        tarjetasVentas.forEach(t -> mostrar(t, hay));
        mostrar(tarjetaVacio, !hay);
        mostrar(tarjetaSesiones, !r.sesionesCaja().isEmpty());

        Graficos.datos(graficoDias, Graficos.serie("Ventas", LogicaReporteVentas.serieDias(r.porDia())));
        Graficos.datos(graficoMedios, LogicaReporteVentas.serieMedios(r.porMedioPago()));
        pintarHoras(r.porHora());

        datosTop = LogicaReporteVentas.top(r.topProductos());
        datosCategorias = r.porCategoria();
        datosCajeros = r.porCajero();
        datosCajas = r.porCaja();
        datosSesiones = r.sesionesCaja();
        notaEstimada(notaTop, LogicaReporteVentas.hayEstimadas(datosTop));
        notaEstimada(notaCategorias, datosCategorias.stream().anyMatch(Categoria::estimada));
        tablaTop.recargar();
        tablaCategorias.recargar();
        tablaCajeros.recargar();
        tablaCajas.recargar();
        tablaSesiones.recargar();
    }

    private static void notaEstimada(Label nota, boolean hay) {
        nota.setText(hay ? "~ Ganancia estimada con el costo promedio actual (ventas antiguas sin costo guardado)." : "");
        mostrar(nota, hay);
    }

    /** Barras por hora: las horas punta en color pleno, el resto atenuadas. */
    private void pintarHoras(List<Hora> horas) {
        List<Hora> visibles = LogicaReporteVentas.horasVisibles(horas);
        Set<Integer> punta = LogicaReporteVentas.horasPunta(horas);
        XYChart.Series<String, Number> serie = Graficos.serie("Ventas", LogicaReporteVentas.serieHoras(horas));
        Graficos.datos(graficoHoras, serie);
        for (int i = 0; i < serie.getData().size(); i++) {
            XYChart.Data<String, Number> d = serie.getData().get(i);
            boolean esPunta = punta.contains(visibles.get(i).hora());
            atenuar(d, !esPunta);
        }
        String texto = LogicaReporteVentas.textoHorasPunta(punta);
        notaHoras.setText(texto.isEmpty() ? "" : texto + " (resaltadas)");
        mostrar(notaHoras, !texto.isEmpty());
    }

    private static void atenuar(XYChart.Data<String, Number> d, boolean tenue) {
        Runnable aplicar = () -> {
            Node n = d.getNode();
            if (n != null) {
                n.getStyleClass().remove(TENUE);
                if (tenue) {
                    n.getStyleClass().add(TENUE);
                }
            }
        };
        if (d.getNode() != null) {
            aplicar.run();
        } else {
            Platform.runLater(aplicar);
        }
    }

    // ===== Exportación =====

    /** Se llama fuera del hilo de UI (lo pide {@link BotonExportar}). */
    private com.domina.erp.ui.infra.exportacion.DocumentoReporte documento() {
        ReporteVentasResponse r = ultimo;
        if (r == null) {
            throw new IllegalStateException("Aún no hay datos para exportar");
        }
        return LogicaReporteVentas.documento(r, cajaUltimo, usuario(), LocalDateTime.now());
    }

    private String usuario() {
        UsuarioSesionResponse u = sesion.getUsuario();
        if (u == null) {
            return null;
        }
        String nombre = ((u.nombres() == null ? "" : u.nombres()) + " " + (u.apellidos() == null ? "" : u.apellidos()))
                .trim();
        return nombre.isEmpty() ? u.username() : nombre;
    }
}
