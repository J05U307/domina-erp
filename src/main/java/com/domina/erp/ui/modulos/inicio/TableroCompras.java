package com.domina.erp.ui.modulos.inicio;

import com.domina.erp.compras.controller.CompraController;
import com.domina.erp.compras.dto.CompraFiltro;
import com.domina.erp.compras.dto.CompraResumenResponse;
import com.domina.erp.compras.entity.EstadoCompra;
import com.domina.erp.inventario.controller.InsumoController;
import com.domina.erp.inventario.dto.InsumoFiltro;
import com.domina.erp.inventario.dto.InsumoResponse;
import com.domina.erp.reportes.controller.ReporteController;
import com.domina.erp.reportes.dto.FiltroReporte;
import com.domina.erp.seguridad.Roles;
import com.domina.erp.shared.enums.Estado;
import com.domina.erp.ui.componentes.basicos.Badge;
import com.domina.erp.ui.componentes.basicos.Boton;
import com.domina.erp.ui.componentes.basicos.Tono;
import com.domina.erp.ui.componentes.bloques.TarjetaKpi;
import com.domina.erp.ui.infra.Formato;
import com.domina.erp.ui.infra.Tareas;
import com.domina.erp.ui.modulos.compras.AbrirCompra;
import com.domina.erp.ui.modulos.inicio.LogicaInicio.Bloque;
import com.domina.erp.ui.shell.FiltroInicial;
import com.domina.erp.ui.shell.PaginaMenu;
import com.domina.erp.ui.tema.Iconos;
import com.domina.erp.ui.tema.Tokens;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Inicio de COMPRAS: insumos por reponer (con "Registrar compra", que abre una compra nueva con el
 * insumo) y una tarjeta "Compras" con los borradores pendientes y las últimas confirmadas; KPIs de bajo/sin stock, borradores y
 * lo comprado en el mes ({@code ReporteController.reporteCompras}).
 */
final class TableroCompras extends TableroRol {

    private static final Logger log = LoggerFactory.getLogger(TableroCompras.class);
    static final int MUESTRA_BAJO_STOCK = 100;

    private final InsumoController insumos;
    private final CompraController compras;
    private final ReporteController reportes;

    private final TarjetaKpi kpiBajo;
    private final TarjetaKpi kpiSin;
    private final TarjetaKpi kpiBorradores;
    private final TarjetaKpi kpiMes;
    private final TarjetaInicio bajo;
    private final TarjetaInicio recientes;

    record Datos(long bajo, long sin, List<InsumoResponse> primeros, long borradores,
                 List<CompraResumenResponse> listaBorradores, List<CompraResumenResponse> ultimas,
                 BigDecimal mes, long comprasMes) {
    }

    TableroCompras(Contexto ctx, InsumoController insumos, CompraController compras, ReporteController reportes) {
        super(ctx, Roles.COMPRAS, null);
        this.insumos = insumos;
        this.compras = compras;
        this.reportes = reportes;
        kpiBajo = kpi("Bajo stock", Iconos.ALERTA, Tono.ADVERTENCIA)
                .alPulsar(() -> ir(PaginaMenu.INSUMOS, FiltroInicial.bajoStock()));
        kpiSin = kpi("Sin stock", Iconos.ERROR, Tono.PELIGRO)
                .alPulsar(() -> ir(PaginaMenu.INSUMOS, FiltroInicial.bajoStock()));
        kpiBorradores = kpi("Compras en borrador", Iconos.COMPRA, Tono.INFO)
                .alPulsar(() -> ir(PaginaMenu.COMPRAS, FiltroInicial.comprasBorrador()));
        kpiMes = kpi("Comprado este mes", Iconos.EFECTIVO, Tono.PRIMARIO)
                .alPulsar(() -> ir(PaginaMenu.REPORTE_COMPRAS));
        bajo = bloque(Bloque.BAJO_STOCK, "Insumos por reponer");
        recientes = bloque(Bloque.COMPRAS_RECIENTES, "Compras");
    }

    @Override
    protected void leer(boolean primeraVez) {
        LocalDate hoy = LocalDate.now();
        ctx.registrar().accept(Tareas.ejecutar(() -> {
            Page<InsumoResponse> p = insumos.listar(new InsumoFiltro(null, Estado.ACTIVO, true),
                    PageRequest.of(0, MUESTRA_BAJO_STOCK, Sort.by("stockActual", "nombre")));
            PageRequest pocas = PageRequest.of(0, LogicaInicio.FILAS_SECCION, Sort.by(Sort.Direction.DESC, "fecha"));
            List<CompraResumenResponse> b = compras.listar(
                    new CompraFiltro(null, null, null, EstadoCompra.EN_PROCESO, null), pocas).getContent();
            List<CompraResumenResponse> u = compras.listar(
                    new CompraFiltro(null, null, null, EstadoCompra.CONFIRMADA, null), pocas).getContent();
            var mes = reportes.reporteCompras(new FiltroReporte(hoy.withDayOfMonth(1), hoy, null)).kpis();
            return new Datos(p.getTotalElements(), LogicaInicio.contarSinStock(p.getContent()),
                    p.getContent().stream().limit(LogicaInicio.FILAS).toList(), compras.contarBorradores(), b, u,
                    mes.total(), mes.cantidad());
        }, this::pintar, e -> {
            log.warn("No se pudo cargar el Inicio de compras", Tareas.desenvolver(e));
            pintarError(List.of(kpiBajo, kpiSin, kpiBorradores, kpiMes));
        }));
    }

