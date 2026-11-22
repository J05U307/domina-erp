package com.domina.erp.ui.modulos.compras;

import com.domina.erp.compras.controller.CompraController;
import com.domina.erp.compras.dto.CompraResponse;
import com.domina.erp.compras.entity.EstadoCompra;
import com.domina.erp.compras.entity.TipoComprobante;
import com.domina.erp.inventario.controller.InsumoController;
import com.domina.erp.inventario.controller.UnidadMedidaController;
import com.domina.erp.inventario.dto.InsumoFiltro;
import com.domina.erp.inventario.dto.InsumoResponse;
import com.domina.erp.inventario.dto.UnidadMedidaResponse;
import com.domina.erp.seguridad.Roles;
import com.domina.erp.shared.archivos.AlmacenArchivos;
import com.domina.erp.shared.archivos.ArchivoGuardado;
import com.domina.erp.shared.enums.Estado;
import com.domina.erp.shared.exception.NegocioException;
import com.domina.erp.shared.exception.ValidacionException;
import com.domina.erp.terceros.controller.ProveedorController;
import com.domina.erp.terceros.dto.ProveedorResumenResponse;
import com.domina.erp.ui.componentes.basicos.Boton;
import com.domina.erp.ui.componentes.bloques.BarraAcciones;
import com.domina.erp.ui.componentes.bloques.CampoFormulario;
import com.domina.erp.ui.componentes.bloques.Formulario;
import com.domina.erp.ui.componentes.bloques.Tarjeta;
import com.domina.erp.ui.componentes.bloques.Valores;
import com.domina.erp.ui.componentes.complejos.EditorLineas;
import com.domina.erp.ui.componentes.entradas.CampoArchivo;
import com.domina.erp.ui.componentes.entradas.CampoArchivo.Adjunto;
import com.domina.erp.ui.componentes.entradas.ComboBuscable;
import com.domina.erp.ui.componentes.entradas.ComboEnum;
import com.domina.erp.ui.componentes.overlays.Confirmacion;
import com.domina.erp.ui.componentes.overlays.Toasts;
import com.domina.erp.ui.componentes.overlays.VisorDocumento;
import com.domina.erp.ui.componentes.tabla.TipoAccion;
import com.domina.erp.ui.infra.Formato;
import com.domina.erp.ui.infra.Permisos;
import com.domina.erp.ui.infra.Tareas;
import com.domina.erp.ui.modulos.terceros.ComboProveedores;
import com.domina.erp.ui.plantillas.PantallaDocumento;
import com.domina.erp.ui.shell.PaginaMenu;
import com.domina.erp.ui.tema.Iconos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

/**
 * Documento de compra (doc 12 · 09-5 tarea 4.2 punto 3; CU-12). Lo abre
 * {@link PantallaCompras} dentro de la misma página del menú (Compras): la
 * lista cede su lugar al documento y la flecha "volver" la trae de vuelta.
 *
 * <ul>
 *   <li>Cabecera: proveedor (obligatorio), fecha (hoy por defecto, no futura),
 *       tipo y número de comprobante (opcionales; un número exige tipo).</li>
 *   <li>Líneas: insumo (buscador de activos), cantidad, unidad de compra (solo
 *       unidades activas de la misma magnitud que la unidad base del insumo),
 *       costo unitario y subtotal. Subtotal y total son provisionales hasta
 *       guardar; los definitivos los calcula el backend.</li>
 *   <li>Acciones: Guardar borrador ({@code Ctrl+S}), Confirmar compra (guarda
 *       antes los cambios; luego solo lectura) y Eliminar borrador.</li>
 *   <li>Comprobante adjunto bajo los totales: al elegirlo se sube al almacén
 *       ({@code compras/…}) y se asigna a la compra; se puede adjuntar o quitar
 *       también con la compra confirmada. Si falla, la compra queda guardada igual.</li>
 * </ul>
 */
