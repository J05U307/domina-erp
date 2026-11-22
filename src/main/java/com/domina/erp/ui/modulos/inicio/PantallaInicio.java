package com.domina.erp.ui.modulos.inicio;

import com.domina.erp.caja.controller.CajaController;
import com.domina.erp.caja.dto.EstadoCajaResponse;
import com.domina.erp.caja.dto.SesionCajaResponse;
import com.domina.erp.compras.controller.CompraController;
import com.domina.erp.inventario.controller.InsumoController;
import com.domina.erp.inventario.dto.InsumoFiltro;
import com.domina.erp.inventario.dto.InsumoResponse;
import com.domina.erp.inventario.dto.MovimientoFiltro;
import com.domina.erp.inventario.dto.MovimientoInventarioResponse;
import com.domina.erp.seguridad.dto.UsuarioSesionResponse;
import com.domina.erp.shared.enums.Estado;
import com.domina.erp.shared.session.SesionUsuario;
import com.domina.erp.ui.componentes.basicos.Badge;
import com.domina.erp.ui.componentes.basicos.Boton;
import com.domina.erp.ui.componentes.basicos.Tamano;
import com.domina.erp.ui.componentes.basicos.Tono;
import com.domina.erp.ui.componentes.bloques.Tarjeta;
import com.domina.erp.ui.componentes.bloques.TarjetaKpi;
import com.domina.erp.ui.componentes.entradas.RangoFechas;
import com.domina.erp.ui.componentes.estados.EstadoVacio;
import com.domina.erp.ui.infra.Formato;
import com.domina.erp.ui.infra.Navegador;
import com.domina.erp.ui.infra.Tareas;
import com.domina.erp.ui.plantillas.PantallaDashboard;
import com.domina.erp.ui.modulos.caja.EstadoCajaObservable;
import com.domina.erp.ui.modulos.caja.LogicaCaja;
import com.domina.erp.ui.modulos.compras.AbrirCompra;
import com.domina.erp.ui.modulos.ventas.LogicaPos;
import com.domina.erp.ventas.controller.VentaController;
import com.domina.erp.ui.shell.FiltroInicial;
import com.domina.erp.ui.shell.PaginaMenu;
import com.domina.erp.ui.shell.Pantalla;
import com.domina.erp.ui.tema.Iconos;
import com.domina.erp.ui.tema.Tokens;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.scene.layout.Region;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Lazy;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/**
 * Inicio por rol (doc 12 · 09-3 tarea 2.5): saludo, KPIs de insumos, lista de
 * bajo stock, últimos movimientos, accesos rápidos y la tarjeta "Caja" (estado de
 * la caja de esta PC: esperado y desde cuándo si está abierta, "Abrir caja" si
 * no; ADMINISTRADOR y CAJERO) con "Ventas de hoy" al lado (total y cantidad de
 * {@code VentaController.resumenHoy()}; el CAJERO ve las suyas; clic → POS),
 * según el rol de la sesión.
 *
 * <p>Los datos salen de {@code InsumoController.listar} (conteos con páginas
 * pequeñas) y {@code listarMovimientos} (sin insumo = todos). El backend no
 * tiene un filtro "sin stock": se cuenta sobre los 100 insumos con menos stock
 * de la lista "bajo stock" (que incluye los de stock 0).</p>
 *
 * <p>La pantalla es singleton y su rejilla se arma una vez; al mostrarse se
 * ocultan las tarjetas que el rol no puede ver ({@link #refrescarPermisos()}).
 * Cada tarjeta de {@code Bajo stock} abre Insumos con
 * {@link FiltroInicial#bajoStock()} (lo consume la pantalla de Insumos,
 * Fase 3, con {@code ConParametro<FiltroInicial>}).</p>
 */
@Component
@Lazy
@Pantalla(PaginaMenu.INICIO)
public class PantallaInicio extends PantallaDashboard {

    private static final Logger log = LoggerFactory.getLogger(PantallaInicio.class);
    private static final int FILAS = 5;
    private static final int MUESTRA_BAJO_STOCK = 100;

    private final InsumoController insumos;
    private final CompraController compras;
    private final SesionUsuario sesion;
    private final Navegador navegador;
    private final CajaController caja;
    private final EstadoCajaObservable estadoCaja;
    private final VentaController ventas;

