package com.domina.erp.ui.modulos.inventario;

import com.domina.erp.inventario.controller.InsumoController;
import com.domina.erp.inventario.dto.AjusteInventarioRequest;
import com.domina.erp.inventario.dto.InsumoFiltro;
import com.domina.erp.inventario.dto.InsumoResponse;
import com.domina.erp.inventario.dto.MermaRequest;
import com.domina.erp.inventario.dto.MovimientoFiltro;
import com.domina.erp.inventario.dto.MovimientoInventarioResponse;
import com.domina.erp.seguridad.Roles;
import com.domina.erp.shared.enums.Estado;
import com.domina.erp.shared.exception.DetalleError;
import com.domina.erp.shared.exception.NegocioException;
import com.domina.erp.ui.componentes.bloques.CampoFormulario;
import com.domina.erp.ui.componentes.bloques.Formulario;
import com.domina.erp.ui.componentes.bloques.Valores;
import com.domina.erp.ui.componentes.entradas.ComboBuscable;
import com.domina.erp.ui.componentes.entradas.CampoCantidad;
import com.domina.erp.ui.componentes.entradas.SegmentedControl;
import com.domina.erp.ui.componentes.overlays.Toasts;
import com.domina.erp.ui.componentes.tabla.TablaDatos;
import com.domina.erp.ui.infra.Formato;
import com.domina.erp.ui.infra.Permisos;
import com.domina.erp.ui.infra.Tarea;
import com.domina.erp.ui.infra.Tareas;
import com.domina.erp.ui.modulos.inventario.LogicaMermas.Nivel;
import com.domina.erp.ui.modulos.inventario.LogicaMermas.Operacion;
import com.domina.erp.ui.modulos.inventario.LogicaMermas.Vista;
import com.domina.erp.ui.plantillas.PantallaOperacion;
import com.domina.erp.ui.shell.ConParametro;
import com.domina.erp.ui.shell.PaginaMenu;
import com.domina.erp.ui.shell.Pantalla;
import com.domina.erp.ui.tema.Iconos;
import com.domina.erp.ui.tema.Tokens;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import org.kordamp.ikonli.Ikon;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Lazy;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

/**
 * Mermas y ajustes de inventario (doc 12 · 09-4 tarea 3.10; HU INV-08, INV-09).
 * Formulario guiado con vista previa del stock resultante y los últimos
 * movimientos del insumo. Se puede abrir con el insumo ya elegido
 * ({@code Navegador.ir(MERMAS_AJUSTES, idInsumo)}). Ven la pantalla ADMINISTRADOR
 * y ALMACEN; ambos pueden registrar.
 */
