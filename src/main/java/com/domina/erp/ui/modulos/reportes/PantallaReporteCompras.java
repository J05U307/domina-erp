package com.domina.erp.ui.modulos.reportes;

import com.domina.erp.reportes.controller.ReporteController;
import com.domina.erp.reportes.dto.FiltroReporte;
import com.domina.erp.reportes.dto.ReporteComprasResponse;
import com.domina.erp.reportes.dto.ReporteComprasResponse.Compra;
import com.domina.erp.reportes.dto.ReporteComprasResponse.InsumoComprado;
import com.domina.erp.reportes.dto.ReporteComprasResponse.Proveedor;
import com.domina.erp.shared.session.SesionUsuario;
import com.domina.erp.ui.componentes.basicos.Tono;
import com.domina.erp.ui.componentes.bloques.TarjetaKpi;
import com.domina.erp.ui.componentes.entradas.RangoFechas;
import com.domina.erp.ui.componentes.estados.EstadoVacio;
import com.domina.erp.ui.componentes.exportacion.BotonExportar;
import com.domina.erp.ui.componentes.tabla.OrigenLocal;
import com.domina.erp.ui.componentes.tabla.TablaDatos;
import com.domina.erp.ui.infra.Formato;
import com.domina.erp.ui.infra.Navegador;
import com.domina.erp.ui.infra.Tareas;
import com.domina.erp.ui.modulos.compras.AbrirCompra;
import com.domina.erp.ui.plantillas.Graficos;
import com.domina.erp.ui.plantillas.PantallaDashboard;
import com.domina.erp.ui.shell.PaginaMenu;
import com.domina.erp.ui.shell.Pantalla;
import com.domina.erp.ui.tema.Iconos;
import com.domina.erp.ui.tema.Tokens;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.chart.BarChart;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import org.kordamp.ikonli.Ikon;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Reporte de Compras (CU-18, tarea 4.6): compras CONFIRMADAS del periodo (por defecto "Este mes"):
 * KPIs, gráfico por día, compras por proveedor, insumos más comprados y la lista de compras;
 * un clic en una compra la abre en la pantalla Compras. Exporta CSV/PDF. Ven la pantalla
 * ADMINISTRADOR y COMPRAS.
 */
@Component
@Lazy
@Pantalla(PaginaMenu.REPORTE_COMPRAS)
public class PantallaReporteCompras extends PantallaDashboard {

    private static final Logger log = LoggerFactory.getLogger(PantallaReporteCompras.class);

    private final ReporteController reportes;
    private final SesionUsuario sesion;
    private final Navegador navegador;
    private final String negocio;

    private TarjetaKpi kpiTotal;
    private TarjetaKpi kpiCompras;
    private TarjetaKpi kpiProveedores;
    private BarChart<String, Number> graficoDias;
    private final StackPane zonaGrafico = new StackPane();
    private final Label resumenLista = new Label();
    private TablaDatos<Proveedor> tablaProveedores;
    private TablaDatos<InsumoComprado> tablaInsumos;
    private TablaDatos<Compra> tablaCompras;
    private BotonExportar exportar;

    private volatile ReporteComprasResponse datos;
    private boolean tablasConectadas;

    public PantallaReporteCompras(ReporteController reportes, SesionUsuario sesion, @Lazy Navegador navegador,
                                  @Value("${domina.negocio.nombre:Domina}") String negocio) {
        this.reportes = reportes;
        this.sesion = sesion;
        this.navegador = navegador;
        this.negocio = negocio;
    }

    @Override
    public PaginaMenu pagina() {
        return PaginaMenu.REPORTE_COMPRAS;
    }

    @Override
    protected RangoFechas.Atajo rangoInicial() {
        return RangoFechas.Atajo.ESTE_MES;
    }

    @Override
    protected String subtitulo() {
        return "Lo que se compró y a quién, en el periodo";
    }

    @Override
    protected Ikon icono() {
        return Iconos.REPORTE_COMPRAS;
    }