    private TarjetaKpi kpiActivos;
    private TarjetaKpi kpiBajo;
    private TarjetaKpi kpiSin;
    private TarjetaKpi kpiBorradores;
    private Tarjeta tarjetaAccesos;
    private Tarjeta tarjetaBajoStock;
    private Tarjeta tarjetaMovimientos;
    private Tarjeta tarjetaCaja;
    private Tarjeta tarjetaVentas;
    private Label tituloVentas;
    private Label montoVentas;
    private Label cantidadVentas;
    private Badge badgeCaja;
    private VBox contenidoCaja;
    private FlowPane accesos;
    private VBox listaBajoStock;
    private VBox listaMovimientos;

    private record Datos(long activos, long bajo, long sin, long borradores, List<InsumoResponse> bajos,
                          List<MovimientoInventarioResponse> movimientos) {
    }

    public PantallaInicio(InsumoController insumos, CompraController compras, CajaController caja,
                          EstadoCajaObservable estadoCaja, VentaController ventas, SesionUsuario sesion,
                          @Lazy Navegador navegador) {
        this.ventas = ventas;
        this.insumos = insumos;
        this.compras = compras;
        this.caja = caja;
        this.estadoCaja = estadoCaja;
        this.sesion = sesion;
        this.navegador = navegador;
    }

    @Override
    public PaginaMenu pagina() {
        return PaginaMenu.INICIO;
    }

    @Override
    protected Node construir() {
        Node raiz = super.construir();
        refrescarPermisos();
        return raiz;
    }

    @Override
    protected void armar() {
        encabezado().setSubtitulo(Formato.fechaLarga(LocalDate.now()));
        encabezado().tituloLabel().setText(saludo());

        kpiActivos = kpi("Insumos activos", Iconos.INSUMO, Tono.PRIMARIO);
        kpiBajo = kpi("Bajo stock", Iconos.ALERTA, Tono.ADVERTENCIA)
                .alPulsar(() -> navegador.ir(PaginaMenu.INSUMOS, FiltroInicial.bajoStock()));
        kpiSin = kpi("Sin stock", Iconos.ERROR, Tono.PELIGRO);
        kpiBorradores = kpi("Compras en borrador", Iconos.COMPRA, Tono.INFO)
                .alPulsar(() -> navegador.ir(PaginaMenu.COMPRAS, FiltroInicial.comprasBorrador()));

        contenidoCaja = new VBox(Tokens.ESPACIO_MD);
        // Caja y "Ventas de hoy" comparten fila: 2 + 1 columnas con 3, 1 + 1 con 2.
        tarjetaCaja = agregar(tarjetaCaja(), columnas -> columnas >= 3 ? 2 : 1);
        tarjetaVentas = agregar(tarjetaVentas(), 1);
        accesos = new FlowPane(Tokens.ESPACIO_MD, Tokens.ESPACIO_MD);
        listaBajoStock = new VBox(Tokens.ESPACIO_SM);
        listaMovimientos = new VBox(Tokens.ESPACIO_SM);
        tarjetaAccesos = tarjetaAncha("Accesos rápidos", accesos);
        tarjetaBajoStock = tarjeta("Insumos con bajo stock", listaBajoStock);
        tarjetaMovimientos = tarjeta("Últimos movimientos", listaMovimientos);
    }

    @Override
    protected void refrescarPermisos() {
        super.refrescarPermisos();
        if (accesos == null) {
            return;
        }
        String rol = rol();
        boolean kpis = LogicaInicio.verKpisInsumos(rol);
        mostrar(kpiActivos, kpis);
        mostrar(kpiBajo, kpis);
        mostrar(kpiSin, kpis);
        boolean borradores = LogicaInicio.verComprasBorrador(rol);
        mostrar(kpiBorradores, borradores);
        mostrar(kpiActivos.getParent(), kpis || borradores);
        mostrar(tarjetaBajoStock, LogicaInicio.verBajoStock(rol));
        mostrar(tarjetaMovimientos, LogicaInicio.verMovimientos(rol));
        mostrar(tarjetaCaja, LogicaInicio.verCaja(rol));
        mostrar(tarjetaVentas, LogicaInicio.verVentasHoy(rol));
        tituloVentas.setText(LogicaInicio.tituloVentasHoy(rol));
        encabezado().tituloLabel().setText(saludo());
        encabezado().setSubtitulo(Formato.fechaLarga(LocalDate.now()));
        pintarAccesos(rol);
    }

    @Override
    protected void cargar(RangoFechas.Rango rango) {
        String rol = rol();
        boolean kpis = LogicaInicio.verKpisInsumos(rol);
        boolean bajoStock = LogicaInicio.verBajoStock(rol);
        boolean movimientos = LogicaInicio.verMovimientos(rol);
        boolean borradores = LogicaInicio.verComprasBorrador(rol);
        if (LogicaInicio.verCaja(rol)) {
            cargarCaja();
        }
        if (LogicaInicio.verVentasHoy(rol)) {
            cargarVentas();
        }
        if (!bajoStock && !movimientos && !borradores) {
            return;
        }
        tarea(Tareas.ejecutar(() -> leer(kpis, bajoStock, movimientos, borradores), this::pintar, e -> {
            log.warn("No se pudo cargar el Inicio", e);
            pintarError();
        }));
    }

