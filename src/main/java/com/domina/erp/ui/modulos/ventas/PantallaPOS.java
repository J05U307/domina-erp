package com.domina.erp.ui.modulos.ventas;

import com.domina.erp.caja.dto.EstadoCajaResponse;
import com.domina.erp.configuracion.controller.MedioPagoController;
import com.domina.erp.terceros.consulta.ConsultaDocumentoController;
import com.domina.erp.terceros.controller.ClienteController;
import com.domina.erp.terceros.dto.ClienteResumenResponse;
import com.domina.erp.ui.app.RaizApp;
import com.domina.erp.ui.componentes.basicos.Boton;
import com.domina.erp.ui.componentes.basicos.Tamano;
import com.domina.erp.ui.componentes.basicos.Tono;
import com.domina.erp.ui.componentes.bloques.Alerta;
import com.domina.erp.ui.componentes.complejos.PaletaComandos;
import com.domina.erp.ui.componentes.entradas.ComboBuscable;
import com.domina.erp.ui.componentes.estados.Esqueleto;
import com.domina.erp.ui.componentes.overlays.Confirmacion;
import com.domina.erp.ui.componentes.overlays.Modal;
import com.domina.erp.ui.componentes.overlays.OverlayBase;
import com.domina.erp.ui.componentes.overlays.Toasts;
import com.domina.erp.ui.componentes.tabla.TipoAccion;
import com.domina.erp.ui.infra.Atajos;
import com.domina.erp.ui.infra.Comando;
import com.domina.erp.ui.infra.Errores;
import com.domina.erp.ui.infra.Formato;
import com.domina.erp.ui.infra.Navegador;
import com.domina.erp.ui.infra.Tareas;
import com.domina.erp.ui.modulos.caja.EstadoCajaObservable;
import com.domina.erp.ui.modulos.terceros.ComboClientes;
import com.domina.erp.ui.modulos.terceros.FormularioCliente;
import com.domina.erp.ui.modulos.ventas.pos.CambioPrecio;
import com.domina.erp.ui.modulos.ventas.pos.CarritoVenta;
import com.domina.erp.ui.modulos.ventas.pos.ErrorCobro;
import com.domina.erp.ui.modulos.ventas.pos.ExitoVenta;
import com.domina.erp.ui.modulos.ventas.pos.LineaCarrito;
import com.domina.erp.ui.modulos.ventas.pos.MedioPagoPos;
import com.domina.erp.ui.modulos.ventas.pos.ModalCobro;
import com.domina.erp.ui.modulos.ventas.pos.PagoUi;
import com.domina.erp.ui.modulos.ventas.pos.RejillaProductos;
import com.domina.erp.ui.modulos.ventas.pos.ResultadoCobro;
import com.domina.erp.ui.modulos.ventas.ticket.MapeoTicket;
import com.domina.erp.ui.modulos.ventas.ticket.ModalTicket;
import com.domina.erp.ui.plantillas.PantallaBase;
import com.domina.erp.ui.shell.PaginaMenu;
import com.domina.erp.ui.shell.Pantalla;
import com.domina.erp.ui.tema.Iconos;
import com.domina.erp.ui.tema.Tokens;
import com.domina.erp.ventas.controller.VentaController;
import com.domina.erp.ventas.dto.CotizacionResponse;
import com.domina.erp.ventas.dto.RegistrarVentaRequest;
import com.domina.erp.ventas.dto.VentaResponse;
import javafx.animation.PauseTransition;
import javafx.beans.value.ChangeListener;
import javafx.collections.ListChangeListener;
import javafx.event.EventHandler;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.TextInputControl;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.util.Duration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;

