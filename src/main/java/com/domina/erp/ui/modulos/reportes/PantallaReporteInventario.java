package com.domina.erp.ui.modulos.reportes;

import com.domina.erp.reportes.controller.ReporteController;
import com.domina.erp.reportes.dto.FiltroReporte;
import com.domina.erp.reportes.dto.ReporteInventarioResponse;
import com.domina.erp.reportes.dto.ReporteInventarioResponse.Insumo;
import com.domina.erp.reportes.dto.ReporteInventarioResponse.Movimiento;
import com.domina.erp.shared.session.SesionUsuario;
import com.domina.erp.ui.componentes.basicos.Switch;
import com.domina.erp.ui.componentes.basicos.Tono;
import com.domina.erp.ui.componentes.bloques.TarjetaKpi;
import com.domina.erp.ui.componentes.entradas.RangoFechas;
import com.domina.erp.ui.componentes.estados.EstadoVacio;
import com.domina.erp.ui.componentes.exportacion.BotonExportar;
import com.domina.erp.ui.componentes.tabla.ConfigColumnas.Alineacion;
import com.domina.erp.ui.componentes.tabla.OrigenLocal;
import com.domina.erp.ui.componentes.tabla.TablaDatos;
import com.domina.erp.ui.infra.Formato;
import com.domina.erp.ui.infra.Tareas;
import com.domina.erp.ui.plantillas.PantallaDashboard;
import com.domina.erp.ui.shell.PaginaMenu;
import com.domina.erp.ui.shell.Pantalla;
import com.domina.erp.ui.tema.Iconos;
import com.domina.erp.ui.tema.Tokens;
import javafx.scene.control.Label;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import org.kordamp.ikonli.Ikon;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Reporte de Inventario (CU-18, tarea 4.6): KPIs del estado actual de los insumos activos, tabla
 * de insumos con barra de stock y valor, y las mermas y ajustes del periodo (por defecto "Este
 * mes"). El interruptor "Solo bajo stock" filtra la tabla sin volver a consultar y también
 * recorta lo que se exporta (CSV/PDF). Ven la pantalla ADMINISTRADOR y ALMACEN.
 */
@Component
@Lazy
@Pantalla(PaginaMenu.REPORTE_INVENTARIO)
public class PantallaReporteInventario extends PantallaDashboard {

    private static final Logger log = LoggerFactory.getLogger(PantallaReporteInventario.class);

    private final ReporteController reportes;
    private final SesionUsuario sesion;
    private final String negocio;

    private TarjetaKpi kpiActivos;
    private TarjetaKpi kpiBajo;
    private TarjetaKpi kpiSin;
    private TarjetaKpi kpiValor;
    private final Switch soloBajo = Switch.de("Solo bajo stock");
    private final Label resumenInsumos = new Label();
    private final Label resumenMovimientos = new Label();
    private final StackPane vacioInsumos = new StackPane();
    private final StackPane vacioMovimientos = new StackPane();
    private final FlowPane totales = new FlowPane(Tokens.ESPACIO_LG, Tokens.ESPACIO_XS);
    private TablaDatos<Insumo> tablaInsumos;
    private TablaDatos<Movimiento> tablaMovimientos;
    private BotonExportar exportar;

    private volatile ReporteInventarioResponse datos;
    private volatile boolean filtroBajo;
    private boolean tablasConectadas;

    public PantallaReporteInventario(ReporteController reportes, SesionUsuario sesion,
                                     @Value("${domina.negocio.nombre:Domina}") String negocio) {
        this.reportes = reportes;
        this.sesion = sesion;
        this.negocio = negocio;
    }

    @Override
    public PaginaMenu pagina() {
        return PaginaMenu.REPORTE_INVENTARIO;
    }

    @Override
    protected RangoFechas.Atajo rangoInicial() {
        return RangoFechas.Atajo.ESTE_MES;
    }

    @Override
    protected String subtitulo() {
        return "Existencias valorizadas y pérdidas del periodo";
    }

    @Override
    protected Ikon icono() {
        return Iconos.REPORTE_INVENTARIO;
    }

    @Override
    protected void armar() {
        exportar = new BotonExportar(this::documento, this::nombreArchivo, negocio);
        exportar.setDisable(true);
        encabezado().acciones().agregarNodo(exportar);

        kpiActivos = kpi("Insumos activos", Iconos.INSUMO, Tono.PRIMARIO);
        kpiBajo = kpi("Bajo stock", Iconos.ALERTA, Tono.ADVERTENCIA);
        kpiSin = kpi("Sin stock", Iconos.ERROR, Tono.PELIGRO);
        kpiValor = kpi("Valor del inventario", Iconos.REPORTE_INVENTARIO, Tono.EXITO);

        tablaInsumos = TablaDatos.<Insumo>nueva()
                .columnas(c -> c
                        .texto("Insumo", Insumo::nombre).principal().ordenable()
                        .stock("Stock", Insumo::stock, Insumo::minimo, Insumo::unidad).prioridad(1)
                        .cantidad("Mínimo", Insumo::minimo, Insumo::unidad).prioridad(3)
                        .moneda("Costo promedio", Insumo::costoPromedio).prioridad(2)
                        .moneda("Valor", Insumo::valor).ordenablePor(Insumo::valor)
                        .badge("Estado", Insumo::estado, LogicaReporteInventario::presentacion))
                .origen(OrigenLocal.de(() -> datos == null ? List.<Insumo>of()
                        : LogicaReporteInventario.filtrar(datos.insumos(), filtroBajo)))
                .id(Insumo::id)
                .sustantivo("insumo", "insumos")
                .vacio(vacioInsumos);
        vacioInsumos.getChildren().setAll(EstadoVacio.sinDatos(Iconos.INSUMO, "Aún no hay insumos activos",
                "Registra insumos en Inventario para ver su valor aquí.", null));
        soloBajo.valorProperty().addListener((o, a, b) -> {
            filtroBajo = b;
            actualizarInsumos();
        });
        agregar(PiezasReportes.tarjeta("Insumos", resumenInsumos, soloBajo, tablaInsumos.nodo()).sinPadding(),
                cols -> cols);

        tablaMovimientos = TablaDatos.<Movimiento>nueva()
                .columnas(c -> c
                        .fechaHora("Fecha", Movimiento::fecha).ancho(140).ordenable()
                        .texto("Insumo", Movimiento::insumo).principal()
                        .badge("Tipo", Movimiento::tipo).prioridad(2)
                        .cantidad("Cantidad", Movimiento::cantidad, Movimiento::unidad)
                        .texto("Valor", LogicaReporteInventario::textoValor).alinear(Alineacion.DERECHA)
                        .ordenablePor(Movimiento::valor)
                        .texto("Motivo", Movimiento::motivo).prioridad(3)
                        .texto("Usuario", Movimiento::usuario).prioridad(4))
                .origen(OrigenLocal.de(() -> datos == null ? List.<Movimiento>of() : datos.mermasYAjustes()))
                .sustantivo("movimiento", "movimientos")
                .vacio(vacioMovimientos);
        vacioMovimientos.getChildren().setAll(EstadoVacio.sinDatos(Iconos.MERMA, "Sin mermas ni ajustes",
                "No se registraron en este periodo.", null));
        totales.getStyleClass().add("dm-reporte__totales");
        VBox cuerpo = new VBox(Tokens.ESPACIO_SM, totales, tablaMovimientos.nodo());
        VBox.setVgrow(tablaMovimientos.nodo(), javafx.scene.layout.Priority.ALWAYS);
        agregar(PiezasReportes.tarjeta("Mermas y ajustes del periodo", resumenMovimientos, null, cuerpo),
                cols -> cols);
        cancelarAlOcultar(() -> {
            tablaInsumos.cancelar();
            tablaMovimientos.cancelar();
        });
    }

    @Override
    protected void cargar(RangoFechas.Rango rango) {
        if (rango == null) {
            return;
        }
        tarea(Tareas.ejecutar(
                () -> reportes.reporteInventario(new FiltroReporte(rango.desde(), rango.hasta()), false),
                this::mostrar));
    }

    private void mostrar(ReporteInventarioResponse r) {
        log.debug("Reporte de inventario {} a {}: {} insumos, {} movimientos", r.desde(), r.hasta(),
                r.insumos().size(), r.mermasYAjustes().size());
        datos = r;
        kpiActivos.setValor(r.kpis().activos());
        kpiBajo.setValor(r.kpis().bajoStock());
        kpiSin.setValor(r.kpis().sinStock());
        kpiValor.setValor(r.kpis().valorInventario(), Formato::moneda);
        kpiBajo.setAyuda(r.kpis().bajoStock() == 0 ? "Todo por encima del mínimo" : "Por debajo del mínimo");
        kpiSin.setAyuda(r.kpis().sinStock() == 0 ? "Sin faltantes" : "Stock agotado");
        kpiValor.setAyuda("Stock × costo promedio");
        exportar.setDisable(false);

        var t = r.totalesMovimientos();
        totales.getChildren().setAll(
                total("Mermas", Formato.moneda(t.mermas()), "texto-peligro"),
                total("Ajustes de entrada", Formato.moneda(t.ajustesEntrada()), "texto-exito"),
                total("Ajustes de salida", Formato.moneda(t.ajustesSalida()), "texto-advertencia"));
        boolean hay = !r.mermasYAjustes().isEmpty();
        totales.setVisible(hay);
        totales.setManaged(hay);
        resumenMovimientos.setText(LogicaReportes.periodo(r.desde(), r.hasta()) + " · "
                + LogicaReportes.contar(t.cantidad(), "movimiento", "movimientos")
                + (LogicaReporteInventario.hayEstimados(r.mermasYAjustes()) ? " · ~ valor estimado" : ""));
        conectarOActualizar();
    }

    private VBox total(String etiqueta, String valor, String estilo) {
        Label e = new Label(etiqueta);
        e.getStyleClass().addAll("texto-muted", "texto-pequeno");
        Label v = new Label(valor);
        v.getStyleClass().addAll("texto-etiqueta", estilo);
        return new VBox(2, e, v);
    }

    private void conectarOActualizar() {
        if (!tablasConectadas) {
            tablasConectadas = true;
            tablaInsumos.conectar();
            tablaMovimientos.conectar();
        } else {
            tablaMovimientos.recargar();
        }
        actualizarInsumos();
    }

    private void actualizarInsumos() {
        ReporteInventarioResponse r = datos;
        if (r == null) {
            return;
        }
        int mostrados = LogicaReporteInventario.filtrar(r.insumos(), filtroBajo).size();
        resumenInsumos.setText(LogicaReporteInventario.resumenInsumos(mostrados, r.insumos().size()));
        vacioInsumos.getChildren().setAll(filtroBajo && !r.insumos().isEmpty()
                ? EstadoVacio.sinDatos(Iconos.CHECK, "Todo en orden", "Ningún insumo está bajo su mínimo.", null)
                : EstadoVacio.sinDatos(Iconos.INSUMO, "Aún no hay insumos activos",
                        "Registra insumos en Inventario para ver su valor aquí.", null));
        if (tablasConectadas) {
            tablaInsumos.recargar();
        }
    }

    private com.domina.erp.ui.infra.exportacion.DocumentoReporte documento() {
        var usuario = sesion.getUsuario();
        String quien = usuario == null ? null : usuario.nombres() + " " + usuario.apellidos();
        return LogicaReporteInventario.documento(datos, filtroBajo, quien, LocalDateTime.now());
    }

    private String nombreArchivo() {
        ReporteInventarioResponse r = datos;
        return r == null ? "reporte-inventario" : LogicaReportes.nombreArchivo("reporte-inventario", r.desde(), r.hasta());
    }
}