    // ===== Datos (hilo de fondo) =====

    private Datos leer(boolean kpis, boolean bajoStock, boolean movimientos, boolean borradores) {
        long enBorrador = borradores ? compras.contarBorradores() : 0;
        long activos = kpis
                ? insumos.listar(new InsumoFiltro(null, Estado.ACTIVO, null), PageRequest.of(0, 1)).getTotalElements()
                : 0;
        long bajo = 0;
        long sin = 0;
        List<InsumoResponse> bajos = List.of();
        if (bajoStock) {
            var pagina = insumos.listar(new InsumoFiltro(null, Estado.ACTIVO, true),
                    PageRequest.of(0, MUESTRA_BAJO_STOCK, Sort.by("stockActual", "nombre")));
            bajo = pagina.getTotalElements();
            sin = LogicaInicio.contarSinStock(pagina.getContent());
            bajos = pagina.getContent().stream().limit(FILAS).toList();
        }
        List<MovimientoInventarioResponse> ultimos = movimientos
                ? insumos.listarMovimientos(null, new MovimientoFiltro(null, null, null),
                        PageRequest.of(0, FILAS, Sort.by(Sort.Direction.DESC, "fecha"))).getContent()
                : List.of();
        return new Datos(activos, bajo, sin, enBorrador, bajos, ultimos);
    }

    // ===== Caja de esta PC =====

    private record DatosCaja(EstadoCajaResponse estado, SesionCajaResponse sesion) {
    }

    private void cargarCaja() {
        tarea(Tareas.ejecutar(() -> {
            EstadoCajaResponse e = caja.estado();
            return new DatosCaja(e, e.abierta() ? caja.sesionActual().orElse(null) : null);
        }, d -> {
            estadoCaja.publicar(d.estado());
            pintarCaja(d);
        }, e -> {
            log.warn("No se pudo consultar la caja en Inicio", Tareas.desenvolver(e));
            badgeCaja.setVisible(false);
            Label aviso = new Label("No se pudo consultar la caja. Presiona F5 para reintentar.");
            aviso.getStyleClass().addAll("texto-muted", "texto-pequeno");
            aviso.setWrapText(true);
            contenidoCaja.getChildren().setAll(aviso);
        }));
    }

    /** Tarjeta "Caja": título + estado arriba; el contenido lo pone {@link #pintarCaja}. */
    private Tarjeta tarjetaCaja() {
        Label titulo = new Label("Caja");
        titulo.getStyleClass().addAll("texto-subtitulo", "dm-tablero__titulo");
        badgeCaja = Badge.de("", Tono.NEUTRO);
        badgeCaja.setVisible(false);
        Region resorte = new Region();
        HBox.setHgrow(resorte, Priority.ALWAYS);
        HBox cabecera = new HBox(Tokens.ESPACIO_SM, titulo, resorte, badgeCaja);
        cabecera.setAlignment(Pos.CENTER_LEFT);
        Tarjeta t = new Tarjeta(cabecera, contenidoCaja);
        t.getStyleClass().addAll("dm-tablero__tarjeta", "dm-inicio__caja");
        return t;
    }

    private void pintarCaja(DatosCaja d) {
        EstadoCajaResponse e = d.estado();
        LocalDate hoy = LocalDate.now();
        if (!e.configurada()) {
            ponerBadgeCaja("Sin elegir", Tono.NEUTRO);
            contenidoCaja.getChildren().setAll(filaCaja(textoCaja("Esta PC aún no tiene una caja asignada."),
                    Boton.primario("Elegir caja", Iconos.CAJA).alPulsar(() -> navegador.ir(PaginaMenu.CAJA_APERTURA))));
            return;
        }
        if (!e.abierta() || d.sesion() == null) {
            ponerBadgeCaja("Cerrada", Tono.NEUTRO);
            String nombre = e.caja() == null ? "La caja" : e.caja().nombre();
            contenidoCaja.getChildren().setAll(filaCaja(textoCaja(nombre + " está cerrada. Ábrela para empezar a vender."),
                    Boton.primario("Abrir caja", Iconos.CAJA).alPulsar(() -> navegador.ir(PaginaMenu.CAJA_APERTURA))));
            return;
        }
        SesionCajaResponse s = d.sesion();
        boolean otroDia = LogicaCaja.avisoInicio(e, hoy);
        ponerBadgeCaja(otroDia ? "Abierta desde otro día" : "Abierta", otroDia ? Tono.ADVERTENCIA : Tono.EXITO);
        Label monto = new Label(Formato.moneda(s.montoEsperado()));
        monto.getStyleClass().add("dm-inicio__caja-monto");
        Label etiqueta = new Label("Esperado en caja");
        etiqueta.getStyleClass().addAll("texto-muted", "texto-pequeno");
        Label desde = textoCaja(LogicaCaja.textoInicioAbierta(e.caja() == null ? null : e.caja().nombre(),
                s.fechaApertura(), hoy));
        VBox cifra = new VBox(2, etiqueta, monto, desde);
        Boton ir = Boton.secundario("Ir a caja", Iconos.FLECHA_DER).alPulsar(() -> navegador.ir(PaginaMenu.CAJA_APERTURA));
        contenidoCaja.getChildren().setAll(filaCaja(cifra, ir));
    }

