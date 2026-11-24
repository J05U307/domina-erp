package com.domina.erp.ui.modulos.inicio;

import com.domina.erp.caja.controller.CajaController;
import com.domina.erp.compras.controller.CompraController;
import com.domina.erp.inventario.controller.InsumoController;
import com.domina.erp.reportes.controller.ReporteController;
import com.domina.erp.seguridad.Roles;
import com.domina.erp.seguridad.dto.UsuarioSesionResponse;
import com.domina.erp.shared.session.SesionUsuario;
import com.domina.erp.ui.componentes.basicos.Boton;
import com.domina.erp.ui.componentes.basicos.Tamano;
import com.domina.erp.ui.componentes.bloques.Alerta;
import com.domina.erp.ui.componentes.entradas.RangoFechas;
import com.domina.erp.ui.infra.Formato;
import com.domina.erp.ui.infra.Navegador;
import com.domina.erp.ui.modulos.caja.EstadoCajaObservable;
import com.domina.erp.ui.modulos.compras.AbrirCompra;
import com.domina.erp.ui.modulos.inicio.LogicaInicio.AccionPrincipal;
import com.domina.erp.ui.modulos.inicio.LogicaInicio.Aviso;
import com.domina.erp.ui.modulos.inicio.LogicaInicio.Ubicacion;
import com.domina.erp.ui.plantillas.PantallaDashboard;
import com.domina.erp.ui.shell.FiltroInicial;
import com.domina.erp.ui.shell.PaginaMenu;
import com.domina.erp.ui.shell.Pantalla;
import com.domina.erp.ui.tema.Iconos;
import com.domina.erp.ui.tema.Tokens;
import com.domina.erp.ventas.controller.VentaController;
import javafx.scene.Cursor;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.Pane;
import javafx.scene.layout.VBox;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Inicio por rol (doc 12 · 07 §3): un panel vivo con lo que cada rol necesita al empezar el día.
 *
 * <ul>
 *   <li><b>Encabezado</b>: saludo según la hora con el primer nombre, fecha larga, "Actualizado a
 *       las …" y la acción principal del rol ({@link LogicaInicio#accionPrincipal}; también
 *       {@code Ctrl+N}).</li>
 *   <li><b>Avisos</b> clicables (caja abierta de otro día, insumos sin stock, compras en borrador)
 *       entre el encabezado y los KPIs; sin avisos, la franja no ocupa lugar.</li>
 *   <li><b>KPIs</b> en filas parejas y la <b>rejilla</b> de tarjetas del rol
 *       ({@link LogicaInicio#distribucion}: sin huecos con 1, 2 o 3 columnas). Cada rol es un
 *       {@link TableroRol}: {@link TableroAdmin}, {@link TableroCajero}, {@link TableroCompras},
 *       {@link TableroAlmacen}.</li>
 * </ul>
 *
 * <p>La pantalla es singleton: el tablero de cada rol se arma la primera vez que se muestra con ese
 * rol (al cambiar de usuario se ocultan las tarjetas del anterior). La primera carga muestra
 * esqueletos; al volver a la página y con {@code F5} se recarga en sitio.</p>
 */
@Component
@Lazy
@Pantalla(PaginaMenu.INICIO)
public class PantallaInicio extends PantallaDashboard {

    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm");

    private final ReporteController reportes;
    private final InsumoController insumos;
    private final CompraController compras;
    private final CajaController caja;
    private final EstadoCajaObservable estadoCaja;
    private final VentaController ventas;
    private final SesionUsuario sesion;
    private final Navegador navegador;

    private final Map<String, TableroRol> tableros = new HashMap<>();
    private TableroRol actual;
    private String rolActual;

    private final VBox avisos = new VBox();
    private final VBox zonaKpis = new VBox();
    private final Label actualizado = new Label();
    private Boton accion;
    private AccionPrincipal accionActual;

    public PantallaInicio(ReporteController reportes, InsumoController insumos, CompraController compras,
                          CajaController caja, EstadoCajaObservable estadoCaja, VentaController ventas,
                          SesionUsuario sesion, @Lazy Navegador navegador) {
        this.reportes = reportes;
        this.insumos = insumos;
        this.compras = compras;
        this.caja = caja;
        this.estadoCaja = estadoCaja;
        this.ventas = ventas;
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
        // Avisos y KPIs del rol van justo debajo del encabezado (la fila de KPIs del tablero es un
        // FlowPane que deja huecos; la de Inicio reparte las tarjetas en filas parejas).
        if (encabezado().getParent() instanceof Pane contenedor) {
            int i = contenedor.getChildren().indexOf(encabezado());
            contenedor.getChildren().addAll(i + 1, List.of(avisos, zonaKpis));
        }
        return raiz;
    }

    @Override
    protected void armar() {
        avisos.getStyleClass().add("dm-inicio__avisos");
        zonaKpis.getStyleClass().add("dm-inicio__kpis");
        mostrar(avisos, false);
        actualizado.getStyleClass().add("dm-inicio__actualizado");
        mostrar(actualizado, false);
        accion = Boton.primario("", Iconos.POS).tamano(Tamano.LG).atajo("Ctrl+N").alPulsar(this::nuevo);
        encabezado().acciones().agregarNodo(actualizado);
        encabezado().acciones().agregarNodo(accion);
        pintarEncabezado();
    }

    @Override
    protected void refrescarPermisos() {
        super.refrescarPermisos();
        if (accion != null) {
            pintarEncabezado();
            activar();
        }
    }

    @Override
    protected void cargar(RangoFechas.Rango rango) {
        activar();
        if (actual != null) {
            actual.cargar();
        }
    }

    /** {@code Ctrl+N} y el botón del encabezado: la acción principal del rol. */
    @Override
    protected void nuevo() {
        if (accionActual == null) {
            return;
        }
        switch (accionActual) {
            case REGISTRAR_COMPRA -> navegador.ir(PaginaMenu.COMPRAS, AbrirCompra.nueva());
            default -> navegador.ir(accionActual.destino);
        }
    }

    // ===== Rol =====

    /** Muestra el tablero del rol de la sesión (lo arma la primera vez) y oculta los demás. */
    private void activar() {
        String rol = rol();
        if (rol.equals(rolActual) && actual != null) {
            return;
        }
        rolActual = rol;
        tableros.values().forEach(t -> visibles(t, false));
        actual = tableros.computeIfAbsent(rol, this::crearTablero);
        visibles(actual, true);
        zonaKpis.getChildren().setAll(actual.kpis());
        mostrar(zonaKpis, !actual.kpis().getChildren().isEmpty());
        pintarAvisos(List.of());
        mostrar(actualizado, false);
    }

    private TableroRol crearTablero(String rol) {
        TableroRol.Contexto ctx = new TableroRol.Contexto(navegador, t -> tarea(t), this::pintarAvisos,
                this::marcarActualizado);
        TableroRol t;
        if (Roles.ADMINISTRADOR.equals(rol)) {
            t = new TableroAdmin(ctx, reportes, insumos);
        } else if (Roles.CAJERO.equals(rol)) {
            t = new TableroCajero(ctx, caja, estadoCaja, ventas);
        } else if (Roles.COMPRAS.equals(rol)) {
            t = new TableroCompras(ctx, insumos, compras, reportes);
        } else if (Roles.ALMACEN.equals(rol)) {
            t = new TableroAlmacen(ctx, insumos);
        } else {
            t = new TableroVacio(ctx, rol);
        }
        for (Ubicacion u : LogicaInicio.distribucion(rol)) {
            agregar(t.tarjeta(u.bloque()), u.ancho());
        }
        return t;
    }

    private void visibles(TableroRol t, boolean visible) {
        for (Ubicacion u : LogicaInicio.distribucion(rolDe(t))) {
            mostrar(t.tarjeta(u.bloque()), visible);
        }
    }

    private String rolDe(TableroRol t) {
        return tableros.entrySet().stream().filter(e -> e.getValue() == t).map(Map.Entry::getKey)
                .findFirst().orElse("");
    }

    // ===== Encabezado y avisos =====

    private void pintarEncabezado() {
        UsuarioSesionResponse u = sesion.getUsuario();
        encabezado().tituloLabel().setText(LogicaInicio.saludoCompleto(LocalTime.now(), u == null ? null : u.nombres()));
        encabezado().setSubtitulo(Formato.fechaLarga(LocalDate.now()));
        accionActual = LogicaInicio.accionPrincipal(rol());
        mostrar(accion, accionActual != null);
        if (accionActual != null) {
            accion.setText(accionActual.texto);
            accion.setGraphic(Iconos.crear(switch (accionActual) {
                case NUEVA_VENTA -> Iconos.POS;
                case REGISTRAR_COMPRA -> Iconos.COMPRA;
                case MERMA_AJUSTE -> Iconos.MERMA;
            }, Tokens.ICONO_MD));
        }
    }

    private void marcarActualizado() {
        actualizado.setText("Actualizado a las " + HORA.format(LocalTime.now()));
        mostrar(actualizado, true);
    }

    /**
     * Avisos que el usuario cerró con la X. Solo duran la sesión: la pantalla es un
     * bean que el Navegador destruye al cerrar sesión, así que al volver a entrar
     * los avisos aparecen de nuevo. Si el texto cambia (p. ej. otro insumo sin
     * stock) es otro aviso y vuelve a mostrarse.
     */
    private final java.util.Set<String> avisosCerrados = new java.util.HashSet<>();

    private void pintarAvisos(List<Aviso> lista) {
        List<Aviso> visibles = lista.stream()
                .filter(a -> !avisosCerrados.contains(claveAviso(a)))
                .toList();
        avisos.getChildren().setAll(visibles.stream().map(this::aviso).toList());
        mostrar(avisos, !visibles.isEmpty());
    }

    private static String claveAviso(Aviso a) {
        return a.tipo() + "|" + a.texto();
    }

    private void cerrarAviso(Aviso a, Node nodo) {
        avisosCerrados.add(claveAviso(a));
        com.domina.erp.ui.tema.Movimiento.salir(nodo, () -> {
            avisos.getChildren().remove(nodo);
            mostrar(avisos, !avisos.getChildren().isEmpty());
        });
    }

    private Node aviso(Aviso a) {
        Runnable ir = switch (a.tipo()) {
            case CAJA_OTRO_DIA -> () -> navegador.ir(PaginaMenu.CAJA_APERTURA);
            case SIN_STOCK -> () -> navegador.ir(PaginaMenu.INSUMOS, FiltroInicial.bajoStock());
            case COMPRAS_BORRADOR -> () -> navegador.ir(PaginaMenu.COMPRAS, FiltroInicial.comprasBorrador());
        };
        Alerta alerta = Alerta.de(a.tono());
        alerta.conAccion(PiezasInicio.enlace(a.accion(), ir));
        alerta.mostrar(a.texto());
        alerta.getStyleClass().add("dm-inicio__aviso");
        alerta.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        // El texto ocupa el ancho libre: la acción queda pegada a la derecha.
        alerta.getChildren().stream().filter(n -> n instanceof Label).findFirst()
                .ifPresent(t -> javafx.scene.layout.HBox.setHgrow(t, javafx.scene.layout.Priority.ALWAYS));
        Boton cerrar = Boton.icono(Iconos.CERRAR, "Ocultar este aviso hasta la próxima sesión");
        cerrar.getStyleClass().add("dm-inicio__aviso-cerrar");
        cerrar.alPulsar(() -> cerrarAviso(a, alerta));
        // Que el clic en la X no dispare también la navegación de la alerta.
        cerrar.addEventHandler(javafx.scene.input.MouseEvent.MOUSE_CLICKED, javafx.event.Event::consume);
        alerta.getChildren().add(cerrar);
        alerta.setCursor(Cursor.HAND);
        alerta.setOnMouseClicked(e -> {
            if (e.getButton() == MouseButton.PRIMARY) {
                ir.run();
            }
        });
        return alerta;
    }

    // ===== Utilidades =====

    private String rol() {
        UsuarioSesionResponse u = sesion.getUsuario();
        return u == null || u.rol() == null ? "" : u.rol();
    }

    private static void mostrar(Node n, boolean visible) {
        n.setVisible(visible);
        n.setManaged(visible);
    }

    /** Rol sin tablero propio: solo los accesos (vacío si no puede abrir nada). */
    private static final class TableroVacio extends TableroRol {
        TableroVacio(Contexto ctx, String rol) {
            super(ctx, rol, null);
        }

        @Override
        protected void leer(boolean primeraVez) {
        }
    }
}
