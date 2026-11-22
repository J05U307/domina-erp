package com.domina.erp.ui.modulos.caja;

import com.domina.erp.caja.controller.CajaController;
import com.domina.erp.caja.dto.MovimientoCajaFiltro;
import com.domina.erp.caja.dto.MovimientoCajaResponse;
import com.domina.erp.caja.dto.SesionCajaResumenResponse;
import com.domina.erp.caja.entity.EstadoSesionCaja;
import com.domina.erp.caja.entity.TipoMovimientoCaja;
import com.domina.erp.ui.componentes.basicos.Badge;
import com.domina.erp.ui.componentes.basicos.Boton;
import com.domina.erp.ui.componentes.basicos.EstadoBadge;
import com.domina.erp.ui.componentes.basicos.Tono;
import com.domina.erp.ui.componentes.bloques.BarraFiltros;
import com.domina.erp.ui.componentes.bloques.EncabezadoPagina;
import com.domina.erp.ui.componentes.bloques.Paginador;
import com.domina.erp.ui.componentes.entradas.ComboEnum;
import com.domina.erp.ui.componentes.entradas.RangoFechas;
import com.domina.erp.ui.componentes.entradas.SegmentedControl;
import com.domina.erp.ui.componentes.overlays.Drawer;
import com.domina.erp.ui.componentes.tabla.ConfigColumnas;
import com.domina.erp.ui.componentes.tabla.OrigenServidor;
import com.domina.erp.ui.componentes.tabla.TablaDatos;
import com.domina.erp.ui.infra.Formato;
import com.domina.erp.ui.infra.Tareas;
import com.domina.erp.ui.plantillas.PantallaBase;
import com.domina.erp.ui.shell.PaginaMenu;
import com.domina.erp.ui.shell.Pantalla;
import com.domina.erp.ui.tema.Iconos;
import com.domina.erp.ui.tema.Tokens;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Lazy;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

/**
 * Movimientos de caja (doc 12 · 09-5 tarea 4.3; doc 06 §4.2). Solo consulta,
 * con paginación en el servidor y dos vistas conmutables:
 * <ul>
 *   <li><b>Movimientos</b>: ingresos y egresos manuales (por defecto "Hoy").</li>
 *   <li><b>Sesiones</b>: historial de aperturas y cierres; clic en una fila abre
 *       un {@link Drawer} con el detalle (observación del cierre incluida) y los
 *       movimientos de esa sesión.</li>
 * </ul>
 * Permisos: ADMINISTRADOR y CAJERO (lectura).
 *
 * <p>No usa {@code PantallaLista} porque aloja dos tablas; combina los mismos
 * componentes ({@link BarraFiltros}, {@link TablaDatos}, {@link Paginador}).</p>
 */
@Component
@Lazy
@Pantalla(PaginaMenu.CAJA_MOVIMIENTOS)
public class PantallaMovimientosCaja extends PantallaBase {

    private static final Logger log = LoggerFactory.getLogger(PantallaMovimientosCaja.class);

    private enum Vista {
        MOVIMIENTOS("Movimientos"), SESIONES("Sesiones");

        private final String texto;

        Vista(String texto) {
            this.texto = texto;
        }
    }

    private final CajaController caja;

    private TablaDatos<MovimientoCajaResponse> tablaMovimientos;
    private TablaDatos<SesionCajaResumenResponse> tablaSesiones;
    private Paginador paginadorMovimientos;
    private Paginador paginadorSesiones;
    private BarraFiltros filtrosMovimientos;
    private BarraFiltros filtrosSesiones;
    private final SegmentedControl<Vista> selector = SegmentedControl.de(List.of(Vista.values()), v -> v.texto);

    public PantallaMovimientosCaja(CajaController caja) {
        this.caja = caja;
    }

    @Override
    public PaginaMenu pagina() {
        return PaginaMenu.CAJA_MOVIMIENTOS;
    }