    // ===== Ventas de hoy =====

    /** Tarjeta "Ventas de hoy" (una columna, junto a la de Caja): total y cantidad; clic → POS. */
    private Tarjeta tarjetaVentas() {
        tituloVentas = new Label("Ventas de hoy");
        tituloVentas.getStyleClass().addAll("texto-subtitulo", "dm-tablero__titulo");
        Region resorte = new Region();
        HBox.setHgrow(resorte, Priority.ALWAYS);
        HBox cabecera = new HBox(Tokens.ESPACIO_SM, tituloVentas, resorte, Iconos.crear(Iconos.POS, Tokens.ICONO_MD));
        cabecera.setAlignment(Pos.CENTER_LEFT);
        cabecera.getStyleClass().add("dm-inicio__ventas-cabecera");

        Label etiqueta = new Label("Total vendido");
        etiqueta.getStyleClass().addAll("texto-muted", "texto-pequeno");
        montoVentas = new Label("—");
        montoVentas.getStyleClass().add("dm-inicio__caja-monto");
        cantidadVentas = textoCaja("Consultando…");
        VBox cifra = new VBox(2, etiqueta, montoVentas, cantidadVentas);
        Boton ir = Boton.secundario("Vender", Iconos.FLECHA_DER).alPulsar(() -> navegador.ir(PaginaMenu.POS_VENTAS));
        Tarjeta t = new Tarjeta(cabecera, filaCaja(cifra, ir))
                .interactiva(() -> navegador.ir(PaginaMenu.POS_VENTAS));
        t.getStyleClass().addAll("dm-tablero__tarjeta", "dm-inicio__ventas");
        return t;
    }

    private void cargarVentas() {
        tarea(Tareas.ejecutar(ventas::resumenHoy, r -> {
            montoVentas.setText(Formato.moneda(r.total() == null ? BigDecimal.ZERO : r.total()));
            cantidadVentas.setText(LogicaPos.textoCantidadVentas(r.cantidad()));
        }, e -> {
            log.warn("No se pudo consultar las ventas de hoy", Tareas.desenvolver(e));
            montoVentas.setText("—");
            cantidadVentas.setText("No se pudo consultar. Presiona F5 para reintentar.");
        }));
    }

    /** Texto o cifra a la izquierda y la acción a la derecha (Caja ocupa una o dos columnas). */
    private static HBox filaCaja(Node izquierda, Boton accion) {
        Region resorte = new Region();
        HBox.setHgrow(resorte, Priority.ALWAYS);
        HBox.setHgrow(izquierda, Priority.SOMETIMES);
        accion.setMinWidth(Region.USE_PREF_SIZE);
        HBox fila = new HBox(Tokens.ESPACIO_LG, izquierda, resorte, accion);
        fila.setAlignment(Pos.CENTER_LEFT);
        return fila;
    }

    private void ponerBadgeCaja(String texto, Tono tono) {
        Badge nuevo = Badge.de(texto, tono);
        HBox cabecera = (HBox) badgeCaja.getParent();
        int i = cabecera.getChildren().indexOf(badgeCaja);
        cabecera.getChildren().set(i, nuevo);
        badgeCaja = nuevo;
    }

    private static Label textoCaja(String texto) {
        Label l = new Label(texto);
        l.getStyleClass().add("texto-secundario");
        l.setWrapText(true);
        return l;
    }

    // ===== Pintado (hilo de UI) =====