public class DocumentoCompra extends PantallaDocumento<CompraResponse, LineaCompra> {

    private static final Logger log = LoggerFactory.getLogger(DocumentoCompra.class);
    static final String CARPETA = "compras";
    private static final int LIMITE_INSUMOS = 20;

    private final CompraController compras;
    private final InsumoController insumos;
    private final UnidadMedidaController unidadesCtrl;
    private final AlmacenArchivos almacen;
    private final Runnable alVolver;

    private final ComboBuscable<ProveedorResumenResponse> proveedor;
    private final ComboEnum<TipoComprobante> tipo = ComboEnum.de(TipoComprobante.class).opcionTodos("Ninguno");
    private final ComboBuscable<InsumoResponse> buscador;
    private final CampoArchivo comprobante = new CampoArchivo();

    private volatile List<UnidadMedidaResponse> unidades;
    private volatile Long idActual;
    private String refActual;
    private String nombreActual;
    private boolean pintandoAdjunto;
    private boolean abriendo;

    public DocumentoCompra(CompraController compras, InsumoController insumos, UnidadMedidaController unidades,
                           ProveedorController proveedores, AlmacenArchivos almacen, Runnable alVolver) {
        this.compras = compras;
        this.insumos = insumos;
        this.unidadesCtrl = unidades;
        this.almacen = almacen;
        this.alVolver = alVolver == null ? () -> { } : alVolver;
        this.proveedor = ComboProveedores.con(proveedores);
        this.buscador = new ComboBuscable<InsumoResponse>()
                .texto(InsumoResponse::nombre)
                .subtexto(DocumentoCompra::detalleInsumo)
                .placeholder("Agregar insumo… (escribe para buscar)")
                .buscarCon(this::buscarInsumos);
    }

    @Override
    public PaginaMenu pagina() {
        return PaginaMenu.COMPRAS;
    }

    // ================================================================ apertura

    /**
     * Muestra la página y luego abre lo pedido ({@code abrir}) sin recargar
     * antes el documento anterior.
     */
    void entrar(Runnable abrir) {
        abriendo = true;
        try {
            alMostrar();
        } finally {
            abriendo = false;
        }
        abrir.run();
    }

    /** Compra nueva con {@code insumo} ya agregado como primera línea (desde Inicio, bajo stock). */
    void abrirNuevaCon(InsumoResponse insumo) {
        abrirNuevo();
        if (insumo != null) {
            editor().agregarLinea(LineaCompra.nueva(insumo));
        }
    }

    @Override
    public void alMostrar() {
        super.alMostrar();
        if (unidades == null) {
            tarea(Tareas.ejecutar(() -> {
                asegurarUnidades();
                return Boolean.TRUE;
            }, ok -> { }, e -> log.warn("No se pudo cargar el catálogo de unidades: {}", e.getMessage())));
        }
    }

    @Override
    protected void refrescar() {
        if (!abriendo) {
            super.refrescar();
        }
    }

    // ================================================================ datos

    @Override
    protected CompraResponse documentoNuevo() {
        return new CompraResponse(null, LocalDateTime.now(), null, null, null, null, BigDecimal.ZERO,
                EstadoCompra.EN_PROCESO, true, null, null, List.of());
    }

    @Override
    protected CompraResponse cargarDocumento(long id) {
        asegurarUnidades();
        return compras.obtener(id);
    }

    @Override
    protected CompraResponse guardarDocumento(CompraResponse actual, Valores v, List<LineaCompra> lineas) {
        var req = LogicaDocumentoCompra.request(v.objeto(LogicaDocumentoCompra.CAMPO_PROVEEDOR),
                v.fecha(LogicaDocumentoCompra.CAMPO_FECHA), v.enumeracion(LogicaDocumentoCompra.CAMPO_TIPO),
                v.textoONulo(LogicaDocumentoCompra.CAMPO_NUMERO), lineas);
        try {
            return actual.id() == null ? compras.crear(req) : compras.actualizar(actual.id(), req);
        } catch (NegocioException e) {
            throw LogicaDocumentoCompra.mapearError(e, lineas, this::compatibles);
        }
    }

