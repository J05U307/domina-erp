package com.domina.erp.ui.modulos.inicio;

import com.domina.erp.inventario.controller.InsumoController;
import com.domina.erp.reportes.controller.ReporteController;
import com.domina.erp.reportes.dto.InicioAdminResponse;
import com.domina.erp.reportes.dto.InicioAdminResponse.CajaAbierta;
import com.domina.erp.reportes.dto.ReporteInventarioResponse;
import com.domina.erp.reportes.dto.ReporteVentasResponse;
import com.domina.erp.seguridad.Roles;
import com.domina.erp.ui.componentes.basicos.Badge;
import com.domina.erp.ui.componentes.basicos.Boton;
import com.domina.erp.ui.componentes.basicos.Tamano;
import com.domina.erp.ui.componentes.basicos.Tono;
import com.domina.erp.ui.componentes.bloques.BarraStock;
import com.domina.erp.ui.componentes.bloques.TarjetaKpi;
import com.domina.erp.ui.infra.Errores;
import com.domina.erp.ui.infra.Formato;
import com.domina.erp.ui.infra.Tareas;
import com.domina.erp.ui.modulos.compras.AbrirCompra;
import com.domina.erp.ui.modulos.inicio.LogicaInicio.Bloque;
import com.domina.erp.ui.plantillas.Graficos;
import com.domina.erp.ui.shell.FiltroInicial;
import com.domina.erp.ui.shell.PaginaMenu;
import com.domina.erp.ui.tema.Iconos;
import com.domina.erp.ui.tema.Tokens;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.chart.BarChart;
import javafx.scene.layout.HBox;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * Inicio del ADMINISTRADOR, todo con {@code ReporteController.resumenInicio()}: KPIs de hoy
 * (vendido con variación vs. ayer, n.º de ventas, ticket promedio y ganancia con margen), ventas de
 * los últimos 7 días, cajas abiertas ahora, más vendidos (de hoy o de 7 días), insumos por reponer
 * y accesos a los reportes.
 */
final class TableroAdmin extends TableroRol {

    private static final Logger log = LoggerFactory.getLogger(TableroAdmin.class);
    private static final String TENUE = "dm-grafico__barra--tenue";
    private static final Function<Number, String> SOLES = n -> Formato.moneda(new BigDecimal(n.toString()));

    private final ReporteController reportes;
    private final InsumoController insumos;

    private final TarjetaKpi kpiTotal;
    private final TarjetaKpi kpiVentas;
    private final TarjetaKpi kpiTicket;
    private final TarjetaKpi kpiGanancia;
    private final TarjetaInicio semana;
    private final TarjetaInicio cajas;
    private final TarjetaInicio top;
    private final TarjetaInicio bajo;
    private final BarChart<String, Number> grafico;

    TableroAdmin(Contexto ctx, ReporteController reportes, InsumoController insumos) {
        super(ctx, Roles.ADMINISTRADOR, "Reportes e historial");
        this.reportes = reportes;
        this.insumos = insumos;
        kpiTotal = kpi("Vendido hoy", Iconos.EFECTIVO, Tono.PRIMARIO).alPulsar(() -> ir(PaginaMenu.REPORTE_VENTAS));
        kpiVentas = kpi("N.º de ventas", Iconos.TICKET, Tono.INFO).alPulsar(() -> ir(PaginaMenu.HISTORIAL_VENTAS));
        kpiTicket = kpi("Ticket promedio", Iconos.POS, Tono.INFO);
        kpiGanancia = kpi("Ganancia de hoy", Iconos.EXITO, Tono.EXITO).alPulsar(() -> ir(PaginaMenu.REPORTE_VENTAS));

        grafico = Graficos.barras(SOLES);
        grafico.setPrefHeight(180);
        grafico.setMinHeight(160);
        semana = bloque(Bloque.VENTAS_SEMANA, "Ventas de los últimos 7 días")
                .derecha(PiezasInicio.enlace("Reporte de ventas", () -> ir(PaginaMenu.REPORTE_VENTAS)));
        cajas = bloque(Bloque.CAJAS_ABIERTAS, "Cajas abiertas ahora");
        top = bloque(Bloque.TOP_PRODUCTOS, "Más vendidos");
        bajo = bloque(Bloque.BAJO_STOCK, "Insumos por reponer");
    }

