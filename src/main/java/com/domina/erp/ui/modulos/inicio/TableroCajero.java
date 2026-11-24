package com.domina.erp.ui.modulos.inicio;

import com.domina.erp.caja.controller.CajaController;
import com.domina.erp.caja.dto.EstadoCajaResponse;
import com.domina.erp.caja.dto.SesionCajaResponse;
import com.domina.erp.seguridad.Roles;
import com.domina.erp.ui.componentes.basicos.Badge;
import com.domina.erp.ui.componentes.basicos.Boton;
import com.domina.erp.ui.componentes.basicos.Tono;
import com.domina.erp.ui.componentes.bloques.TarjetaKpi;
import com.domina.erp.ui.infra.Formato;
import com.domina.erp.ui.infra.Tareas;
import com.domina.erp.ui.modulos.caja.EstadoCajaObservable;
import com.domina.erp.ui.modulos.inicio.LogicaInicio.Bloque;
import com.domina.erp.ui.modulos.ventas.ModalDetalleVenta;
import com.domina.erp.ui.shell.PaginaMenu;
import com.domina.erp.ui.tema.Iconos;
import com.domina.erp.ui.tema.Tokens;
import com.domina.erp.ventas.controller.VentaController;
import com.domina.erp.ventas.dto.ResumenVentasResponse;
import com.domina.erp.ventas.dto.VentaFiltro;
import com.domina.erp.ventas.dto.VentaResumenResponse;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Inicio del CAJERO: sus ventas de hoy (total, cantidad y ticket promedio; el backend ya filtra
 * por usuario), el estado de la caja de esta PC con su acción (abrir, elegir o ir a caja) y sus
 * últimas 5 ventas de hoy (clic → {@link ModalDetalleVenta}).
 */
final class TableroCajero extends TableroRol {

    private static final Logger log = LoggerFactory.getLogger(TableroCajero.class);

    private final CajaController caja;
    private final EstadoCajaObservable estadoCaja;
    private final VentaController ventas;

    private final TarjetaKpi kpiTotal;
    private final TarjetaKpi kpiVentas;
    private final TarjetaKpi kpiTicket;
    private final TarjetaInicio miCaja;
    private final TarjetaInicio ultimas;

    record Datos(EstadoCajaResponse estado, SesionCajaResponse sesion, ResumenVentasResponse resumen,
                 List<VentaResumenResponse> ultimas) {
    }

    TableroCajero(Contexto ctx, CajaController caja, EstadoCajaObservable estadoCaja, VentaController ventas) {
        super(ctx, Roles.CAJERO, null);
        this.caja = caja;
        this.estadoCaja = estadoCaja;
        this.ventas = ventas;
        kpiTotal = kpi("Mis ventas de hoy", Iconos.EFECTIVO, Tono.PRIMARIO)
                .alPulsar(() -> ir(PaginaMenu.HISTORIAL_VENTAS));
        kpiVentas = kpi("N.º de ventas", Iconos.TICKET, Tono.INFO).alPulsar(() -> ir(PaginaMenu.HISTORIAL_VENTAS));
        kpiTicket = kpi("Ticket promedio", Iconos.POS, Tono.INFO);
        miCaja = bloque(Bloque.MI_CAJA, "Mi caja");
        ultimas = bloque(Bloque.MIS_VENTAS, "Mis últimas ventas").subtitulo("Hoy");
    }

    @Override
    protected void leer(boolean primeraVez) {
        LocalDate hoy = LocalDate.now();
        ctx.registrar().accept(Tareas.ejecutar(() -> {
            EstadoCajaResponse e = caja.estado();
            SesionCajaResponse s = e.abierta() ? caja.sesionActual().orElse(null) : null;
            ResumenVentasResponse r = ventas.resumenHoy();
            List<VentaResumenResponse> u = ventas.listar(new VentaFiltro(hoy, hoy, null, null, null, null),
                    PageRequest.of(0, LogicaInicio.FILAS, Sort.by(Sort.Direction.DESC, "fecha"))).getContent();
            return new Datos(e, s, r, u);
        }, this::pintar, e -> {
            log.warn("No se pudo cargar el Inicio del cajero", Tareas.desenvolver(e));
            pintarError(List.of(kpiTotal, kpiVentas, kpiTicket));
        }));
    }

    void pintar(Datos d) {
        estadoCaja.publicar(d.estado());
        long cantidad = d.resumen() == null ? 0 : d.resumen().cantidad();
        BigDecimal total = d.resumen() == null || d.resumen().total() == null ? BigDecimal.ZERO : d.resumen().total();
        kpiTotal.setValor(total, Formato::moneda);
        kpiTotal.setAyuda(cantidad == 0 ? "Aún no hay ventas hoy" : "Solo tus ventas confirmadas");
        kpiVentas.setValor(cantidad);
        kpiVentas.setAyuda(LogicaInicio.ayudaVentas(cantidad));
        kpiTicket.setValor(LogicaInicio.ticketPromedio(total, cantidad), Formato::moneda);
        kpiTicket.setAyuda(cantidad == 0 ? null : "Por venta");
        pintarCaja(d.estado(), d.sesion());
        pintarUltimas(d.ultimas());
        EstadoCajaResponse e = d.estado();
        ctx.avisos().accept(LogicaInicio.avisosCajero(e.abierta() && e.abiertaDesdeOtroDia(),
                e.caja() == null ? null : e.caja().nombre(), e.fechaApertura(), LocalDate.now()));
        ctx.actualizado().run();
    }