    void pintar(Datos d) {
        kpiBajo.setValor(d.bajo());
        kpiBajo.setAyuda(d.bajo() == 0 ? "Todo sobre el mínimo" : "En o bajo el mínimo");
        kpiSin.setValor(d.sin());
        kpiSin.setAyuda(d.sin() == 0 ? null : "Reponer cuanto antes", Tono.PELIGRO);
        kpiBorradores.setValor(d.borradores());
        kpiBorradores.setAyuda(d.borradores() == 0 ? null : "Sin confirmar");
        kpiMes.setValor(d.mes(), Formato::moneda);
        kpiMes.setAyuda(d.comprasMes() == 1 ? "1 compra confirmada" : d.comprasMes() + " compras confirmadas");

        pintarBajoStock(bajo, d.bajo(), d.primeros(), true);
        pintarCompras(d.borradores(), d.listaBorradores(), d.ultimas());
        ctx.avisos().accept(LogicaInicio.avisosInventario(d.sin(), d.borradores(), Roles.COMPRAS));
        ctx.actualizado().run();
    }

    /** Una tarjeta con dos secciones: borradores (pendientes) y últimas confirmadas. */
    private void pintarCompras(long totalBorradores, List<CompraResumenResponse> borr, List<CompraResumenResponse> conf) {
        if (borr.isEmpty() && conf.isEmpty()) {
            recientes.derecha();
            recientes.pie(null);
            recientes.vacio(Iconos.COMPRA, "Aún no hay compras",
                    "Registra la primera para subir el stock y calcular el costo promedio.",
                    Boton.secundario("Registrar compra", Iconos.MAS)
                            .alPulsar(() -> ir(PaginaMenu.COMPRAS, AbrirCompra.nueva())));
            return;
        }
        recientes.derecha(totalBorradores > 0
                ? Badge.de(totalBorradores == 1 ? "1 borrador" : totalBorradores + " borradores", Tono.INFO)
                : Badge.de("Sin borradores", Tono.EXITO));
        VBox secciones = new VBox(Tokens.ESPACIO_MD);
        if (!borr.isEmpty()) {
            secciones.getChildren().add(seccion("En borrador · el stock sube al confirmar",
                    filasCompras(borr, Tono.INFO)));
        }
        if (!conf.isEmpty()) {
            secciones.getChildren().add(seccion("Últimas confirmadas", filasCompras(conf, Tono.EXITO)));
        }
        recientes.contenido(secciones);
        recientes.pie(null, totalBorradores > 0
                        ? PiezasInicio.enlace("Ver borradores", () -> ir(PaginaMenu.COMPRAS, FiltroInicial.comprasBorrador()))
                        : PiezasInicio.enlace("Ver compras", () -> ir(PaginaMenu.COMPRAS)));
    }

    private static VBox seccion(String titulo, List<Node> filas) {
        Label t = new Label(titulo);
        t.getStyleClass().add("dm-inicio__seccion");
        if (!filas.isEmpty()) {
            filas.get(filas.size() - 1).getStyleClass().add("dm-inicio__fila--ultima");
        }
        VBox v = new VBox(2, t);
        v.getChildren().addAll(filas);
        return v;
    }

    private List<Node> filasCompras(List<CompraResumenResponse> lista, Tono tono) {
        List<Node> filas = new ArrayList<>();
        for (CompraResumenResponse c : lista) {
            String doc = c.numeroDocumento() == null || c.numeroDocumento().isBlank() ? ""
                    : " · " + Formato.legible(c.tipoDocumento()) + " " + c.numeroDocumento();
            filas.add(PiezasInicio.fila(PiezasInicio.icono(Iconos.COMPRA, tono),
                    c.proveedor() == null ? "Sin proveedor" : c.proveedor(), Formato.fechaHora(c.fecha()) + doc,
                    PiezasInicio.monto(Formato.moneda(c.total()), null),
                    () -> ir(PaginaMenu.COMPRAS, AbrirCompra.existente(c.id()))));
        }
        return filas;
    }
}
