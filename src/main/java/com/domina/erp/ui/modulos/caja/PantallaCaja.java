package com.domina.erp.ui.modulos.caja;

import com.domina.erp.caja.controller.CajaController;
import com.domina.erp.caja.dto.AperturaCajaRequest;
import com.domina.erp.caja.dto.CajaResponse;
import com.domina.erp.caja.dto.CierreCajaRequest;
import com.domina.erp.caja.dto.CierreCajaResponse;
import com.domina.erp.caja.dto.EstadoCajaResponse;
import com.domina.erp.caja.dto.MovimientoCajaFiltro;
import com.domina.erp.caja.dto.MovimientoCajaResponse;
import com.domina.erp.caja.dto.SesionCajaResponse;
import com.domina.erp.caja.dto.TotalMedioPago;
import com.domina.erp.caja.entity.EstadoSesionCaja;
import com.domina.erp.caja.entity.TipoMovimientoCaja;
import com.domina.erp.configuracion.entity.TipoMedioPago;
import com.domina.erp.shared.exception.NegocioException;
import com.domina.erp.ui.componentes.basicos.Badge;
import com.domina.erp.ui.componentes.basicos.Boton;
import com.domina.erp.ui.componentes.basicos.EstadoBadge;
import com.domina.erp.ui.componentes.basicos.Tono;
import com.domina.erp.ui.componentes.bloques.Alerta;
import com.domina.erp.ui.componentes.bloques.CampoFormulario;
import com.domina.erp.ui.componentes.bloques.EncabezadoPagina;
import com.domina.erp.ui.componentes.bloques.Tarjeta;
import com.domina.erp.ui.componentes.bloques.TarjetaKpi;
import com.domina.erp.ui.componentes.complejos.AsistenteCierreCaja;
import com.domina.erp.ui.componentes.estados.EstadoError;
import com.domina.erp.ui.componentes.estados.EstadoVacio;
import com.domina.erp.ui.componentes.estados.Esqueleto;
import com.domina.erp.ui.componentes.overlays.Toasts;
import com.domina.erp.ui.infra.Errores;
import com.domina.erp.ui.infra.Formato;
import com.domina.erp.ui.infra.Navegador;
import com.domina.erp.ui.infra.Tareas;
import com.domina.erp.ui.plantillas.PantallaBase;
import com.domina.erp.ui.shell.PaginaMenu;
import com.domina.erp.ui.shell.Pantalla;
import com.domina.erp.ui.tema.Iconos;
import com.domina.erp.ui.tema.Movimiento;
import com.domina.erp.ui.tema.Tokens;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import org.kordamp.ikonli.Ikon;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Lazy;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Apertura y cierre de caja (doc 12 · 07 §8.3, 09-5 tarea 4.3; CU-09/CU-10).
 * Una tarjeta grande con el estado de la caja de ESTA PC:
 * <ul>
 *   <li><b>Sin caja asignada</b>: lista las cajas activas para elegir la de esta PC
 *       ({@code usarCaja}). Si la fija {@code config/local.properties} no se ofrece
 *       cambiarla; si no, la tarjeta cerrada/abierta lleva un enlace discreto
 *       "Cambiar caja de esta PC".</li>
 *   <li><b>Cerrada</b>: monto inicial + <b>Abrir caja</b> (Enter).</li>
 *   <li><b>Abierta</b>: quién y desde cuándo, KPIs (inicial, ventas en efectivo,
 *       ingresos, egresos), <b>Esperado en caja</b> destacado, otros medios de pago
 *       (no entran a caja), <b>Registrar ingreso/egreso</b> ({@link ModalMovimientoCaja})
 *       y <b>Cerrar caja</b> ({@link AsistenteCierreCaja} con los datos de
 *       {@code sesionActual()}). Aviso ámbar si se abrió otro día. Debajo, los
 *       últimos {@value LogicaCaja#ULTIMOS_MOVIMIENTOS} ingresos y egresos manuales con "Ver todos"
 *       (las ventas ya están resumidas en los KPIs y en "otros medios"; la lista
 *       completa con cada cobro está en Movimientos de caja).</li>
 * </ul>
 * Se recarga al mostrarse y con F5; cada carga publica el estado en
 * {@link EstadoCajaObservable} (indicador del Sidebar). Roles: ADMINISTRADOR y CAJERO.
 *
 * <p>No usa una plantilla: es una tarjeta de estado propia (doc 07 §8.3) armada
 * con componentes. Las vistas cerrada y abierta se crean una vez y se actualizan,
 * para que los montos cuenten desde el valor anterior ({@code Movimiento.contar}).</p>
 */
@Component
@Lazy
@Pantalla(PaginaMenu.CAJA_APERTURA)
public class PantallaCaja extends PantallaBase {

    private static final Logger log = LoggerFactory.getLogger(PantallaCaja.class);
    private static final double ANCHO_ABIERTA = 1120;
    private static final double ANCHO_CERRADA = 560;
    private static final double ANCHO_ELEGIR = 620;
    private static final double ANCHO_BADGE_TIPO = 88;

    private final CajaController caja;
    private final EstadoCajaObservable observable;
    private final Navegador navegador;

    /** Lo leído del backend en una carga. */
    record Datos(EstadoCajaResponse estado, boolean fija, List<CajaResponse> cajas, SesionCajaResponse sesion,
                 List<MovimientoCajaResponse> movimientos) {
    }

    private final VBox contenido = new VBox(Tokens.ESPACIO_LG);
    private boolean eligiendo;
    private boolean cargado;
    private Node vistaActual;
    private Datos datos;

    // Vista cerrada
    private Tarjeta tarjetaCerrada;
    private Cabecera cabeceraCerrada;
    private CampoFormulario<BigDecimal> montoInicial;
    private Boton botonAbrir;

    // Vista abierta
    private VBox vistaAbierta;
    private Cabecera cabeceraAbierta;
    private Alerta avisoOtroDia;
    private TarjetaKpi kpiInicial;
    private TarjetaKpi kpiVentas;
    private TarjetaKpi kpiIngresos;
    private TarjetaKpi kpiEgresos;
    private TarjetaKpi kpiEsperado;
    private Label totalOtros;
    private VBox listaOtros;
    private VBox listaMovimientos;
    private Boton botonCerrar;

    public PantallaCaja(CajaController caja, EstadoCajaObservable observable, @Lazy Navegador navegador) {
        this.caja = caja;
        this.observable = observable;
        this.navegador = navegador;
    }

    @Override
    public PaginaMenu pagina() {
        return PaginaMenu.CAJA_APERTURA;
    }

    @Override
    protected Node construir() {
        EncabezadoPagina encabezado = new EncabezadoPagina(titulo());
        encabezado.setSubtitulo("Abre la caja al empezar el turno y ciérrala contando el efectivo");
        encabezado.setInicio(iconoPagina(Iconos.CAJA));

        contenido.setFillWidth(true);
        VBox raiz = new VBox(Tokens.ESPACIO_LG, encabezado, contenido);
        raiz.setPadding(new Insets(Tokens.ESPACIO_XL));
        raiz.setFillWidth(true);
        raiz.getStyleClass().add("dm-caja");

        ScrollPane scroll = new ScrollPane(raiz);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.getStyleClass().add("dm-pagina__scroll");
        cargar();
        return scroll;
    }

    @Override
    protected void refrescar() {
        cargar();
    }

    // ================================================================ carga

    private void cargar() {
        if (!cargado) {
            Tarjeta esqueleto = new Tarjeta(Esqueleto.lineas(4));
            esqueleto.setMaxWidth(ANCHO_CERRADA);
            mostrar(esqueleto);
        }
        boolean elegir = eligiendo;
        tarea(Tareas.ejecutar(() -> leer(elegir), this::pintar, e -> {
            log.warn("No se pudo cargar el estado de la caja", Tareas.desenvolver(e));
            Tarjeta error = new Tarjeta(new EstadoError("No se pudo consultar la caja de esta PC.", this::cargar));
            error.setMaxWidth(ANCHO_CERRADA);
            mostrar(error);
        }));
    }

    /** Hilo de fondo. */
    private Datos leer(boolean elegir) {
        EstadoCajaResponse estado = caja.estado();
        boolean fija = caja.cajaDeEstaPcFija();
        List<CajaResponse> cajas = !estado.configurada() || elegir ? caja.cajas() : List.of();
        SesionCajaResponse sesion = estado.abierta() ? caja.sesionActual().orElse(null) : null;
        List<MovimientoCajaResponse> movimientos = sesion == null ? List.of()
                : caja.listarMovimientos(new MovimientoCajaFiltro(sesion.id(), null, null, null),
                        PageRequest.of(0, LogicaCaja.ULTIMOS_MOVIMIENTOS,
                                Sort.by(Sort.Order.desc("fecha"), Sort.Order.desc("id")))).getContent();
        return new Datos(estado, fija, cajas, sesion, movimientos);
    }

    private void pintar(Datos d) {
        cargado = true;
        datos = d;
        observable.publicar(d.estado());
        if (d.fija()) {
            eligiendo = false;
        }
        if (!d.estado().configurada() || eligiendo) {
            mostrar(vistaElegir(d));
        } else if (d.sesion() != null) {
            pintarAbierta(d);
            mostrar(vistaAbierta);
        } else {
            pintarCerrada(d);
            mostrar(tarjetaCerrada);
        }
    }

    private void mostrar(Node vista) {
        if (vista == vistaActual) {
            return;
        }
        vistaActual = vista;
        contenido.getChildren().setAll(vista);
        Movimiento.entrar(vista);
    }

    // ================================================================ elegir caja

    private Node vistaElegir(Datos d) {
        Label titulo = new Label("¿Qué caja es esta PC?");
        titulo.getStyleClass().add("texto-titulo");
        Label texto = new Label("Cada computadora trabaja con su propia caja. Elige cuál es esta; "
                + "se recordará en esta PC.");
        texto.getStyleClass().add("texto-muted");
        texto.setWrapText(true);
        HBox cabecera = new HBox(Tokens.ESPACIO_MD, circulo(Iconos.CAJA, "dm-caja__icono"), new VBox(2, titulo, texto));
        cabecera.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(cabecera.getChildren().get(1), Priority.ALWAYS);

        Tarjeta t = new Tarjeta(cabecera);
        t.getStyleClass().addAll("dm-caja__tarjeta", "dm-caja__tarjeta--elegir");
        t.setSpacing(Tokens.ESPACIO_LG);
        t.setMaxWidth(ANCHO_ELEGIR);

        List<CajaResponse> elegibles = LogicaCaja.cajasElegibles(d.cajas());
        if (d.fija() && !d.estado().configurada()) {
            Alerta a = Alerta.de(Tono.PELIGRO);
            a.mostrar("La caja indicada en config/local.properties (domina.caja.id) no existe. "
                    + "Pide al administrador que la corrija.");
            t.getChildren().add(a);
        } else if (elegibles.isEmpty()) {
            boolean gestiona = navegador != null && navegador.puedeVer(PaginaMenu.CAJAS);
            t.getChildren().add(EstadoVacio.sinDatos(Iconos.CAJA, "No hay cajas activas",
                    gestiona ? "Registra una caja en Configuración para poder abrirla."
                            : "Pide al administrador que registre una caja para poder abrirla.",
                    gestiona ? Boton.primario("Ir a Cajas", Iconos.CAJA).alPulsar(() -> navegador.ir(PaginaMenu.CAJAS))
                            : null));
        } else {
            VBox lista = new VBox(Tokens.ESPACIO_SM);
            Long actual = d.estado().caja() == null ? null : d.estado().caja().id();
            for (CajaResponse c : elegibles) {
                lista.getChildren().add(opcionCaja(c, c.id().equals(actual)));
            }
            t.getChildren().add(lista);
        }
        if (eligiendo && d.estado().configurada()) {
            Boton cancelar = Boton.fantasma("Cancelar").alPulsar(() -> {
                eligiendo = false;
                cargar();
            });
            HBox pie = new HBox(cancelar);
            pie.setAlignment(Pos.CENTER_RIGHT);
            t.getChildren().add(pie);
        }
        return t;
    }

    private Node opcionCaja(CajaResponse c, boolean actual) {
        Label nombre = new Label(c.nombre());
        nombre.getStyleClass().add("texto-subtitulo");
        Badge estado = Badge.de(LogicaCaja.estadoCajaSelector(c), c.abierta() ? Tono.EXITO : Tono.NEUTRO);
        Region resorte = new Region();
        HBox.setHgrow(resorte, Priority.ALWAYS);
        HBox fila = new HBox(Tokens.ESPACIO_MD, Iconos.crear(Iconos.CAJA, Tokens.ICONO_MD), nombre, estado, resorte);
        if (actual) {
            fila.getChildren().add(Badge.de("Actual", Tono.PRIMARIO));
        }
        fila.getChildren().add(Iconos.crear(Iconos.FLECHA_DER, Tokens.ICONO_SM));
        fila.setAlignment(Pos.CENTER_LEFT);
        Tarjeta t = new Tarjeta(fila).interactiva(() -> usarCaja(c));
        t.getStyleClass().add("dm-caja__opcion");
        t.seleccionada(actual);
        return t;
    }

    private void usarCaja(CajaResponse c) {
        tarea(Tareas.ejecutar(() -> caja.usarCaja(c.id()), r -> {
            eligiendo = false;
            Toasts.exito("Esta PC usará la caja «" + r.nombre() + "»");
            cargar();
        }, Errores::mostrar));
    }

    private void cambiarCaja() {
        eligiendo = true;
        cargar();
    }

    // ================================================================ cerrada

    private void pintarCerrada(Datos d) {
        if (tarjetaCerrada == null) {
            construirCerrada();
        }
        cabeceraCerrada.mostrar(d, EstadoSesionCaja.CERRADA, "La caja está cerrada");
        montoInicial.limpiarError();
    }

    private void construirCerrada() {
        cabeceraCerrada = new Cabecera();
        Label texto = new Label("Cuenta el efectivo con el que empiezas (el sencillo para dar vuelto) y abre "
                + "la caja para poder vender.");
        texto.getStyleClass().add("texto-secundario");
        texto.setWrapText(true);

        montoInicial = CampoFormulario.moneda("montoInicial", "Monto inicial").obligatorio()
                .validar(v -> v.signum() < 0 ? "No puede ser negativo" : null);
        montoInicial.nodo().setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.ENTER) {
                e.consume();
                abrirCaja();
            }
        });
        Region campo = (Region) montoInicial.nodo();
        campo.setMaxWidth(260);
        botonAbrir = Boton.primario("Abrir caja", Iconos.CAJA).atajo("Enter").alPulsar(this::abrirCaja);
        HBox pie = new HBox(botonAbrir);
        pie.setAlignment(Pos.CENTER_LEFT);

        tarjetaCerrada = new Tarjeta(cabeceraCerrada, texto, campo, pie);
        tarjetaCerrada.getStyleClass().addAll("dm-caja__tarjeta", "dm-caja__tarjeta--cerrada");
        tarjetaCerrada.setSpacing(Tokens.ESPACIO_LG);
        tarjetaCerrada.setMaxWidth(ANCHO_CERRADA);
    }

    private void abrirCaja() {
        if (botonAbrir.estaCargando() || !montoInicial.validarLocal()) {
            return;
        }
        BigDecimal monto = montoInicial.getValor();
        var t = tarea(Tareas.ejecutar(() -> caja.abrir(new AperturaCajaRequest(monto)), s -> {
            Toasts.exito(LogicaCaja.mensajeApertura(s.montoInicial()));
            montoInicial.valor(null);
            cargar();
        }, e -> {
            Throwable real = Tareas.desenvolver(e);
            if (real instanceof NegocioException n && !n.getDetalles().isEmpty()) {
                montoInicial.mostrarError(n.getDetalles().get(0).mensaje());
            } else if (LogicaCaja.cambioDeEstado(real)) {
                Toasts.advertencia(real.getMessage());
                cargar();
            } else {
                Errores.mostrar(real);
            }
        }));
        botonAbrir.vincularCarga(t.enCursoProperty());
    }

    // ================================================================ abierta

    private void construirAbierta() {
        cabeceraAbierta = new Cabecera();
        avisoOtroDia = Alerta.de(Tono.ADVERTENCIA);
        avisoOtroDia.ocultar();
        avisoOtroDia.setMaxWidth(Double.MAX_VALUE);

        kpiInicial = new TarjetaKpi("Monto inicial", Iconos.CAJA, Tono.NEUTRO);
        kpiVentas = new TarjetaKpi("Ventas en efectivo", Iconos.EFECTIVO, Tono.PRIMARIO);
        kpiIngresos = new TarjetaKpi("Ingresos", Iconos.ENTRADA, Tono.EXITO);
        kpiEgresos = new TarjetaKpi("Egresos", Iconos.SALIDA, Tono.PELIGRO);
        RejillaIgual kpis = new RejillaIgual(kpiInicial, kpiVentas, kpiIngresos, kpiEgresos);

        kpiEsperado = new TarjetaKpi("Esperado en caja", Iconos.EFECTIVO, Tono.EXITO);
        kpiEsperado.getStyleClass().add("dm-caja__esperado");
        kpiEsperado.setAyuda("Inicial + ventas + ingresos − egresos");
        kpiEsperado.setMinWidth(240);
        kpiEsperado.setMaxWidth(Double.MAX_VALUE);
        kpiEsperado.setMaxHeight(Double.MAX_VALUE);
        HBox.setHgrow(kpiEsperado, Priority.ALWAYS);

        Label tituloOtros = new Label("Otros medios de pago");
        tituloOtros.getStyleClass().add("texto-subtitulo");
        Label notaOtros = new Label("No entran a caja");
        notaOtros.getStyleClass().addAll("texto-muted", "texto-pequeno");
        totalOtros = new Label();
        totalOtros.getStyleClass().add("dm-caja__otros-total");
        Region resorte = new Region();
        HBox.setHgrow(resorte, Priority.ALWAYS);
        HBox cabeceraOtros = new HBox(Tokens.ESPACIO_SM, new VBox(2, tituloOtros, notaOtros), resorte, totalOtros);
        cabeceraOtros.setAlignment(Pos.CENTER_LEFT);
        listaOtros = new VBox(Tokens.ESPACIO_SM);
        VBox otros = new VBox(Tokens.ESPACIO_MD, cabeceraOtros, listaOtros);
        otros.getStyleClass().add("dm-caja__otros");
        otros.setMinWidth(260);
        otros.setPrefWidth(340);
        HBox.setHgrow(otros, Priority.ALWAYS);
        HBox cuadre = new HBox(Tokens.ESPACIO_LG, kpiEsperado, otros);
        cuadre.setFillHeight(true);

        Boton ingreso = Boton.secundario("Registrar ingreso", Iconos.ENTRADA)
                .alPulsar(() -> registrar(TipoMovimientoCaja.INGRESO));
        Boton egreso = Boton.secundario("Registrar egreso", Iconos.SALIDA)
                .alPulsar(() -> registrar(TipoMovimientoCaja.EGRESO));
        botonCerrar = Boton.primario("Cerrar caja", Iconos.CHECK).alPulsar(this::cerrarCaja);
        Region espacio = new Region();
        HBox.setHgrow(espacio, Priority.ALWAYS);
        HBox acciones = new HBox(Tokens.ESPACIO_SM, ingreso, egreso, espacio, botonCerrar);
        acciones.setAlignment(Pos.CENTER_LEFT);
        acciones.getStyleClass().add("dm-caja__acciones");

        Tarjeta estado = new Tarjeta(cabeceraAbierta, avisoOtroDia, kpis, cuadre, acciones);
        estado.getStyleClass().addAll("dm-caja__tarjeta", "dm-caja__tarjeta--abierta");
        estado.setSpacing(Tokens.ESPACIO_LG);

        // Últimos movimientos
        Label tituloMov = new Label("Últimos ingresos y egresos");
        tituloMov.getStyleClass().add("texto-subtitulo");
        Hyperlink verTodos = new Hyperlink("Ver todos");
        verTodos.getStyleClass().add("dm-enlace");
        verTodos.setOnAction(e -> navegador.ir(PaginaMenu.CAJA_MOVIMIENTOS));
        Region r2 = new Region();
        HBox.setHgrow(r2, Priority.ALWAYS);
        HBox cabMov = new HBox(Tokens.ESPACIO_SM, tituloMov, r2, verTodos);
        cabMov.setAlignment(Pos.CENTER_LEFT);
        listaMovimientos = new VBox(Tokens.ESPACIO_SM);
        Tarjeta movimientos = new Tarjeta(cabMov, listaMovimientos);
        movimientos.getStyleClass().addAll("dm-caja__tarjeta", "dm-caja__movimientos");
        movimientos.setSpacing(Tokens.ESPACIO_MD);

        vistaAbierta = new VBox(Tokens.ESPACIO_LG, estado, movimientos);
        vistaAbierta.setMaxWidth(ANCHO_ABIERTA);
        vistaAbierta.setFillWidth(true);
    }

    private void pintarAbierta(Datos d) {
        if (vistaAbierta == null) {
            construirAbierta();
        }
        SesionCajaResponse s = d.sesion();
        LocalDate hoy = LocalDate.now();
        cabeceraAbierta.mostrar(d, EstadoSesionCaja.ABIERTA,
                LogicaCaja.detalleSesion(s.usuarioApertura(), s.fechaApertura(), hoy));
        if (s.abiertaDesdeOtroDia() || LogicaCaja.deOtroDia(d.estado(), hoy)) {
            avisoOtroDia.mostrar(LogicaCaja.avisoOtroDia(s.fechaApertura()));
        } else {
            avisoOtroDia.ocultar();
        }
        kpiInicial.setValor(s.montoInicial(), Formato::moneda);
        kpiVentas.setValor(s.totalVentasEfectivo(), Formato::moneda);
        kpiIngresos.setValor(s.totalIngresos(), Formato::moneda);
        kpiEgresos.setValor(s.totalEgresos(), Formato::moneda);
        kpiEsperado.setValor(s.montoEsperado(), Formato::moneda);

        totalOtros.setText(Formato.moneda(s.totalOtrosMedios()));
        List<Node> filas = new ArrayList<>();
        for (TotalMedioPago m : s.otrosMedios() == null ? List.<TotalMedioPago>of() : s.otrosMedios()) {
            filas.add(filaMedio(m));
        }
        if (filas.isEmpty()) {
            Label vacio = new Label("Aún no hay cobros con Yape, Plin ni tarjeta en esta sesión.");
            vacio.getStyleClass().addAll("texto-muted", "texto-pequeno");
            vacio.setWrapText(true);
            filas.add(vacio);
        }
        listaOtros.getChildren().setAll(filas);

        List<Node> movs = new ArrayList<>();
        for (int i = 0; i < d.movimientos().size(); i++) {
            Node fila = filaMovimiento(d.movimientos().get(i));
            if (i < d.movimientos().size() - 1) {
                fila.getStyleClass().add("dm-caja__movimiento--separado");
            }
            movs.add(fila);
        }
        if (movs.isEmpty()) {
            Label vacio = new Label("Aún no registras ingresos ni egresos en esta sesión.");
            vacio.getStyleClass().add("texto-muted");
            vacio.setWrapText(true);
            movs.add(vacio);
        }
        listaMovimientos.getChildren().setAll(movs);
    }

    private static Node filaMedio(TotalMedioPago m) {
        Node icono = Iconos.crear(iconoMedio(m.tipo()), Tokens.ICONO_SM);
        icono.getStyleClass().add("texto-muted");
        Label nombre = new Label(m.medio());
        Label cobros = new Label(LogicaCaja.detalleMedio(m));
        cobros.getStyleClass().addAll("texto-muted", "texto-pequeno");
        Label total = new Label(Formato.moneda(m.total()));
        total.getStyleClass().add("dm-caja__monto");
        Region resorte = new Region();
        HBox.setHgrow(resorte, Priority.ALWAYS);
        HBox fila = new HBox(Tokens.ESPACIO_SM, icono, nombre, cobros, resorte, total);
        fila.setAlignment(Pos.CENTER_LEFT);
        return fila;
    }

    private static Ikon iconoMedio(TipoMedioPago tipo) {
        if (tipo == null) {
            return Iconos.OTRO_PAGO;
        }
        return switch (tipo) {
            case TARJETA -> Iconos.TARJETA;
            case DIGITAL -> Iconos.DIGITAL;
            case EFECTIVO -> Iconos.EFECTIVO;
            default -> Iconos.OTRO_PAGO;
        };
    }

    private static Node filaMovimiento(MovimientoCajaResponse m) {
        Badge tipo = EstadoBadge.de(m.tipo());
        tipo.setMinWidth(ANCHO_BADGE_TIPO);
        tipo.setPrefWidth(ANCHO_BADGE_TIPO);
        Label motivo = new Label(m.motivo() == null || m.motivo().isBlank() ? "Sin motivo" : m.motivo());
        Label detalle = new Label(Formato.hora(m.fecha()) + " · " + m.usuario());
        detalle.getStyleClass().addAll("texto-muted", "texto-pequeno");
        VBox textos = new VBox(2, motivo, detalle);
        HBox.setHgrow(textos, Priority.ALWAYS);
        textos.setMaxWidth(Double.MAX_VALUE);
        boolean egreso = m.tipo() == TipoMovimientoCaja.EGRESO;
        Label monto = new Label(LogicaCaja.montoConSigno(m.tipo(), m.monto()));
        monto.getStyleClass().addAll("dm-caja__monto", egreso ? "texto-peligro" : "texto-exito");
        monto.setMinWidth(Region.USE_PREF_SIZE);
        HBox fila = new HBox(Tokens.ESPACIO_MD, tipo, textos, monto);
        fila.setAlignment(Pos.CENTER_LEFT);
        fila.getStyleClass().add("dm-caja__movimiento");
        return fila;
    }

    private void registrar(TipoMovimientoCaja tipo) {
        BigDecimal disponible = datos == null || datos.sesion() == null ? null : datos.sesion().montoEsperado();
        ModalMovimientoCaja.abrir(caja, tipo, disponible, m -> cargar());
    }

    private void cerrarCaja() {
        if (botonCerrar.estaCargando()) {
            return;
        }
        var t = tarea(Tareas.ejecutar(caja::sesionActual, sesion -> {
            if (sesion.isEmpty()) {
                Toasts.advertencia("La caja ya estaba cerrada");
                cargar();
                return;
            }
            abrirAsistente(sesion.get());
        }, Errores::mostrar));
        botonCerrar.vincularCarga(t.enCursoProperty());
    }

    private void abrirAsistente(SesionCajaResponse sesion) {
        CierreCajaResponse[] resultado = new CierreCajaResponse[1];
        new AsistenteCierreCaja(LogicaCaja.datosCierre(sesion))
                .alConfirmar((contado, observacion, alExito, alError) -> Tareas.ejecutar(
                        () -> caja.cerrar(new CierreCajaRequest(contado, observacion)),
                        r -> {
                            resultado[0] = r;
                            alExito.run();
                        },
                        e -> {
                            Throwable real = Tareas.desenvolver(e);
                            log.info("No se cerró la caja: {}", real.getMessage());
                            alError.accept(LogicaCaja.mensajeErrorCierre(real));
                            if (LogicaCaja.cambioDeEstado(real)) {
                                cargar();
                            }
                        }))
                .alExito(() -> {
                    BigDecimal diferencia = resultado[0] == null ? null : resultado[0].diferencia();
                    String mensaje = LogicaCaja.mensajeCierre(diferencia);
                    if (LogicaCaja.tonoCierre(diferencia) == Tono.EXITO) {
                        Toasts.exito(mensaje);
                    } else {
                        Toasts.advertencia(mensaje);
                    }
                    cargar();
                })
                .abrir();
    }

    // ================================================================ piezas

    private static StackPane iconoPagina(Ikon icono) {
        StackPane caja = new StackPane(Iconos.crear(icono, Tokens.ICONO_MD));
        caja.getStyleClass().add("dm-pagina__icono");
        caja.setMinSize(40, 40);
        caja.setMaxSize(40, 40);
        return caja;
    }

    private static StackPane circulo(Ikon icono, String clase) {
        StackPane c = new StackPane(Iconos.crear(icono, Tokens.ICONO_MD));
        c.getStyleClass().add(clase);
        c.setMinSize(44, 44);
        c.setMaxSize(44, 44);
        return c;
    }

    /** Nombre de la caja + badge de estado + detalle, con el enlace "Cambiar caja de esta PC". */
    private final class Cabecera extends HBox {

        private final Label nombre = new Label();
        private final Label detalle = new Label();
        private final HBox badge = new HBox();
        private final Hyperlink cambiar = new Hyperlink("Cambiar caja de esta PC");

        Cabecera() {
            super(Tokens.ESPACIO_MD);
            nombre.getStyleClass().add("texto-titulo");
            detalle.getStyleClass().add("texto-muted");
            detalle.setWrapText(true);
            HBox linea = new HBox(Tokens.ESPACIO_SM, nombre, badge);
            linea.setAlignment(Pos.CENTER_LEFT);
            VBox textos = new VBox(2, linea, detalle);
            HBox.setHgrow(textos, Priority.ALWAYS);
            cambiar.getStyleClass().addAll("dm-enlace", "dm-caja__cambiar");
            cambiar.setOnAction(e -> cambiarCaja());
            setAlignment(Pos.CENTER_LEFT);
            getChildren().addAll(circulo(Iconos.CAJA, "dm-caja__icono"), textos, cambiar);
            getStyleClass().add("dm-caja__cabecera");
        }

        void mostrar(Datos d, EstadoSesionCaja estado, String textoDetalle) {
            CajaResponse c = d.estado().caja();
            nombre.setText(c == null ? "Caja" : c.nombre());
            badge.getChildren().setAll(EstadoBadge.de(estado));
            detalle.setText(textoDetalle);
            cambiar.setVisible(!d.fija());
            cambiar.setManaged(!d.fija());
        }
    }

    /**
     * Columnas iguales que ocupan todo el ancho: 4, 2 o 1 según quepan
     * ({@value #ANCHO_MINIMO} px por celda). Nada queda estirado a medias ni
     * con huecos al final de una fila.
     */
    static final class RejillaIgual extends Pane {

        static final double ANCHO_MINIMO = 210;
        private final double hueco = Tokens.ESPACIO_MD;

        RejillaIgual(Node... hijos) {
            getChildren().addAll(hijos);
        }

        static int columnas(double ancho, int elementos, double minimo, double hueco) {
            for (int cols = elementos; cols > 1; cols--) {
                if (elementos % cols == 0 && cols * minimo + (cols - 1) * hueco <= ancho) {
                    return cols;
                }
            }
            return 1;
        }

        private int columnas(double ancho) {
            return columnas(ancho, getManagedChildren().size(), ANCHO_MINIMO, hueco);
        }

        @Override
        public javafx.geometry.Orientation getContentBias() {
            return javafx.geometry.Orientation.HORIZONTAL;   // el alto depende de las columnas que quepan
        }

        @Override
        protected double computeMinWidth(double height) {
            return ANCHO_MINIMO + snappedLeftInset() + snappedRightInset();
        }

        @Override
        protected double computePrefWidth(double height) {
            int n = getManagedChildren().size();
            return n * ANCHO_MINIMO + Math.max(0, n - 1) * hueco;
        }

        @Override
        protected double computeMinHeight(double width) {
            return computePrefHeight(width);
        }

        @Override
        protected double computePrefHeight(double width) {
            double w = (width < 0 ? computePrefWidth(-1) : width) - snappedLeftInset() - snappedRightInset();
            List<Node> hijos = getManagedChildren();
            int cols = columnas(w);
            double celda = (w - (cols - 1) * hueco) / cols;
            double total = 0;
            for (int i = 0; i < hijos.size(); i += cols) {
                double fila = 0;
                for (int j = i; j < Math.min(hijos.size(), i + cols); j++) {
                    fila = Math.max(fila, hijos.get(j).prefHeight(celda));
                }
                total += fila + (i == 0 ? 0 : hueco);
            }
            return total + snappedTopInset() + snappedBottomInset();
        }

        @Override
        protected void layoutChildren() {
            double x0 = snappedLeftInset();
            double y = snappedTopInset();
            double w = getWidth() - x0 - snappedRightInset();
            List<Node> hijos = getManagedChildren();
            int cols = columnas(w);
            double celda = (w - (cols - 1) * hueco) / cols;
            for (int i = 0; i < hijos.size(); i += cols) {
                double fila = 0;
                for (int j = i; j < Math.min(hijos.size(), i + cols); j++) {
                    fila = Math.max(fila, hijos.get(j).prefHeight(celda));
                }
                for (int j = i; j < Math.min(hijos.size(), i + cols); j++) {
                    hijos.get(j).resizeRelocate(x0 + (j - i) * (celda + hueco), y, celda, fila);
                }
                y += fila + hueco;
            }
        }
    }
}