@Component
@Lazy
@Pantalla(PaginaMenu.MERMAS_AJUSTES)
public class PantallaMermasAjustes extends PantallaOperacion<MovimientoInventarioResponse>
        implements ConParametro<Long> {

    private static final Logger log = LoggerFactory.getLogger(PantallaMermasAjustes.class);
    private static final int MAX_INSUMOS = 500;
    private static final int MAX_MOVIMIENTOS = 5;

    private final InsumoController insumos;

    private final ComboBuscable<InsumoResponse> comboInsumo = new ComboBuscable<InsumoResponse>()
            .texto(InsumoResponse::nombre)
            .subtexto(i -> "Stock " + Formato.cantidad(i.stockActual(), simbolo(i)))
            .placeholder("Buscar insumo…");
    private final CampoCantidad entradaCantidad = new CampoCantidad();
    private final Label tituloMovimientos = new Label();
    private TablaDatos<MovimientoInventarioResponse> tabla;
    private VBox zonaMovimientos;

    /** Detalle fresco del insumo elegido (el del combo puede estar desactualizado). */
    private InsumoResponse detalle;
    private Tarea<?> cargaDetalle;
    private volatile Long idMovimientos;
    private Long pendiente;
    private boolean primeraVez = true;

    public PantallaMermasAjustes(InsumoController insumos) {
        this.insumos = insumos;
    }

    // ===== Plantilla =====

    @Override
    public PaginaMenu pagina() {
        return PaginaMenu.MERMAS_AJUSTES;
    }

    @Override
    protected void campos(Formulario f) {
        SegmentedControl<Operacion> tipo = SegmentedControl.de(List.of(Operacion.values()), Operacion::texto);
        f.agregar(
            CampoFormulario.combo("insumo", "Insumo", comboInsumo).obligatorio(),
            CampoFormulario.de("tipo", "Tipo de operación", tipo),
            CampoFormulario.de("cantidad", "Cantidad", entradaCantidad).obligatorio()
                .validar(c -> c != null && c.signum() <= 0 ? "La cantidad debe ser mayor que cero" : null),
            CampoFormulario.area("motivo", "Motivo").obligatorio().max(250)
                .placeholder("Ej.: Se cortó la leche, conteo físico…"));
        comboInsumo.valorProperty().addListener((o, a, b) -> alElegirInsumo(b));
        tipo.valorProperty().addListener((o, a, b) -> estiloBoton(b));
    }

    @Override
    protected String textoAccion() {
        return "Registrar";
    }

    @Override
    protected String subtitulo() {
        return "Descuenta pérdidas o corrige el stock de un insumo";
    }

    @Override
    protected Ikon icono() {
        return Iconos.MERMA;
    }

    @Override
    protected String tituloVistaPrevia() {
        return "Stock resultante";
    }

    @Override
    protected Node vistaPrevia(Valores v) {
        InsumoResponse elegido = v.objeto("insumo");
        if (elegido == null) {
            return textoAyuda("Elige un insumo para ver su stock.");
        }
        InsumoResponse base = detalle != null && detalle.id().equals(elegido.id()) ? detalle : elegido;
        String unidad = simbolo(base);
        Vista vista = LogicaMermas.calcular(base.stockActual(), base.stockMinimo(), v.enumeracion("tipo"),
                v.decimal("cantidad"));

        VBox caja = new VBox(Tokens.ESPACIO_SM);
        caja.getChildren().add(fila("Stock actual", Formato.cantidad(vista.actual(), unidad), null, false));
        caja.getChildren().add(fila("Cambio",
                vista.cambio() == null ? "—" : LogicaMermas.conSigno(vista.cambio(), unidad),
                vista.cambio() == null ? "texto-muted" : vista.cambio().signum() < 0 ? "texto-peligro" : "texto-exito",
                false));
        if (vista.resultante() == null) {
            caja.getChildren().add(fila("Stock final", "—", "texto-muted", true));
        } else {
            boolean alerta = vista.nivel() != Nivel.OK;
            caja.getChildren().add(fila("Stock final", Formato.cantidad(vista.resultante(), unidad),
                    alerta ? "texto-peligro" : null, true));
            if (vista.nivel() == Nivel.NEGATIVO) {
                caja.getChildren().add(aviso("No hay stock suficiente: quedaría en negativo"));
            } else if (vista.nivel() == Nivel.BAJO_MINIMO) {
                caja.getChildren().add(aviso("Quedará bajo el mínimo (" + Formato.cantidad(base.stockMinimo(), unidad) + ")"));
            }
        }
        return caja;
    }

    @Override
    protected MovimientoInventarioResponse ejecutar(Valores v) {
        if (!Permisos.permite(Roles.ALMACEN)) {
            throw new NegocioException("SIN_PERMISO", "Tu rol no puede registrar mermas ni ajustes");
        }
        InsumoResponse insumo = v.objeto("insumo");
        Operacion op = v.enumeracion("tipo");
        BigDecimal cantidad = v.decimal("cantidad");
        String motivo = v.texto("motivo");
        try {
            return op.esMerma()
                    ? insumos.registrarMerma(insumo.id(), new MermaRequest(cantidad, motivo))
                    : insumos.registrarAjuste(insumo.id(),
                            new AjusteInventarioRequest(op.movimiento(), cantidad, motivo));
        } catch (NegocioException e) {
            if ("STOCK_INSUFICIENTE".equals(e.getCodigo()) && e.getDetalles().isEmpty()) {
                // El backend no indica campo: se pinta en Cantidad, como pide el diseño.
                throw new NegocioException(e.getCodigo(), e.getMessage(),
                        List.of(new DetalleError("cantidad", e.getMessage())));
            }
            throw e;
        }
    }

    @Override
    protected void alTerminar(MovimientoInventarioResponse r) {
        Operacion op = r.tipo() == com.domina.erp.inventario.entity.TipoMovimiento.MERMA ? Operacion.MERMA
                : r.tipo().esEntrada() ? Operacion.AJUSTE_ENTRADA : Operacion.AJUSTE_SALIDA;
        Toasts.exito(LogicaMermas.mensajeExito(op, r.cantidad(), r.unidad(), r.insumo()));
        // Se mantienen insumo y tipo; solo se limpian cantidad y motivo.
        for (String clave : List.of("cantidad", "motivo")) {
            CampoFormulario<Object> c = formulario().campo(clave);
            c.setValor(clave.equals("motivo") ? "" : null);
            c.reiniciarToque();
        }
        formulario().limpiarErrores();
        formulario().tomarInstantanea();
        formulario().campo("cantidad").entrada().enfocar();
        actualizarVistaPrevia();
        cargarInsumos();            // stock nuevo en el combo, la vista previa y la tabla
    }

    @Override
    protected Node zonaInferior() {
        tabla = TablaDatos.<MovimientoInventarioResponse>nueva()
            .columnas(c -> c
                .fechaHora("Fecha", MovimientoInventarioResponse::fecha)
                .estado("Tipo", MovimientoInventarioResponse::tipo)
                .cantidadConSigno("Cantidad", MovimientoInventarioResponse::cantidad,
                        MovimientoInventarioResponse::unidad, m -> m.tipo().esEntrada())
                .texto("Motivo", MovimientoInventarioResponse::motivo).principal().prioridad(2)
                .texto("Usuario", MovimientoInventarioResponse::usuario).secundaria().prioridad(3))
            .origen(com.domina.erp.ui.componentes.tabla.OrigenLocal.de(this::cargarMovimientos))
            .vacio("Sin movimientos", "Este insumo aún no registra movimientos.", null)
            .sustantivo("movimiento", "movimientos")
            .id(MovimientoInventarioResponse::id)
            .conectar();
        cancelarAlOcultar(tabla::cancelar);
        tituloMovimientos.getStyleClass().addAll("texto-subtitulo");
        zonaMovimientos = new VBox(Tokens.ESPACIO_SM, tituloMovimientos, tabla.nodo());
        zonaMovimientos.setMaxWidth(1120);   // mismo ancho que las columnas de la plantilla
        zonaMovimientos.setVisible(false);
        zonaMovimientos.setManaged(false);
        return zonaMovimientos;
    }

    // ===== Ciclo de vida =====

    @Override
    public void alMostrar() {
        boolean primera = primeraVez;
        primeraVez = false;
        super.alMostrar();
        estiloBoton(formulario().<Operacion>campo("tipo").getValor());
        if (primera) {
            cargarInsumos();
        }
    }

    @Override
    protected void refrescar() {
        cargarInsumos();
    }

    @Override
    protected void refrescarPermisos() {
        super.refrescarPermisos();
        if (botonAccion() != null) {
            botonAccion().setDisable(!Permisos.permite(Roles.ALMACEN));
        }
    }

    @Override
    public boolean tieneCambiosSinGuardar() {
        Valores v = formulario() == null ? null : formulario().valores();
        return v != null && (v.decimal("cantidad") != null || v.textoONulo("motivo") != null);
    }

    @Override
    public void aplicarParametro(Long idInsumo) {
        pendiente = idInsumo;
        seleccionarPendiente();
    }

    // ===== Datos =====

    private void cargarInsumos() {
        tarea(Tareas.ejecutar(
            () -> insumos.listar(new InsumoFiltro(null, Estado.ACTIVO, null),
                    PageRequest.of(0, MAX_INSUMOS, Sort.by("nombre").ascending())).getContent(),
            lista -> {
                InsumoResponse actual = comboInsumo.getValor();
                comboInsumo.setItems(lista);
                if (pendiente == null && actual != null) {
                    pendiente = actual.id();      // conservar lo elegido, ya con el stock nuevo
                }
                seleccionarPendiente();
            },
            e -> {
                log.warn("No se pudo cargar la lista de insumos", e);
                com.domina.erp.ui.infra.Errores.mostrar(Tareas.desenvolver(e));
            }));
    }

    private void seleccionarPendiente() {
        if (pendiente == null) {
            return;
        }
        Long id = pendiente;
        comboInsumo.items().stream().filter(i -> i != null && id.equals(i.id())).findFirst().ifPresent(i -> {
            pendiente = null;
            comboInsumo.valorProperty().set(i);
            alElegirInsumo(i);
        });
    }

    private void alElegirInsumo(InsumoResponse elegido) {
        if (cargaDetalle != null) {
            cargaDetalle.cancelar();
        }
        detalle = elegido;
        entradaCantidad.setUnidad(elegido == null ? null : simbolo(elegido));
        idMovimientos = elegido == null ? null : elegido.id();
        if (zonaMovimientos != null) {
            zonaMovimientos.setVisible(elegido != null);
            zonaMovimientos.setManaged(elegido != null);
        }
        actualizarVistaPrevia();
        if (elegido == null) {
            return;
        }
        tituloMovimientos.setText("Últimos movimientos de " + elegido.nombre());
        tabla.recargar();
        Long id = elegido.id();
        cargaDetalle = tarea(Tareas.ejecutar(() -> insumos.obtener(id), fresco -> {
            InsumoResponse seleccionado = comboInsumo.getValor();
            if (seleccionado != null && seleccionado.id().equals(fresco.id())) {
                detalle = fresco;
                actualizarVistaPrevia();
            }
        }, e -> log.warn("No se pudo cargar el insumo {}", id, e)));
    }

    private List<MovimientoInventarioResponse> cargarMovimientos() {
        Long id = idMovimientos;
        if (id == null) {
            return List.of();
        }
        return insumos.listarMovimientos(id, new MovimientoFiltro(null, null, null),
                PageRequest.of(0, MAX_MOVIMIENTOS, Sort.by("fecha").descending())).getContent();
    }

    // ===== Piezas visuales =====

    private void estiloBoton(Operacion op) {
        if (botonAccion() == null || op == null) {
            return;
        }
        var estilos = botonAccion().getStyleClass();
        estilos.removeAll("dm-boton--primario", "dm-boton--peligro");
        estilos.add(op.suma() ? "dm-boton--primario" : "dm-boton--peligro");
    }

    private static Node fila(String etiqueta, String valor, String estilo, boolean grande) {
        Label e = new Label(etiqueta);
        e.getStyleClass().add("texto-secundario");
        Label v = new Label(valor);
        v.getStyleClass().add(grande ? "texto-titulo" : "texto-subtitulo");
        if (estilo != null) {
            v.getStyleClass().add(estilo);
        }
        Region resorte = new Region();
        HBox.setHgrow(resorte, Priority.ALWAYS);
        HBox h = new HBox(Tokens.ESPACIO_MD, e, resorte, v);
        h.setAlignment(Pos.BASELINE_LEFT);
        return h;
    }

    private static Label aviso(String texto) {
        Label l = new Label(texto);
        l.setWrapText(true);
        l.getStyleClass().addAll("texto-peligro", "texto-pequeno");
        return l;
    }

    private static Label textoAyuda(String texto) {
        Label l = new Label(texto);
        l.setWrapText(true);
        l.getStyleClass().add("texto-muted");
        return l;
    }

    private static String simbolo(InsumoResponse i) {
        return i.unidadBase() == null ? null : i.unidadBase().simbolo();
    }
}