    @Override
    protected Long id(CompraResponse c) {
        return c.id();
    }

    @Override
    protected String tituloDocumento(CompraResponse c) {
        return LogicaDocumentoCompra.titulo(c);
    }

    @Override
    protected Enum<?> estado(CompraResponse c) {
        return c.estado();
    }

    @Override
    protected String subtituloDocumento(CompraResponse c) {
        if (c.id() == null) {
            return "Se guarda como borrador; el stock sube al confirmarla.";
        }
        String quien = c.usuario() == null ? "" : "Registrada por " + c.usuario() + " · ";
        return quien + Formato.fecha(c.fecha());
    }

    @Override
    protected boolean esEditable(CompraResponse c) {
        return c.editable();
    }

    @Override
    protected String validarDocumento(Valores cabecera, List<LineaCompra> lineas) {
        return null;   // un borrador puede guardarse sin líneas (confirmar sí las exige)
    }

    @Override
    protected String validarLinea(LineaCompra l) {
        return LogicaDocumentoCompra.validarLinea(l);
    }

    @Override
    protected boolean mismasLineas(List<LineaCompra> guardadas, List<LineaCompra> actuales) {
        return LogicaDocumentoCompra.sinSubtotales(guardadas).equals(LogicaDocumentoCompra.sinSubtotales(actuales));
    }

    @Override
    protected String mensajeGuardado(CompraResponse c) {
        return "Borrador guardado";
    }

    @Override
    protected String textoGuardar() {
        return "Guardar borrador";
    }

    @Override
    protected String tituloLineas() {
        return "Insumos";
    }

    @Override
    protected int columnasCabecera() {
        return 2;
    }

    @Override
    protected boolean conVolver() {
        return true;
    }

    @Override
    protected void volver() {
        alVolver.run();
    }

    // ================================================================ cabecera y líneas

    @Override
    protected void camposCabecera(Formulario f) {
        f.agregar(
                CampoFormulario.combo(LogicaDocumentoCompra.CAMPO_PROVEEDOR, "Proveedor", proveedor).obligatorio(),
                CampoFormulario.fecha(LogicaDocumentoCompra.CAMPO_FECHA, "Fecha").obligatorio()
                        .validar(d -> LogicaDocumentoCompra.validarFecha(d, LocalDate.now())),
                CampoFormulario.de(LogicaDocumentoCompra.CAMPO_TIPO, "Tipo de comprobante", tipo),
                CampoFormulario.texto(LogicaDocumentoCompra.CAMPO_NUMERO, "N.º de comprobante")
                        .placeholder("F001-000123").max(50)
                        .validar(n -> LogicaDocumentoCompra.validarNumero(n, tipo.getValor())));
        f.alias("idProveedor", LogicaDocumentoCompra.CAMPO_PROVEEDOR);
    }

    @Override
    protected void mostrarCabecera(Formulario f, CompraResponse c) {
        f.<ProveedorResumenResponse>campo(LogicaDocumentoCompra.CAMPO_PROVEEDOR).setValor(c.proveedor());
        f.<LocalDate>campo(LogicaDocumentoCompra.CAMPO_FECHA)
                .setValor(c.fecha() == null ? LocalDate.now() : c.fecha().toLocalDate());
        f.<TipoComprobante>campo(LogicaDocumentoCompra.CAMPO_TIPO).setValor(c.tipoDocumento());
        f.<String>campo(LogicaDocumentoCompra.CAMPO_NUMERO).setValor(c.numeroDocumento());
    }