    @Override
    protected void leer(boolean primeraVez) {
        ctx.registrar().accept(Tareas.ejecutar(reportes::resumenInicio, this::pintar, e -> {
            log.warn("No se pudo cargar el Inicio del administrador", Tareas.desenvolver(e));
            pintarError(List.of(kpiTotal, kpiVentas, kpiTicket, kpiGanancia));
        }));
    }

    void pintar(InicioAdminResponse r) {
        InicioAdminResponse.Hoy h = r.hoy();
        kpiTotal.setValor(h.total(), Formato::moneda);
        kpiTotal.setAyuda(LogicaInicio.textoVariacion(r.variacionPct()), LogicaInicio.tonoVariacion(r.variacionPct()));
        kpiVentas.setValor(h.ventas());
        kpiVentas.setAyuda(LogicaInicio.ayudaVentas(h.ventas()));
        kpiTicket.setValor(h.ticketPromedio(), Formato::moneda);
        kpiTicket.setAyuda(r.totalAyer() == null || r.totalAyer().signum() <= 0 ? "Por venta"
                : "Ayer se vendió " + Formato.moneda(r.totalAyer()));
        kpiGanancia.setValor(h.ganancia(), Formato::moneda);
        kpiGanancia.setAyuda(LogicaInicio.ayudaGanancia(h.ganancia(), h.total(), h.gananciaEstimada()),
                h.gananciaEstimada() ? Tono.ADVERTENCIA : Tono.NEUTRO);

        pintarSemana(r.ultimos7Dias());
        pintarCajas(r.cajasAbiertas());
        pintarTop(r.topProductos(), r.topDeSieteDias());
        pintarBajo(r.bajoStock(), r.primerosBajoStock());
        ctx.avisos().accept(LogicaInicio.avisosAdmin(r));
        ctx.actualizado().run();
    }

    private void pintarSemana(List<ReporteVentasResponse.Dia> dias) {
        List<String> etiquetas = LogicaInicio.etiquetasDias(dias.stream().map(ReporteVentasResponse.Dia::fecha).toList(),
                LocalDate.now());
        Map<String, Number> serie = new LinkedHashMap<>();
        BigDecimal total = BigDecimal.ZERO;
        long ventas = 0;
        for (int i = 0; i < dias.size(); i++) {
            serie.put(etiquetas.get(i), dias.get(i).total());
            total = total.add(dias.get(i).total() == null ? BigDecimal.ZERO : dias.get(i).total());
            ventas += dias.get(i).cantidad();
        }
        semana.subtitulo(ventas == 0 ? null
                : Formato.moneda(total) + " en " + (ventas == 1 ? "1 venta" : ventas + " ventas") + " · hoy resaltado");
        if (ventas == 0) {
            semana.vacio(Iconos.REPORTE, "Aún no hay ventas esta semana",
                    "Cuando se cobre en el Punto de Venta, aquí verás cómo va cada día.",
                    Boton.secundario("Ir al Punto de Venta", Iconos.POS).alPulsar(() -> ir(PaginaMenu.POS_VENTAS)));
            return;
        }
        var datos = Graficos.serie("Ventas", serie);
        Graficos.datos(grafico, datos);
        // Hoy en color pleno; los días anteriores, atenuados.
        for (int i = 0; i < datos.getData().size(); i++) {
            atenuar(datos.getData().get(i), i < datos.getData().size() - 1);
        }
        semana.contenidoElastico(grafico);
    }

    private void pintarCajas(List<CajaAbierta> abiertas) {
        if (abiertas.isEmpty()) {
            cajas.derecha();
            cajas.subtitulo(null);
            cajas.pie(null);
            cajas.vacio(Iconos.CAJA, "No hay cajas abiertas",
                    "Abre una caja para empezar a vender.",
                    Boton.secundario("Ir a caja", Iconos.CAJA).alPulsar(() -> ir(PaginaMenu.CAJA_APERTURA)));
            return;
        }
        cajas.derecha(Badge.de(abiertas.size() == 1 ? "1 abierta" : abiertas.size() + " abiertas", Tono.EXITO));
        cajas.subtitulo("Efectivo esperado en cada una");
        LocalDate hoy = LocalDate.now();
        List<Node> filas = new ArrayList<>();
        for (CajaAbierta c : abiertas) {
            String detalle = c.usuario() + " · " + LogicaInicio.textoDesde(c.desde(), hoy);
            filas.add(PiezasInicio.fila(PiezasInicio.icono(Iconos.CAJA, c.deOtroDia() ? Tono.ADVERTENCIA : Tono.EXITO),
                    c.caja(), detalle, PiezasInicio.monto(Formato.moneda(c.esperado()), c.deOtroDia() ? "De otro día" : null),
                    () -> ir(PaginaMenu.CAJA_APERTURA)));
        }
        cajas.filas(filas);
        cajas.pie(abiertas.size() > 1 ? "Total esperado " + Formato.moneda(LogicaInicio.totalEsperado(abiertas)) : null,
                PiezasInicio.enlace("Movimientos de caja", () -> ir(PaginaMenu.CAJA_MOVIMIENTOS)));
    }