    @Override
    protected Node construir() {
        EncabezadoPagina encabezado = new EncabezadoPagina(PaginaMenu.CAJA_MOVIMIENTOS.titulo());
        encabezado.setSubtitulo("Ingresos, egresos y sesiones de caja (solo consulta)");
        StackPane icono = new StackPane(Iconos.crear(Iconos.MOVIMIENTOS_CAJA, Tokens.ICONO_MD));
        icono.getStyleClass().add("dm-pagina__icono");
        icono.setMinSize(40, 40);
        icono.setMaxSize(40, 40);
        encabezado.setInicio(icono);

        VBox panelMovimientos = panelMovimientos();
        VBox panelSesiones = panelSesiones();
        panelSesiones.setVisible(false);
        panelSesiones.setManaged(false);
        selector.valorProperty().addListener((o, a, v) -> {
            boolean movs = v == Vista.MOVIMIENTOS;
            panelMovimientos.setVisible(movs);
            panelMovimientos.setManaged(movs);
            panelSesiones.setVisible(!movs);
            panelSesiones.setManaged(!movs);
        });

        HBox fila = new HBox(selector.nodo());
        fila.setAlignment(Pos.CENTER_LEFT);
        VBox raiz = new VBox(Tokens.ESPACIO_LG, encabezado, fila, panelMovimientos, panelSesiones);
        raiz.setPadding(new Insets(Tokens.ESPACIO_XL));
        raiz.setFillWidth(true);
        VBox.setVgrow(panelMovimientos, Priority.ALWAYS);
        VBox.setVgrow(panelSesiones, Priority.ALWAYS);
        cancelarAlOcultar(() -> {
            tablaMovimientos.cancelar();
            tablaSesiones.cancelar();
        });
        return raiz;
    }

    // ===== Vista Movimientos =====

    private VBox panelMovimientos() {
        filtrosMovimientos = BarraFiltros.nueva()
                .rango(LogicaMovimientosCaja.CLAVE_FECHAS, new RangoFechas(RangoFechas.Atajo.HOY))
                .combo(LogicaMovimientosCaja.CLAVE_TIPO, "Tipo",
                        ComboEnum.de(TipoMovimientoCaja.class).opcionTodos("Todos"));
        filtrosMovimientos.recordarComo("caja-movimientos");
        paginadorMovimientos = new Paginador();
        tablaMovimientos = TablaDatos.<MovimientoCajaResponse>nueva()
                .columnas(t -> t
                    .fechaHora("Fecha y hora", MovimientoCajaResponse::fecha).ordenServidor("fecha")
                    .badge("Tipo", MovimientoCajaResponse::tipo).ordenServidor("tipo")
                    .texto("Motivo", MovimientoCajaResponse::motivo).principal()
                    .personalizada("Monto", m -> montoColoreado(m)).alinear(ConfigColumnas.Alineacion.DERECHA)
                        .anchoMinimo(110).ordenServidor("monto")
                    .texto("Usuario", MovimientoCajaResponse::usuario).secundaria().prioridad(2)
                    .texto("Caja", MovimientoCajaResponse::caja).secundaria().prioridad(3))
                .origen(OrigenServidor.de((f, p) -> caja.listarMovimientos(
                        LogicaMovimientosCaja.aFiltroMovimientos(f), LogicaMovimientosCaja.conOrden(p, "fecha"))))
                .vacio(Iconos.MOVIMIENTOS_CAJA, "Sin movimientos",
                        "No hay ingresos ni egresos con estos filtros. Prueba con otro rango de fechas.", null)
                .sustantivo("movimiento", "movimientos")
                .id(MovimientoCajaResponse::id);
        tablaMovimientos.conectar(filtrosMovimientos, paginadorMovimientos);
        return panel(filtrosMovimientos, tablaMovimientos.nodo(), paginadorMovimientos);
    }

    private static Node montoColoreado(MovimientoCajaResponse m) {
        Label l = new Label(LogicaMovimientosCaja.montoConSigno(m.tipo(), m.monto()));
        l.getStyleClass().addAll(claseTexto(LogicaMovimientosCaja.tonoMonto(m.tipo())), "semi-negrita");
        return l;
    }

    // ===== Vista Sesiones =====