    @Override
    protected void configurarLineas(EditorLineas<LineaCompra> e) {
        e.texto("Insumo", LineaCompra::insumo)
         .cantidadEditable("Cantidad", LineaCompra::cantidad, LineaCompra::conCantidad, LineaCompra::simboloUnidad)
         .comboEditablePorLinea("Unidad", LineaCompra::unidad, LineaCompra::conUnidad,
                 l -> LogicaDocumentoCompra.unidadesCompatibles(unidades, l.unidadBase()),
                 u -> u.nombre() + " (" + u.simbolo() + ")")
         .monedaEditable("Costo unit.", LineaCompra::costo, LineaCompra::conCosto)
         .moneda("Subtotal", LineaCompra::subtotal)
         .agregarCon(buscador, LineaCompra::nueva)
         .unico(LineaCompra::idInsumo)
         .vacio("La compra no tiene insumos", "Agrega el primero con el buscador de arriba.");
    }

    @Override
    protected List<LineaCompra> lineasDe(CompraResponse c) {
        return c.lineas() == null ? List.of() : c.lineas().stream().map(LineaCompra::de).toList();
    }

    @Override
    protected List<Total> totales(Valores cabecera, List<LineaCompra> lineas) {
        CompraResponse c = documento();
        boolean cambios = hayCambios();
        boolean provisional = c == null || c.id() == null || (editable() && cambios);
        BigDecimal total = LogicaDocumentoCompra.totalAMostrar(c, editable(), cambios, lineas);
        return List.of(Total.de("Líneas", String.valueOf(lineas.size())),
                Total.destacado(provisional ? "Total estimado" : "Total", Formato.moneda(total)));
    }

    // ================================================================ acciones

    @Override
    protected void acciones(CompraResponse c, BarraAcciones barra) {
        if (!c.editable() || !Permisos.permite(Roles.ADMINISTRADOR, Roles.COMPRAS)) {
            return;
        }
        if (c.id() != null) {
            Boton eliminar = Boton.fantasma("Eliminar borrador", Iconos.ELIMINAR);
            eliminar.getStyleClass().add("dm-documento-compra__eliminar");
            eliminar.alPulsar(() -> eliminarBorrador(eliminar));
            barra.agregarNodo(eliminar);
        }
        Boton confirmar = Boton.primario("Confirmar compra", Iconos.CHECK);
        confirmar.alPulsar(() -> confirmar(confirmar));
        barra.agregarNodo(confirmar);
    }

    private void confirmar(Boton boton) {
        List<LineaCompra> lineas = editor().lineas();
        if (lineas.isEmpty()) {
            editor().mostrarErrores(new ValidacionException("Agrega al menos un insumo para confirmar la compra."));
            return;
        }
        long n = LogicaDocumentoCompra.insumosDistintos(lineas);
        confirmarYEjecutar(new Confirmacion.Pregunta("¿Confirmar la compra?",
                        LogicaDocumentoCompra.mensajeConfirmacion(n), "Confirmar compra"),
                TipoAccion.NORMAL, boton,
                () -> {
                    try {
                        return compras.confirmar(idActual);
                    } catch (NegocioException e) {
                        throw LogicaDocumentoCompra.mapearError(e, lineas, this::compatibles);
                    }
                },
                d -> Toasts.exito(LogicaDocumentoCompra.mensajeConfirmada(
                        LogicaDocumentoCompra.insumosDistintos(lineasDe(d)))));
    }

    private void eliminarBorrador(Boton boton) {
        CompraResponse c = documento();
        if (c == null || c.id() == null) {
            return;
        }
        Long id = c.id();
        String proveedorTxt = c.proveedor() == null ? "" : " a " + c.proveedor().nombreRazonSocial();
        Confirmacion.preguntar("¿Eliminar el borrador?",
                "Se eliminará la " + LogicaDocumentoCompra.titulo(c).toLowerCase() + proveedorTxt
                        + " y su comprobante adjunto. Esta acción no se puede deshacer.",
                "Eliminar borrador", TipoAccion.PELIGRO, () -> {
                    String ref = refActual;
                    ejecutarAccion(boton, () -> {
                        compras.eliminar(id);
                        borrarArchivo(ref);
                        return null;
                    }, d -> {
                        Toasts.exito("Borrador eliminado");
                        alVolver.run();
                    });
                });
    }