    private void pintarTop(List<ReporteVentasResponse.Producto> productos, boolean deSieteDias) {
        top.subtitulo(LogicaInicio.subtituloTop(deSieteDias));
        if (productos.isEmpty()) {
            top.pie(null);
            top.vacio(Iconos.PRODUCTO, "Aún no hay productos vendidos",
                    "Los más pedidos de hoy aparecerán aquí.", null);
            return;
        }
        BigDecimal max = productos.stream().map(ReporteVentasResponse.Producto::unidades)
                .filter(java.util.Objects::nonNull).max(BigDecimal::compareTo).orElse(BigDecimal.ONE);
        List<Node> filas = new ArrayList<>();
        int i = 1;
        for (ReporteVentasResponse.Producto p : productos.stream().limit(LogicaInicio.FILAS).toList()) {
            String nombre = p.variante() == null || p.variante().isBlank() || p.variante().equalsIgnoreCase(p.producto())
                    ? p.producto() : p.producto() + " · " + p.variante();
            HBox derecha = new HBox(Tokens.ESPACIO_MD, PiezasInicio.barra(LogicaInicio.proporcion(p.unidades(), max)),
                    PiezasInicio.monto(Formato.moneda(p.importe()), Formato.cantidad(p.unidades()) + " u."));
            derecha.setAlignment(Pos.CENTER_RIGHT);
            filas.add(PiezasInicio.fila(PiezasInicio.puesto(i++), nombre, p.categoria(), derecha, null));
        }
        top.filas(filas);
        top.pie(null, PiezasInicio.enlace("Ver reporte de ventas", () -> ir(PaginaMenu.REPORTE_VENTAS)));
    }

    private void pintarBajo(long total, List<ReporteInventarioResponse.Insumo> primeros) {
        if (total == 0 || primeros.isEmpty()) {
            bajo.derecha();
            bajo.subtitulo(null);
            bajo.pie(null);
            bajo.vacio(Iconos.EXITO, "Todo en orden", "Ningún insumo está por debajo de su mínimo.", null);
            return;
        }
        bajo.derecha(Badge.de(String.valueOf(total), Tono.ADVERTENCIA));
        bajo.subtitulo("Stock actual frente al mínimo");
        List<Node> filas = new ArrayList<>();
        for (ReporteInventarioResponse.Insumo i : primeros.stream().limit(LogicaInicio.FILAS).toList()) {
            BarraStock barra = new BarraStock();
            barra.mostrar(i.stock(), i.minimo(), i.unidad(), true);
            Boton comprar = Boton.icono(Iconos.COMPRA, "Registrar compra de " + i.nombre()).tamano(Tamano.SM)
                    .alPulsar(() -> registrarCompra(i.id()));
            HBox derecha = new HBox(Tokens.ESPACIO_SM, barra, comprar);
            derecha.setAlignment(Pos.CENTER_RIGHT);
            filas.add(PiezasInicio.fila(null, i.nombre(), "Mínimo " + Formato.cantidad(i.minimo(), i.unidad()),
                    derecha, null));
        }
        bajo.filas(filas);
        bajo.pie(total > LogicaInicio.FILAS ? "Y " + (total - LogicaInicio.FILAS) + " más" : null,
                PiezasInicio.enlace(LogicaInicio.textoVerTodos(total),
                        () -> ir(PaginaMenu.INSUMOS, FiltroInicial.bajoStock())));
    }

    private static void atenuar(javafx.scene.chart.XYChart.Data<String, Number> d, boolean tenue) {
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
            javafx.application.Platform.runLater(aplicar);
        }
    }

    /** Abre una compra nueva con el insumo (la compra necesita el insumo completo). */
    private void registrarCompra(Long idInsumo) {
        ctx.registrar().accept(Tareas.ejecutar(() -> insumos.obtener(idInsumo),
                i -> ir(PaginaMenu.COMPRAS, AbrirCompra.conInsumo(i)), Errores::mostrar));
    }
}