    private VBox panelSesiones() {
        filtrosSesiones = BarraFiltros.nueva()
                .rango(LogicaMovimientosCaja.CLAVE_FECHAS, new RangoFechas(RangoFechas.Atajo.ULTIMOS_7_DIAS))
                .combo(LogicaMovimientosCaja.CLAVE_ESTADO, "Estado",
                        ComboEnum.de(EstadoSesionCaja.class).opcionTodos("Todos"));
        filtrosSesiones.recordarComo("caja-sesiones");
        paginadorSesiones = new Paginador();
        tablaSesiones = TablaDatos.<SesionCajaResumenResponse>nueva()
                .columnas(t -> t
                    .texto("Caja", SesionCajaResumenResponse::caja).principal().ordenServidor("caja.nombre")
                    .dobleLinea("Apertura", s -> Formato.fechaHora(s.fechaApertura()),
                            SesionCajaResumenResponse::usuarioApertura).ordenServidor("fechaApertura")
                    .dobleLinea("Cierre", s -> s.fechaCierre() == null ? "En curso" : Formato.fechaHora(s.fechaCierre()),
                            s -> s.usuarioCierre() == null ? "" : s.usuarioCierre()).prioridad(2)
                    .moneda("Inicial", SesionCajaResumenResponse::montoInicial).ordenServidor("montoInicial")
                    .personalizada("Esperado", s -> montoSimple(s.montoEsperado()))
                        .alinear(ConfigColumnas.Alineacion.DERECHA).anchoMinimo(96).prioridad(2)
                    .personalizada("Contado", s -> montoSimple(s.montoContado()))
                        .alinear(ConfigColumnas.Alineacion.DERECHA).anchoMinimo(96).prioridad(2)
                    .personalizada("Diferencia", PantallaMovimientosCaja::diferencia)
                        .alinear(ConfigColumnas.Alineacion.DERECHA).anchoMinimo(110)
                    .estado("Estado", SesionCajaResumenResponse::estado).ordenServidor("estado"))
                .origen(OrigenServidor.de((f, p) -> caja.listarSesiones(
                        LogicaMovimientosCaja.aFiltroSesiones(f), LogicaMovimientosCaja.conOrden(p, "fechaApertura"))))
                .alSeleccionarFila(this::abrirDetalle)
                .vacio(Iconos.CAJA, "Sin sesiones",
                        "No hay aperturas de caja con estos filtros. Prueba con otro rango de fechas.", null)
                .sustantivo("sesión", "sesiones")
                .id(SesionCajaResumenResponse::id);
        tablaSesiones.conectar(filtrosSesiones, paginadorSesiones);
        return panel(filtrosSesiones, tablaSesiones.nodo(), paginadorSesiones);
    }

    private static Node montoSimple(BigDecimal monto) {
        return new Label(LogicaMovimientosCaja.montoOGuion(monto));
    }

    private static Node diferencia(SesionCajaResumenResponse s) {
        Label l = new Label(LogicaMovimientosCaja.textoDiferencia(s.diferencia()));
        l.getStyleClass().addAll(claseTexto(LogicaMovimientosCaja.tonoDiferencia(s.diferencia())), "semi-negrita");
        return l;
    }

    private static String claseTexto(Tono tono) {
        return switch (tono) {
            case EXITO -> "texto-exito";
            case PELIGRO -> "texto-peligro";
            case ADVERTENCIA -> "texto-advertencia";
            default -> "texto-muted";
        };
    }

    // ===== Detalle de la sesión =====

    private void abrirDetalle(SesionCajaResumenResponse s) {
        Drawer d = Drawer.nuevo("Sesión #" + s.id());
        d.subtitulo(s.caja() + " · " + Formato.fechaHora(s.fechaApertura()));
        VBox movimientos = new VBox(Tokens.ESPACIO_SM);
        Label cargando = new Label("Cargando movimientos…");
        cargando.getStyleClass().add("texto-muted");
        movimientos.getChildren().add(cargando);
        d.contenido(detalle(s, movimientos));
        d.pie(Boton.secundario("Cerrar").alPulsar(d::cerrar));
        d.abrir();
        tarea(Tareas.ejecutar(() -> caja.listarMovimientos(new MovimientoCajaFiltro(s.id(), null, null, null),
                        PageRequest.of(0, 200, Sort.by(Sort.Order.asc("fecha"), Sort.Order.asc("id")))).getContent(),
                lista -> pintarMovimientos(movimientos, lista),
                e -> {
                    log.warn("No se pudieron cargar los movimientos de la sesión {}", s.id(), e);
                    cargando.setText("No se pudieron cargar los movimientos.");
                }));
    }