    // ================================================================ comprobante adjunto

    @Override
    protected Node bajoTotales() {
        Label titulo = new Label("Comprobante");
        titulo.getStyleClass().addAll("texto-subtitulo", "dm-documento__titulo-tarjeta");
        comprobante.reglas(almacen.reglas()).resolverCon(almacen::obtener).alVer(this::configurarVisor);
        comprobante.valorProperty().addListener((o, anterior, nuevo) -> {
            if (pintandoAdjunto) {
                return;
            }
            if (nuevo != null && nuevo.esNuevo()) {
                adjuntar(anterior, nuevo);
            } else if (nuevo == null && anterior != null) {
                quitar(anterior);
            }
        });
        Tarjeta t = new Tarjeta(titulo, comprobante.nodo());
        t.getStyleClass().add("dm-documento-compra__comprobante");
        return t;
    }

    @Override
    protected void alMostrarDocumento(CompraResponse c) {
        idActual = c.id();
        refActual = c.comprobanteRef();
        nombreActual = c.comprobanteNombre();
        pintarAdjunto(refActual, nombreActual);
    }

    private void adjuntar(Adjunto anterior, Adjunto nuevo) {
        CompraResponse c = documento();
        if (c == null) {
            pintarAdjunto(anterior);
            return;
        }
        if (c.id() == null && !hayCambios()) {
            pintarAdjunto(anterior);
            formulario().validar();
            Toasts.advertencia("Elige el proveedor para guardar el borrador y adjuntar el comprobante.");
            return;
        }
        if (c.id() == null || hayCambios()) {
            guardar(() -> subir(nuevo), () -> {
                pintarAdjunto(refActual, nombreActual);
                Toasts.advertencia("El comprobante no se adjuntó: primero hay que guardar el borrador.");
            });
            return;
        }
        subir(nuevo);
    }

    private void subir(Adjunto nuevo) {
        Long id = idActual;
        if (id == null) {
            pintarAdjunto(refActual, nombreActual);
            return;
        }
        String refAnterior = refActual;
        pintarAdjunto(nuevo);
        comprobante.setDeshabilitada(true);
        tarea(Tareas.ejecutar(() -> {
            ArchivoGuardado g = almacen.guardar(nuevo.ruta(), CARPETA);
            CompraResponse r;
            try {
                r = compras.asignarComprobante(id, g.clave(), g.nombreOriginal());
            } catch (RuntimeException e) {
                borrarArchivo(g.clave());
                throw e;
            }
            if (refAnterior != null && !refAnterior.equals(g.clave())) {
                borrarArchivo(refAnterior);
            }
            return r;
        }, r -> {
            comprobante.setDeshabilitada(false);
            aplicarComprobante(r);
            Toasts.exito("Comprobante adjuntado");
        }, e -> {
            comprobante.setDeshabilitada(false);
            pintarAdjunto(refActual, nombreActual);
            log.warn("No se pudo adjuntar el comprobante de la compra {}", id, e);
            Toasts.error("No se pudo adjuntar el comprobante: " + mensaje(e) + ". La compra quedó guardada.");
        }));
    }