    @Override
    protected void armar() {
        exportar = new BotonExportar(this::documento, this::nombreArchivo, negocio);
        exportar.setDisable(true);
        encabezado().acciones().agregarNodo(exportar);

        kpiTotal = kpi("Total comprado", Iconos.COMPRA, Tono.PRIMARIO);
        kpiCompras = kpi("Compras", Iconos.HISTORIAL, Tono.INFO);
        kpiProveedores = kpi("Proveedores", Iconos.PROVEEDOR, Tono.EXITO);

        graficoDias = Graficos.barras(n -> Formato.moneda(new java.math.BigDecimal(n.toString())));
        zonaGrafico.getChildren().setAll(graficoDias);
        agregar(PiezasReportes.tarjeta("Compras por día", null, null, zonaGrafico), cols -> cols >= 3 ? 2 : cols);

        tablaProveedores = TablaDatos.<Proveedor>nueva()
                .columnas(c -> c
                        .texto("Proveedor", Proveedor::proveedor).principal().ordenable()
                        .moneda("Total", Proveedor::total).ordenablePor(Proveedor::total)
                        .personalizada("Participación", this::participacion).ancho(160))
                .origen(OrigenLocal.de(() -> datos == null ? List.<Proveedor>of() : datos.porProveedor()))
                .sustantivo("proveedor", "proveedores")
                .vacio(Iconos.PROVEEDOR, "Sin compras", "No hay compras confirmadas en este periodo.", null);
        sinEstirar(agregar(PiezasReportes.tarjeta("Compras por proveedor", null, null, tablaProveedores.nodo())
                .sinPadding(), 1));

        tablaInsumos = TablaDatos.<InsumoComprado>nueva()
                .columnas(c -> c
                        .texto("Insumo", InsumoComprado::insumo).principal().ordenable()
                        .cantidad("Cantidad", InsumoComprado::cantidad, InsumoComprado::unidad)
                        .moneda("Importe", InsumoComprado::importe).ordenablePor(InsumoComprado::importe))
                .origen(OrigenLocal.de(() -> datos == null ? List.<InsumoComprado>of() : datos.insumosMasComprados()))
                .sustantivo("insumo", "insumos")
                .vacio(Iconos.INSUMO, "Sin compras", "No hay compras confirmadas en este periodo.", null);
        sinEstirar(agregar(PiezasReportes.tarjeta("Insumos más comprados", null, null, tablaInsumos.nodo())
                .sinPadding(), 1));

        tablaCompras = TablaDatos.<Compra>nueva()
                .columnas(c -> c
                        .fecha("Fecha", Compra::fecha).ordenable()
                        .texto("Proveedor", Compra::proveedor).principal()
                        .texto("Comprobante", LogicaReporteCompras::comprobante).prioridad(2)
                        .moneda("Total", Compra::total).ordenablePor(Compra::total))
                .origen(OrigenLocal.de(() -> datos == null ? List.<Compra>of() : datos.compras()))
                .id(Compra::id)
                .sustantivo("compra", "compras")
                .vacio(Iconos.COMPRA, "Sin compras en este periodo",
                        "Prueba con otro rango de fechas.", null)
                .alSeleccionarFila(c -> {
                    log.debug("Abriendo la compra {} desde el reporte", c.id());
                    navegador.ir(PaginaMenu.COMPRAS, AbrirCompra.existente(c.id()));
                });
        agregar(PiezasReportes.tarjeta("Compras del periodo", resumenLista, null, tablaCompras.nodo()).sinPadding(),
                cols -> cols >= 3 ? 2 : cols);
        cancelarAlOcultar(() -> {
            tablaProveedores.cancelar();
            tablaInsumos.cancelar();
            tablaCompras.cancelar();
        });
    }

    /** Dos tarjetas de la misma fila con distinto alto: la más baja no se estira dejando espacio vacío. */
    private static void sinEstirar(javafx.scene.layout.Region tarjeta) {
        tarjeta.setMaxHeight(javafx.scene.layout.Region.USE_PREF_SIZE);
        javafx.scene.layout.GridPane.setValignment(tarjeta, javafx.geometry.VPos.TOP);
    }

    private Node participacion(Proveedor p) {
        ReporteComprasResponse r = datos;
        double parte = r == null ? 0 : LogicaReportes.proporcion(p.total(), LogicaReporteCompras.maximo(r.porProveedor()));
        String texto = r == null ? "" : LogicaReportes.textoPorcentaje(LogicaReportes.porcentaje(p.total(), r.kpis().total()));
        Label etiqueta = new Label(texto);
        etiqueta.getStyleClass().addAll("texto-muted", "texto-pequeno");
        HBox fila = new HBox(Tokens.ESPACIO_SM, PiezasReportes.barraProporcion(parte), etiqueta);
        fila.setAlignment(Pos.CENTER_LEFT);
        return fila;
    }

    @Override
    protected void cargar(RangoFechas.Rango rango) {
        if (rango == null) {
            return;
        }
        tarea(Tareas.ejecutar(() -> reportes.reporteCompras(new FiltroReporte(rango.desde(), rango.hasta())),
                this::mostrar));
    }

    private void mostrar(ReporteComprasResponse r) {
        log.debug("Reporte de compras {} a {}: {} compras", r.desde(), r.hasta(), r.kpis().cantidad());
        datos = r;
        kpiTotal.setValor(r.kpis().total(), Formato::moneda);
        kpiCompras.setValor(r.kpis().cantidad());
        kpiProveedores.setValor(r.kpis().proveedores());
        kpiTotal.setAyuda(LogicaReportes.periodo(r.desde(), r.hasta()));
        exportar.setDisable(false);

        if (LogicaReporteCompras.hayCompras(r)) {
            Graficos.datos(graficoDias, Graficos.serie("Compras", LogicaReporteCompras.serieDias(r.porDia())));
            zonaGrafico.getChildren().setAll(graficoDias);
        } else {
            zonaGrafico.getChildren().setAll(EstadoVacio.sinDatos(Iconos.COMPRA, "Sin compras en este periodo",
                    "Cuando confirmes compras aparecerán aquí por día.", null));
        }
        resumenLista.setText(LogicaReportes.contar(r.compras().size(), "compra", "compras"));
        if (!tablasConectadas) {
            tablasConectadas = true;
            tablaProveedores.conectar();
            tablaInsumos.conectar();
            tablaCompras.conectar();
        } else {
            tablaProveedores.recargar();
            tablaInsumos.recargar();
            tablaCompras.recargar();
        }
    }

    private com.domina.erp.ui.infra.exportacion.DocumentoReporte documento() {
        var usuario = sesion.getUsuario();
        String quien = usuario == null ? null : usuario.nombres() + " " + usuario.apellidos();
        return LogicaReporteCompras.documento(datos, quien, LocalDateTime.now());
    }

    private String nombreArchivo() {
        ReporteComprasResponse r = datos;
        return r == null ? "reporte-compras" : LogicaReportes.nombreArchivo("reporte-compras", r.desde(), r.hasta());
    }
}