    private void pintar(Datos d) {
        kpiActivos.setValor(d.activos());
        kpiBajo.setValor(d.bajo());
        kpiSin.setValor(d.sin());
        kpiBorradores.setValor(d.borradores());
        listaBajoStock.getChildren().setAll(d.bajos().isEmpty()
                ? List.of(EstadoVacio.sinDatos(Iconos.EXITO, "Todo en orden", "No hay insumos con bajo stock.", null))
                : d.bajos().stream().map(this::filaInsumo).toList());
        listaMovimientos.getChildren().setAll(d.movimientos().isEmpty()
                ? List.of(EstadoVacio.sinDatos(Iconos.KARDEX, "Sin movimientos", "Aún no hay movimientos de inventario.", null))
                : d.movimientos().stream().map(this::filaMovimiento).toList());
    }

    private void pintarError() {
        kpiActivos.setTexto("—");
        kpiBajo.setTexto("—");
        kpiSin.setTexto("—");
        kpiBorradores.setTexto("—");
        Label aviso = new Label("No se pudieron cargar los datos. Presiona F5 para reintentar.");
        aviso.getStyleClass().addAll("texto-muted", "texto-pequeno");
        listaBajoStock.getChildren().setAll(aviso);
    }

    private Node filaInsumo(InsumoResponse i) {
        String unidad = i.unidadBase() == null ? "" : i.unidadBase().simbolo();
        Label nombre = new Label(i.nombre());
        Label stock = new Label(Formato.cantidad(i.stockActual()) + " / mín. "
                + Formato.cantidad(i.stockMinimo()) + " " + unidad);
        stock.getStyleClass().addAll("texto-muted", "texto-pequeno");
        boolean sin = i.stockActual() == null || i.stockActual().signum() <= 0;
        Badge badge = Badge.de(sin ? "Sin stock" : "Bajo", sin ? Tono.PELIGRO : Tono.ADVERTENCIA);
        if (LogicaInicio.puedeRegistrarCompra(rol())) {
            // Abre una compra nueva con este insumo ya agregado como primera línea.
            Boton registrar = Boton.fantasma("Registrar compra", Iconos.COMPRA).tamano(Tamano.SM)
                    .alPulsar(() -> navegador.ir(PaginaMenu.COMPRAS, AbrirCompra.conInsumo(i)));
            HBox derecha = new HBox(Tokens.ESPACIO_SM, badge, registrar);
            derecha.setAlignment(Pos.CENTER_RIGHT);
            return fila(new VBox(2, nombre, stock), derecha);
        }
        return fila(new VBox(2, nombre, stock), badge);
    }

    private Node filaMovimiento(MovimientoInventarioResponse m) {
        Label insumo = new Label(m.insumo());
        Label detalle = new Label(Formato.fechaHora(m.fecha()) + " · " + Formato.cantidad(m.cantidad())
                + " " + m.unidad());
        detalle.getStyleClass().addAll("texto-muted", "texto-pequeno");
        Tono tono = m.tipo().esEntrada() ? Tono.EXITO : Tono.INFO;
        return fila(new VBox(2, insumo, detalle), Badge.de(Formato.legible(m.tipo()), tono));
    }

    private static Node fila(Node texto, Node derecha) {
        Region resorte = new Region();
        HBox.setHgrow(resorte, Priority.ALWAYS);
        HBox fila = new HBox(Tokens.ESPACIO_SM, texto, resorte, derecha);
        fila.setAlignment(Pos.CENTER_LEFT);
        return fila;
    }

    private void pintarAccesos(String rol) {
        accesos.getChildren().setAll(LogicaInicio.accesosRapidos(rol).stream().map(this::acceso).toList());
    }

    private Node acceso(PaginaMenu pagina) {
        Label titulo = new Label(pagina.titulo());
        titulo.getStyleClass().add("texto-subtitulo");
        HBox contenido = new HBox(Tokens.ESPACIO_SM, Iconos.crear(pagina.icono(), Tokens.ICONO_MD), titulo);
        contenido.setAlignment(Pos.CENTER_LEFT);
        Tarjeta t = new Tarjeta(contenido).interactiva(() -> navegador.ir(pagina));
        t.setMinWidth(200);
        return t;
    }

    // ===== Utilidades =====

    private String saludo() {
        UsuarioSesionResponse u = sesion.getUsuario();
        return LogicaInicio.saludoCompleto(LocalTime.now(), u == null ? null : u.nombres());
    }

    private String rol() {
        UsuarioSesionResponse u = sesion.getUsuario();
        return u == null ? "" : u.rol();
    }

    private static void mostrar(Node nodo, boolean visible) {
        nodo.setVisible(visible);
        nodo.setManaged(visible);
    }
}