/**
 * Punto de venta (CU-06/07, doc 12 · 07 §8.4; decisiones de la tarea 4.4).
 * Izquierda {@link RejillaProductos} con el catálogo vendible; derecha
 * {@link CarritoVenta} con el cliente opcional ({@link ComboClientes} +
 * "Nuevo cliente") arriba.
 *
 * <ul>
 *   <li><b>Caja:</b> sigue a {@link EstadoCajaObservable}. Si la caja de esta PC
 *       no está abierta (o no está elegida) hay un banner "Abre la caja para
 *       vender" con enlace a Caja y Cobrar queda deshabilitado; el carrito se
 *       puede armar igual. Al abrir la caja se habilita solo.</li>
 *   <li><b>Cobrar (F2):</b> primero {@code cotizar}: quita las líneas que ya no
 *       se venden y aplica los precios vigentes, avisando con un toast (sin pedir
 *       confirmación); luego abre {@link ModalCobro} con los medios activos.
 *       Confirmar llama a {@code registrar} en segundo plano (la venta nace
 *       CONFIRMADA, opción B) y los errores se muestran en el modal.</li>
 *   <li><b>Respaldo local:</b> cada cambio del carrito o del cliente se guarda
 *       (400 ms después) en {@code ${domina.datos}/pos/venta-en-curso.json}
 *       ({@link ArchivoVentaEnCurso}); al entrar con el carrito vacío, si hay un
 *       respaldo, se ofrece continuarlo. Se borra al cobrar o al vaciar.</li>
 *   <li><b>Teclado</b> (solo con el POS visible y sin modal): F3 buscar, F2
 *       cobrar, {@code +}/{@code −} sobre la línea elegida, Supr la quita,
 *       Ctrl+N y la paleta "Nueva venta" vacían el carrito (con confirmación).</li>
 * </ul>
 */
@Component
@Lazy
@Pantalla(PaginaMenu.POS_VENTAS)
public class PantallaPOS extends PantallaBase {

    private static final Logger log = LoggerFactory.getLogger(PantallaPOS.class);
    private static final Duration ESPERA_RESPALDO = Duration.millis(400);
    private static final double ANCHO_CARRITO_MIN = 380;
    private static final double ANCHO_CARRITO_MAX = 480;
    /** Parte del ancho que toma el carrito (el resto es la rejilla). */
    private static final double PROPORCION_CARRITO = 0.40;
    private static final int LINEAS_EN_OFERTA = 4;
    private static final DateTimeFormatter FECHA_OFERTA = DateTimeFormatter.ofPattern("dd/MM/yyyy 'a las' HH:mm");

    private final VentaController ventas;
    private final MedioPagoController medios;
    private final ClienteController clientes;
    private final ConsultaDocumentoController consulta;
    private final EstadoCajaObservable estadoCaja;
    private final Navegador navegador;
    private final ArchivoVentaEnCurso archivo;

    private final PauseTransition esperaRespaldo = new PauseTransition(ESPERA_RESPALDO);
    private final AtomicLong ordenRespaldo = new AtomicLong();
    private final ChangeListener<EstadoCajaResponse> alCambiarCaja = (o, a, e) -> aplicarCaja(e);
    private final EventHandler<KeyEvent> teclasMasMenos = this::teclaEscrita;

    private RejillaProductos rejilla;
    private CarritoVenta carrito;
    private ComboBuscable<ClienteResumenResponse> cliente;
    private Alerta bannerCaja;
    private Boton irACaja;
    private Region cargandoCatalogo;
    private Scene escenaTeclas;
    private boolean catalogoCargado;
    private boolean cobrando;
    private boolean ofertaPendiente;
    private VentaResponse ventaRegistrada;

    public PantallaPOS(VentaController ventas, MedioPagoController medios, ClienteController clientes,
                       ConsultaDocumentoController consulta, EstadoCajaObservable estadoCaja,
                       @Lazy Navegador navegador,
                       @Value("${domina.datos:${user.home}/.domina-erp}") String carpetaDatos) {
        this.ventas = ventas;
        this.medios = medios;
        this.clientes = clientes;
        this.consulta = consulta;
        this.estadoCaja = estadoCaja;
        this.navegador = navegador;
        this.archivo = ArchivoVentaEnCurso.enCarpetaDatos(Path.of(carpetaDatos));
        esperaRespaldo.setOnFinished(e -> guardarRespaldoAhora());
    }