    private Node detalle(SesionCajaResumenResponse s, VBox movimientos) {
        GridPane g = new GridPane();
        g.setHgap(Tokens.ESPACIO_LG);
        g.setVgap(Tokens.ESPACIO_MD);
        int fila = 0;
        fila = fila(g, fila, "Estado", EstadoBadge.de(s.estado()));
        fila = fila(g, fila, "Apertura", texto(Formato.fechaHora(s.fechaApertura()) + " · " + s.usuarioApertura()));
        fila = fila(g, fila, "Cierre", s.fechaCierre() == null ? texto("En curso")
                : texto(Formato.fechaHora(s.fechaCierre()) + " · " + s.usuarioCierre()));
        fila = fila(g, fila, "Monto inicial", texto(Formato.moneda(s.montoInicial())));
        fila = fila(g, fila, "Esperado", texto(LogicaMovimientosCaja.montoOGuion(s.montoEsperado())));
        fila = fila(g, fila, "Contado", texto(LogicaMovimientosCaja.montoOGuion(s.montoContado())));
        Label dif = texto(LogicaMovimientosCaja.textoDiferencia(s.diferencia()));
        dif.getStyleClass().addAll(claseTexto(LogicaMovimientosCaja.tonoDiferencia(s.diferencia())), "semi-negrita");
        fila = fila(g, fila, "Diferencia", dif);
        String obs = s.observacionCierre();
        Label observacion = texto(obs == null || obs.isBlank()
                ? (s.estado() == EstadoSesionCaja.ABIERTA ? "La sesión sigue abierta" : "Sin observación") : obs);
        observacion.setMaxWidth(260);
        fila(g, fila, "Observación", observacion);

        Label titulo = new Label("Movimientos de la sesión");
        titulo.getStyleClass().add("texto-etiqueta");
        VBox caja = new VBox(Tokens.ESPACIO_LG, g, titulo, movimientos);
        caja.setPadding(new Insets(Tokens.ESPACIO_SM, 0, 0, 0));
        return caja;
    }

    private static void pintarMovimientos(VBox destino, List<MovimientoCajaResponse> lista) {
        destino.getChildren().clear();
        if (lista.isEmpty()) {
            Label vacio = new Label("Sin ingresos ni egresos manuales en esta sesión.");
            vacio.getStyleClass().add("texto-muted");
            vacio.setWrapText(true);
            destino.getChildren().add(vacio);
            return;
        }
        for (MovimientoCajaResponse m : lista) {
            Badge tipo = EstadoBadge.de(m.tipo());
            tipo.setMinWidth(78);
            tipo.setAlignment(Pos.CENTER);
            Label motivo = new Label(m.motivo() == null || m.motivo().isBlank() ? "Sin motivo" : m.motivo());
            motivo.setWrapText(true);
            Label hora = new Label(Formato.hora(m.fecha()) + " · " + m.usuario());
            hora.getStyleClass().addAll("texto-muted", "texto-pequeno");
            VBox textos = new VBox(2, motivo, hora);
            HBox.setHgrow(textos, Priority.ALWAYS);
            Label monto = new Label(LogicaMovimientosCaja.montoConSigno(m.tipo(), m.monto()));
            monto.getStyleClass().addAll(claseTexto(LogicaMovimientosCaja.tonoMonto(m.tipo())), "semi-negrita");
            HBox fila = new HBox(Tokens.ESPACIO_MD, tipo, textos, monto);
            fila.setAlignment(Pos.CENTER_LEFT);
            destino.getChildren().add(fila);
        }
    }

    private static int fila(GridPane g, int fila, String etiqueta, Node valor) {
        Label l = new Label(etiqueta);
        l.getStyleClass().addAll("texto-etiqueta", "texto-muted");
        l.setMinWidth(110);
        g.add(l, 0, fila);
        g.add(valor, 1, fila);
        return fila + 1;
    }

    private static Label texto(String s) {
        Label l = new Label(s == null || s.isBlank() ? "—" : s);
        l.setWrapText(true);
        return l;
    }

    private static VBox panel(BarraFiltros filtros, Node tabla, Paginador paginador) {
        VBox.setVgrow(tabla, Priority.ALWAYS);
        return new VBox(Tokens.ESPACIO_LG, filtros.nodo(), tabla, paginador);
    }

    @Override
    protected void refrescar() {
        if (tablaMovimientos != null) {
            tablaMovimientos.recargar();
            tablaSesiones.recargar();
        }
    }

    @Override
    protected void buscar() {
        // Sin búsqueda de texto en esta pantalla.
    }
}