    private void quitar(Adjunto anterior) {
        Long id = idActual;
        if (id == null || anterior.clave() == null) {
            return;
        }
        Confirmacion.preguntar("¿Quitar el comprobante?",
                "Se quitará «" + anterior.nombre() + "» de la compra y se borrará el archivo.",
                "Quitar", TipoAccion.PELIGRO, () -> {
                    comprobante.setDeshabilitada(true);
                    tarea(Tareas.ejecutar(() -> {
                        CompraResponse r = compras.quitarComprobante(id);
                        borrarArchivo(anterior.clave());
                        return r;
                    }, r -> {
                        comprobante.setDeshabilitada(false);
                        aplicarComprobante(r);
                        Toasts.exito("Comprobante quitado");
                    }, e -> {
                        comprobante.setDeshabilitada(false);
                        pintarAdjunto(refActual, nombreActual);
                        Toasts.error("No se pudo quitar el comprobante: " + mensaje(e));
                    }));
                }, () -> pintarAdjunto(anterior));
    }

    private void aplicarComprobante(CompraResponse r) {
        refActual = r.comprobanteRef();
        nombreActual = r.comprobanteNombre();
        pintarAdjunto(refActual, nombreActual);
    }

    private void pintarAdjunto(String ref, String nombre) {
        pintarAdjunto(ref == null ? null : Adjunto.existente(ref, nombre == null ? ref : nombre, -1));
    }

    private void pintarAdjunto(Adjunto a) {
        pintandoAdjunto = true;
        try {
            comprobante.setValor(a);
        } finally {
            pintandoAdjunto = false;
        }
    }

    private void configurarVisor(VisorDocumento v) {
        CompraResponse c = documento();
        if (c == null) {
            return;
        }
        v.subtitulo(LogicaDocumentoCompra.titulo(c))
         .estado(c.estado())
         .dato(Iconos.PROVEEDOR, "Proveedor", c.proveedor() == null ? null : c.proveedor().nombreRazonSocial())
         .dato(Iconos.CALENDARIO, "Fecha", c.fecha() == null ? null : Formato.fecha(c.fecha()))
         .dato(Iconos.PDF, "Comprobante", LogicaCompras.textoComprobante(c.tipoDocumento(), c.numeroDocumento()))
         .dato(Iconos.EFECTIVO, "Total", Formato.moneda(c.total()));
    }

    /** Borra un archivo del almacén sin hacer fallar la operación (solo deja aviso en el log). */
    private void borrarArchivo(String clave) {
        if (clave == null) {
            return;
        }
        try {
            almacen.eliminar(clave);
        } catch (RuntimeException e) {
            log.warn("No se pudo borrar el archivo {} del almacén: {}", clave, e.getMessage());
        }
    }

    // ================================================================ apoyo

    private List<InsumoResponse> buscarInsumos(String texto) {
        return insumos.listar(new InsumoFiltro(texto == null || texto.isBlank() ? null : texto.trim(), Estado.ACTIVO, null),
                PageRequest.of(0, LIMITE_INSUMOS, Sort.by("nombre"))).getContent();
    }

    private List<com.domina.erp.inventario.dto.UnidadMedidaResumenResponse> compatibles(
            com.domina.erp.inventario.dto.UnidadMedidaResumenResponse base) {
        return LogicaDocumentoCompra.unidadesCompatibles(unidades, base);
    }

    private void asegurarUnidades() {
        if (unidades == null) {
            try {
                unidades = List.copyOf(unidadesCtrl.listar());
            } catch (RuntimeException e) {
                log.warn("No se pudo cargar el catálogo de unidades: {}", e.getMessage());
            }
        }
    }

    private static String detalleInsumo(InsumoResponse i) {
        String unidad = i.unidadBase() == null ? null : i.unidadBase().simbolo();
        String stock = "Stock " + Formato.cantidad(i.stockActual(), unidad);
        BigDecimal costo = LogicaDocumentoCompra.costoInicial(i);
        return costo == null ? stock : stock + " · último costo " + Formato.moneda(costo)
                + (unidad == null ? "" : " / " + unidad);
    }

    private static String mensaje(Throwable e) {
        Throwable real = Tareas.desenvolver(e);
        String m = real.getMessage();
        return m == null || m.isBlank() ? "error inesperado" : Objects.requireNonNullElse(m, "");
    }
}