    @Override
    public PaginaMenu pagina() {
        return PaginaMenu.POS_VENTAS;
    }

    // ================================================================ vista

    @Override
    protected Node construir() {
        carrito = new CarritoVenta();
        rejilla = new RejillaProductos().alElegir(carrito::agregar);
        carrito.alCobrar(this::cobrar);

        cliente = ComboClientes.con(clientes)
                .permitirVacio("Cliente ocasional")
                .placeholder("Cliente (opcional)");
        Node campoCliente = cliente.nodo();
        HBox.setHgrow(campoCliente, Priority.ALWAYS);
        if (campoCliente instanceof Region r) {
            r.setMaxWidth(Double.MAX_VALUE);
            r.setMinWidth(0);
        }
        Boton nuevoCliente = Boton.secundario("Nuevo cliente", Iconos.MAS)
                .tooltip("Registrar un cliente y dejarlo elegido en esta venta")
                .alPulsar(this::nuevoCliente);
        nuevoCliente.setMinWidth(Region.USE_PREF_SIZE);
        HBox filaCliente = new HBox(Tokens.ESPACIO_SM, campoCliente, nuevoCliente);
        filaCliente.setAlignment(Pos.CENTER_LEFT);
        filaCliente.getStyleClass().add("dm-pos__cliente");
        carrito.setCliente(filaCliente);

        bannerCaja = Alerta.de(Tono.ADVERTENCIA);
        bannerCaja.setAlignment(Pos.CENTER_LEFT);
        bannerCaja.setMaxWidth(Double.MAX_VALUE);
        bannerCaja.getStyleClass().add("dm-pos__banner");
        irACaja = Boton.secundario("Abrir caja", Iconos.CAJA).tamano(Tamano.SM)
                .alPulsar(() -> navegador.ir(PaginaMenu.CAJA_APERTURA));
        irACaja.setMinWidth(Region.USE_PREF_SIZE);
        bannerCaja.conAccion(irACaja);

        Node nodoRejilla = rejilla.nodo();
        cargandoCatalogo = Esqueleto.tarjetas(8);
        cargandoCatalogo.getStyleClass().add("dm-pos__cargando");
        StackPane izquierda = new StackPane(nodoRejilla, cargandoCatalogo);
        izquierda.setAlignment(Pos.TOP_LEFT);
        izquierda.setMinSize(0, 0);
        HBox.setHgrow(izquierda, Priority.ALWAYS);

        Region nodoCarrito = (Region) carrito.nodo();
        nodoCarrito.setMinWidth(ANCHO_CARRITO_MIN);
        nodoCarrito.setMaxHeight(Double.MAX_VALUE);

        HBox cuerpo = new HBox(Tokens.ESPACIO_LG, izquierda, nodoCarrito);
        cuerpo.setMinHeight(0);
        cuerpo.setFillHeight(true);
        VBox.setVgrow(cuerpo, Priority.ALWAYS);
        // El carrito toma ~40 % del ancho (entre 380 y 480 px); la rejilla, el resto.
        cuerpo.widthProperty().addListener((o, a, w) -> nodoCarrito.setPrefWidth(
                Math.max(ANCHO_CARRITO_MIN, Math.min(ANCHO_CARRITO_MAX, w.doubleValue() * PROPORCION_CARRITO))));
        nodoCarrito.setPrefWidth(420);

        VBox raiz = new VBox(Tokens.ESPACIO_MD, bannerCaja, cuerpo);
        raiz.getStyleClass().add("dm-pos");
        raiz.setMinSize(0, 0);
        raiz.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);

        carrito.lineas().addListener((ListChangeListener<LineaCarrito>) c -> programarRespaldo());
        cliente.valorProperty().addListener((o, a, b) -> programarRespaldo());