    private void pintarCaja(EstadoCajaResponse e, SesionCajaResponse s) {
        miCaja.pie(null);
        if (!e.configurada()) {
            miCaja.derecha(Badge.de("Sin elegir", Tono.NEUTRO));
            miCaja.vacio(Iconos.CAJA, "Esta PC aún no tiene caja",
                    "Elige con qué caja trabaja esta PC para poder vender.",
                    Boton.primario("Elegir caja", Iconos.CAJA).alPulsar(() -> ir(PaginaMenu.CAJA_APERTURA)));
            return;
        }
        String nombre = e.caja() == null ? "La caja" : e.caja().nombre();
        if (!e.abierta() || s == null) {
            miCaja.derecha(Badge.de("Cerrada", Tono.NEUTRO));
            miCaja.vacio(Iconos.CAJA, nombre + " está cerrada",
                    "Ábrela con el efectivo inicial para empezar a vender.",
                    Boton.primario("Abrir caja", Iconos.CAJA).alPulsar(() -> ir(PaginaMenu.CAJA_APERTURA)));
            return;
        }
        boolean otroDia = e.abiertaDesdeOtroDia();
        miCaja.derecha(Badge.de(otroDia ? "Abierta desde otro día" : "Abierta", otroDia ? Tono.ADVERTENCIA : Tono.EXITO));
        Label etiqueta = new Label("Efectivo esperado");
        etiqueta.getStyleClass().add("dm-inicio__caja-etiqueta");
        Label monto = new Label(Formato.moneda(s.montoEsperado()));
        monto.getStyleClass().add("dm-inicio__caja-monto");
        Label desde = new Label(nombre + " · " + LogicaInicio.textoDesde(s.fechaApertura(), LocalDate.now()));
        desde.getStyleClass().add("dm-inicio__fila-detalle");
        VBox cifra = new VBox(2, etiqueta, monto, desde);

        VBox detalle = new VBox(Tokens.ESPACIO_SM,
                renglon("Monto inicial", s.montoInicial(), null),
                renglon("Ventas en efectivo", s.totalVentasEfectivo(), "+"),
                renglon("Ingresos", s.totalIngresos(), "+"),
                renglon("Egresos", s.totalEgresos(), "−"));
        detalle.getStyleClass().add("dm-inicio__caja-otros");
        HBox otros = renglon("Yape, Plin y tarjeta (aparte del efectivo)", s.totalOtrosMedios(), null);
        miCaja.contenido(new VBox(Tokens.ESPACIO_MD, cifra, detalle, otros));
        miCaja.pie(null, PiezasInicio.enlace("Movimientos", () -> ir(PaginaMenu.CAJA_MOVIMIENTOS)),
                PiezasInicio.enlace("Ir a caja", () -> ir(PaginaMenu.CAJA_APERTURA)));
    }

    private static HBox renglon(String texto, BigDecimal valor, String signo) {
        Label t = new Label(texto);
        t.getStyleClass().add("dm-inicio__caja-etiqueta");
        Label v = new Label((signo == null ? "" : signo + " ") + Formato.moneda(valor == null ? BigDecimal.ZERO : valor));
        v.getStyleClass().add("texto-secundario");
        Region r = new Region();
        HBox.setHgrow(r, Priority.ALWAYS);
        HBox h = new HBox(t, r, v);
        h.setAlignment(Pos.CENTER_LEFT);
        return h;
    }

    private void pintarUltimas(List<VentaResumenResponse> lista) {
        if (lista.isEmpty()) {
            ultimas.pie(null);
            ultimas.vacio(Iconos.TICKET, "Aún no hay ventas hoy",
                    "Cuando cobres en el Punto de Venta, tus ventas aparecerán aquí.",
                    Boton.secundario("Nueva venta", Iconos.POS).alPulsar(() -> ir(PaginaMenu.POS_VENTAS)));
            return;
        }
        List<Long> ids = lista.stream().map(VentaResumenResponse::id).toList();
        List<Node> filas = new ArrayList<>();
        for (VentaResumenResponse v : lista) {
            String detalle = Formato.hora(v.fecha()) + " · " + (v.medios() == null ? "" : v.medios())
                    + (v.cliente() == null || v.cliente().isBlank() ? "" : " · " + v.cliente());
            filas.add(PiezasInicio.fila(PiezasInicio.icono(Iconos.TICKET, Tono.PRIMARIO),
                    "Ticket N.º " + String.format("%06d", v.id()), detalle,
                    PiezasInicio.monto(Formato.moneda(v.total()), null),
                    () -> ctx.registrar().accept(ModalDetalleVenta.abrir(ventas, v.id(), ids))));
        }
        ultimas.filas(filas);
        ultimas.pie(null, PiezasInicio.enlace("Ver historial", () -> ir(PaginaMenu.HISTORIAL_VENTAS)));
    }
}