        cargarCatalogo();
        return raiz;
    }

    @Override
    public void alMostrar() {
        super.alMostrar();
        estadoCaja.estadoProperty().addListener(alCambiarCaja);
        aplicarCaja(estadoCaja.getEstado());
        estadoCaja.refrescar();
        instalarTeclas();
        PaletaComandos.registrar(new Comando("Nueva venta", "Vacía el carrito del punto de venta", Iconos.POS,
                List.of("vaciar", "limpiar", "carrito", "venta nueva", "pos"), this::pedirNuevaVenta));
        if (carrito.lineas().isEmpty()) {
            buscarRespaldo();
        }
        rejilla.enfocarBusqueda();
    }

    @Override
    public void alOcultar() {
        super.alOcultar();
        estadoCaja.estadoProperty().removeListener(alCambiarCaja);
        quitarTeclas();
        rejilla.cerrarVariantes();
        if (esperaRespaldo.getStatus() == javafx.animation.Animation.Status.RUNNING) {
            guardarRespaldoAhora();
        }
    }

    @Override
    protected void refrescar() {
        cargarCatalogo();
        estadoCaja.refrescar();
    }

    @Override
    public boolean tieneCambiosSinGuardar() {
        return carrito != null && !carrito.lineas().isEmpty();
    }

    @Override
    public AvisoSalida avisoSalida() {
        return new AvisoSalida("¿Salir del punto de venta?",
                "Hay una venta sin cobrar (" + LogicaPos.resumenCarrito(carrito.lineas()) + "). "
                        + "La venta en curso se guardará para continuar luego.",
                "Salir", "Seguir vendiendo");
    }

    @Override
    protected void buscar() {
        rejilla.enfocarBusqueda();
    }

    /** Ctrl+N: nueva venta (como el comando de la paleta). */
    @Override
    protected void nuevo() {
        pedirNuevaVenta();
    }

    @Override
    protected void atajosExtra(Atajos registro) {
        registro.registrar(Atajos.tecla(KeyCode.F3), rejilla::enfocarBusqueda)
                .registrar(Atajos.tecla(KeyCode.F2), carrito::solicitarCobro)
                .registrar(Atajos.tecla(KeyCode.DELETE), () -> {
                    if (!focoEnTexto()) {
                        carrito.quitarSeleccionada();
                    }
                });
    }

    // ================================================================ datos

    private void cargarCatalogo() {
        tarea(Tareas.ejecutar(ventas::catalogoVenta, lista -> {
            rejilla.setProductos(LogicaPos.productos(lista));
            catalogoListo();
        }, e -> {
            log.warn("No se pudo cargar el catálogo del POS", Tareas.desenvolver(e));
            catalogoListo();
            Errores.mostrar(e);
        }));
    }

    private void catalogoListo() {
        if (!catalogoCargado) {
            catalogoCargado = true;
            cargandoCatalogo.setVisible(false);
            cargandoCatalogo.setManaged(false);
        }
    }

    private void aplicarCaja(EstadoCajaResponse e) {
        String motivo = LogicaPos.motivoCaja(e);
        carrito.setCobrarDeshabilitado(motivo != null, motivo);
        if (motivo == null) {
            bannerCaja.ocultar();
        } else {
            irACaja.setText(e.configurada() ? "Abrir caja" : "Elegir caja");
            bannerCaja.mostrar(LogicaPos.textoBannerCaja(e));
        }
    }

    // ================================================================ cliente

    private void nuevoCliente() {
        FormularioCliente.nuevo(clientes, consulta, c -> {
            ClienteResumenResponse r = LogicaPos.resumen(c);
            if (r != null) {
                cliente.setValor(r);
            }
        });
    }

    // ================================================================ cobro

    /** Contenido de la cotización + medios activos, leídos juntos al pulsar Cobrar. */
    private record Preparacion(CotizacionResponse cotizacion, List<MedioPagoPos> medios) {
    }

    private void cobrar() {
        if (cobrando || carrito.lineas().isEmpty() || OverlayBase.hayAbiertos()) {
            return;
        }
        cobrando = true;
        carrito.botonCobrar().cargando(true);
        List<LineaCarrito> enviadas = List.copyOf(carrito.lineas());
        Tareas.ejecutar(() -> new Preparacion(ventas.cotizar(LogicaPos.lineas(enviadas)),
                        LogicaPos.mediosActivos(medios.listar())),
                p -> {
                    terminarPreparacion();
                    if (!estaVisible()) {
                        return;
                    }
                    if (!enviadas.equals(List.copyOf(carrito.lineas()))) {
                        cobrar(); // el carrito cambió mientras se cotizaba: cotizar otra vez
                        return;
                    }
                    abrirCobro(p);
                },
                e -> {
                    terminarPreparacion();
                    Errores.mostrar(e);
                });
    }

    private void terminarPreparacion() {
        cobrando = false;
        carrito.botonCobrar().cargando(false);
    }

    /** Aplica la cotización (sin pedir confirmación, avisando) y abre el modal de cobro. */
    private void abrirCobro(Preparacion p) {
        CotizacionResponse c = p.cotizacion();
        Set<Long> fuera = LogicaPos.noDisponibles(c);
        if (!fuera.isEmpty()) {
            List<String> avisos = LogicaPos.avisosNoDisponibles(c, carrito.lineas());
            carrito.lineas().removeIf(l -> fuera.contains(l.variante().id()));
            avisos.forEach(Toasts::advertencia);
        }
        List<CambioPrecio> cambios = carrito.actualizarPrecios(LogicaPos.preciosVigentes(c));
        cambios.forEach(x -> Toasts.advertencia(x.mensaje()));
        if (carrito.lineas().isEmpty()) {
            Toasts.info("El carrito quedó vacío: no hay nada que cobrar.");
            return;
        }
        new ModalCobro(carrito.total(), p.medios())
                .alConfirmar(this::registrar)
                .alIrACaja(() -> navegador.ir(PaginaMenu.CAJA_APERTURA))
                .alExito(this::mostrarExito)
                .abrir();
    }

    private void registrar(List<PagoUi> pagos, Runnable alExito, Consumer<ErrorCobro> alError) {
        RegistrarVentaRequest req = LogicaPos.registro(cliente.getValor(), List.copyOf(carrito.lineas()), pagos);
        Tareas.ejecutar(() -> ventas.registrar(req), v -> {
            ventaRegistrada = v;
            // La venta ya está en la BD: el respaldo no debe ofrecerla otra vez.
            limpiarVenta();
            alExito.run();
        }, e -> {
            ErrorCobro error = LogicaPos.errorCobro(e);
            if (LogicaPos.esErrorDeCaja(error)) {
                estadoCaja.refrescar();
            }
            alError.accept(error);
        });
    }

    private void mostrarExito(ResultadoCobro r) {
        VentaResponse v = ventaRegistrada;
        BigDecimal total = v != null && v.total() != null ? v.total() : r.total();
        BigDecimal vuelto = v != null && v.vuelto() != null ? v.vuelto() : r.vuelto();
        ExitoVenta exito = new ExitoVenta(total, vuelto).detalle(LogicaPos.detalleExito(v)).alNuevaVenta(this::nuevaVenta);
        if (v != null && v.id() != null) {
            Long idVenta = v.id();
            exito.alTicket(() -> verTicket(idVenta, exito));
        }
        exito.abrir();
    }

    /** "Ver ticket (T)": pide el ticket de la venta recién registrada y lo abre encima del éxito. */
    private void verTicket(Long idVenta, ExitoVenta exito) {
        Boton boton = exito.botonTicket();
        boton.cargando(true);
        Tareas.ejecutar(() -> MapeoTicket.desde(ventas.obtenerTicket(idVenta)), ticket -> {
            boton.cargando(false);
            ModalTicket.abrir(ticket).alCerrar(exito::enfocarNuevaVenta);
        }, e -> {
            boton.cargando(false);
            log.warn("No se pudo obtener el ticket de la venta {}", idVenta, e);
            Errores.mostrar(e);
        });
    }

    /** "Nueva venta": carrito, cliente y respaldo en blanco; foco a la búsqueda. */
    private void nuevaVenta() {
        limpiarVenta();
        ventaRegistrada = null;
        rejilla.enfocarBusqueda();
    }

    private void limpiarVenta() {
        carrito.limpiar();
        cliente.setValor(null);
        esperaRespaldo.stop();
        borrarRespaldo();
    }

    /** Paleta / Ctrl+N: vacía el carrito, preguntando si tiene ítems. */
    private void pedirNuevaVenta() {
        if (carrito.lineas().isEmpty()) {
            nuevaVenta();
            return;
        }
        Confirmacion.preguntar("¿Empezar una venta nueva?",
                "Se quitarán del carrito " + LogicaPos.resumenCarrito(carrito.lineas()) + " sin cobrar.",
                "Vaciar carrito", TipoAccion.PELIGRO, "Seguir con esta venta", this::nuevaVenta, null);
    }

    // ================================================================ respaldo local

    private void programarRespaldo() {
        if (ofertaPendiente) {
            return;
        }
        if (carrito.lineas().isEmpty()) {
            esperaRespaldo.stop();
            borrarRespaldo();
            return;
        }
        esperaRespaldo.playFromStart();
    }

    private void guardarRespaldoAhora() {
        esperaRespaldo.stop();
        if (ofertaPendiente) {
            return;
        }
        if (carrito.lineas().isEmpty()) {
            borrarRespaldo();
            return;
        }
        long orden = ordenRespaldo.incrementAndGet();
        String json = RespaldoVenta.de(carrito.lineas(), cliente.getValor(),
                LocalDateTime.now().withNano(0).toString()).aJson();
        Tareas.ejecutar(() -> {
            archivo.guardar(orden, json);
            return null;
        }, r -> { }, e -> log.warn("No se pudo guardar el respaldo de la venta en curso", e));
    }

    private void borrarRespaldo() {
        long orden = ordenRespaldo.incrementAndGet();
        Tareas.ejecutar(() -> {
            archivo.borrar(orden);
            return null;
        }, r -> { }, e -> log.warn("No se pudo borrar el respaldo de la venta en curso", e));
    }

    private void buscarRespaldo() {
        tarea(Tareas.ejecutar(archivo::leer, r -> r.ifPresent(this::ofrecerRespaldo),
                e -> log.warn("No se pudo leer el respaldo de la venta en curso", e)));
    }

    /** "Continuar venta en curso": Continuar (foco; también Esc o la X) o Descartar. */
    private void ofrecerRespaldo(RespaldoVenta r) {
        if (!carrito.lineas().isEmpty() || ofertaPendiente || !estaVisible()) {
            return;
        }
        List<LineaCarrito> lineas = r.lineasCarrito();
        ofertaPendiente = true;

        // Espacio duro en "S/ 28.00" para que el monto no se parta al ajustar el texto.
        String resumen = LogicaPos.resumenCarrito(lineas).replace("S/ ", "S/\u00A0");
        Label mensaje = new Label("Quedó una venta sin cobrar en esta PC (" + resumen
                + (r.cliente() == null || r.cliente().nombre() == null ? "" : ", cliente " + r.cliente().nombre())
                + "). ¿Quieres continuarla? Los precios se actualizarán al cobrar.");
        mensaje.setWrapText(true);
        mensaje.getStyleClass().add("texto-secundario");
        VBox lista = new VBox(Tokens.ESPACIO_XS);
        lista.getStyleClass().add("dm-pos-oferta__lineas");
        lineas.stream().limit(LINEAS_EN_OFERTA).forEach(l -> {
            Label nombre = new Label(l.cantidad() + " × " + l.variante().nombreCompleto());
            nombre.getStyleClass().add("dm-pos-oferta__nombre");
            nombre.setMaxWidth(Double.MAX_VALUE);
            HBox.setHgrow(nombre, Priority.ALWAYS);
            Label sub = new Label(Formato.moneda(l.subtotal()));
            sub.getStyleClass().add("dm-pos-oferta__monto");
            sub.setMinWidth(Region.USE_PREF_SIZE);
            lista.getChildren().add(new HBox(Tokens.ESPACIO_SM, nombre, sub));
        });
        if (lineas.size() > LINEAS_EN_OFERTA) {
            int resto = lineas.size() - LINEAS_EN_OFERTA;
            Label mas = new Label(resto == 1 ? "y 1 producto más" : "y " + resto + " productos más");
            mas.getStyleClass().addAll("texto-muted", "texto-pequeno");
            lista.getChildren().add(mas);
        }
        VBox contenido = new VBox(Tokens.ESPACIO_MD, mensaje, lista);

        Boton descartar = Boton.secundario("Descartar", Iconos.ELIMINAR);
        Boton continuar = Boton.primario("Continuar venta", Iconos.POS);
        boolean[] descartada = {false};
        Modal modal = Modal.nuevo("Continuar venta en curso").ancho(Tokens.ANCHO_MODAL_SM)
                .contenido(contenido).pie(descartar, continuar).focoInicial(continuar);
        String cuando = textoGuardado(r.guardado());
        if (cuando != null) {
            modal.subtitulo("Guardada el " + cuando);
        }
        modal.alCerrar(() -> {
            ofertaPendiente = false;
            if (descartada[0]) {
                borrarRespaldo();
            } else if (carrito.lineas().isEmpty()) {
                carrito.lineas().setAll(lineas);
                cliente.setValor(r.clienteCombo());
                carrito.seleccionar(lineas.size() - 1);
                Toasts.info("Se recuperó la venta en curso.");
            }
        });
        descartar.setOnAction(e -> {
            descartada[0] = true;
            modal.cerrar();
        });
        continuar.setOnAction(e -> modal.cerrar());
        modal.abrir();
    }

    private static String textoGuardado(String iso) {
        if (iso == null || iso.isBlank()) {
            return null;
        }
        try {
            return FECHA_OFERTA.format(LocalDateTime.parse(iso));
        } catch (DateTimeParseException ex) {
            return null;
        }
    }

    // ================================================================ teclado

    /** {@code +}/{@code −} sobre la línea elegida, aunque el foco esté en la rejilla (no en un campo de texto). */
    private void teclaEscrita(KeyEvent e) {
        if (e.isConsumed() || OverlayBase.hayAbiertos() || focoEnTexto() || rejilla.variantesAbiertas()) {
            return;
        }
        String c = e.getCharacter();
        if ("+".equals(c)) {
            carrito.sumarSeleccionada(1);
            e.consume();
        } else if ("-".equals(c)) {
            carrito.sumarSeleccionada(-1);
            e.consume();
        }
    }

    private boolean focoEnTexto() {
        Scene s = escenaTeclas != null ? escenaTeclas : vista().getScene();
        return s != null && s.getFocusOwner() instanceof TextInputControl;
    }

    private void instalarTeclas() {
        quitarTeclas();
        Scene s = vista().getScene();
        if (s == null && RaizApp.actual() != null) {
            s = RaizApp.actual().escena();
        }
        if (s != null) {
            escenaTeclas = s;
            s.addEventHandler(KeyEvent.KEY_TYPED, teclasMasMenos);
        }
    }

    private void quitarTeclas() {
        if (escenaTeclas != null) {
            escenaTeclas.removeEventHandler(KeyEvent.KEY_TYPED, teclasMasMenos);
            escenaTeclas = null;
        }
    }

    // ================================================================ para pruebas de UI

    CarritoVenta carrito() {
        return carrito;
    }

    RejillaProductos rejilla() {
        return rejilla;
    }

    ComboBuscable<ClienteResumenResponse> cliente() {
        return cliente;
    }

    Optional<RespaldoVenta> respaldoGuardado() {
        return archivo.leer();
    }
}
