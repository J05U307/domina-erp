package com.domina.erp.ui.plantillas;

import com.domina.erp.shared.exception.DetalleError;
import com.domina.erp.shared.exception.NegocioException;
import com.domina.erp.shared.exception.ValidacionException;
import com.domina.erp.ui.componentes.basicos.Boton;
import com.domina.erp.ui.componentes.basicos.EstadoBadge;
import com.domina.erp.ui.componentes.bloques.BarraAcciones;
import com.domina.erp.ui.componentes.bloques.CampoFormulario;
import com.domina.erp.ui.componentes.bloques.EncabezadoPagina;
import com.domina.erp.ui.componentes.bloques.Formulario;
import com.domina.erp.ui.componentes.bloques.Tarjeta;
import com.domina.erp.ui.componentes.bloques.Valores;
import com.domina.erp.ui.componentes.complejos.EditorLineas;
import com.domina.erp.ui.componentes.estados.EstadoError;
import com.domina.erp.ui.componentes.estados.Esqueleto;
import com.domina.erp.ui.componentes.overlays.Confirmacion;
import com.domina.erp.ui.componentes.overlays.Toasts;
import com.domina.erp.ui.componentes.tabla.TipoAccion;
import com.domina.erp.ui.infra.Atajos;
import com.domina.erp.ui.infra.Errores;
import com.domina.erp.ui.infra.Tarea;
import com.domina.erp.ui.infra.Tareas;
import com.domina.erp.ui.tema.Iconos;
import com.domina.erp.ui.tema.Movimiento;
import com.domina.erp.ui.tema.Tokens;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCodeCombination;
import javafx.scene.input.KeyCombination;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.Callable;
import java.util.function.Consumer;

/**
 * Documento con líneas (compra; después venta y ticket): cabecera del
 * documento, campos de cabecera, {@link EditorLineas} al centro y panel de
 * totales fijo a la derecha.
 *
 * <pre>{@code
 *  ← Compra N.º 12  [Borrador]                  [Eliminar] [Confirmar compra]
 *    Registrada por ana · 17/11/2026
 *  ┌ Proveedor ─────┬ Fecha ─────┬ Comprobante ┐  ┌ Resumen ───────┐
 *  └────────────────┴────────────┴─────────────┘  │ Líneas       3 │
 *  ┌ Detalle ─────────────────────────────────┐  │ Subtotal  S/ … │
 *  │ [🔍 Agregar insumo…]                      │  │ TOTAL   S/ 320 │
 *  │ Insumo  Cantidad  Costo unit.  Subtotal 🗑 │  └────────────────┘
 *  └──────────────────────────────────────────┘  [ hueco bajoTotales ]
 *  ⚠ Cambios sin guardar · Ctrl+S              [Descartar] [Guardar]
 * }</pre>
 *
 * <p><b>Ciclo.</b> {@link #abrir(long)} carga en segundo plano (esqueleto →
 * documento o {@link EstadoError} con Reintentar); {@link #abrirNuevo()} pinta
 * {@link #documentoNuevo()} al instante. Si la página se muestra sin haber
 * abierto nada, abre uno nuevo. {@code F5} recarga (si no hay cambios).</p>
 *
 * <p><b>Edición.</b> Los totales ({@link #totales}) se recalculan en vivo con
 * cada cambio de un campo o de una línea. Con cambios aparece abajo la barra
 * "Cambios sin guardar" (Descartar / Guardar, {@code Ctrl+S} desde cualquier
 * parte de la página) y el {@code Navegador} pregunta al salir
 * ({@link #tieneCambiosSinGuardar()}, {@link #guardarCambios}).
 * Guardar valida (campos, {@link #validarDocumento}, {@link #validarLinea}),
 * llama a {@link #guardarDocumento} en segundo plano y reparte
 * los errores del backend: los {@code detalles[i].x} van a su línea y el
 * resto al formulario.</p>
 *
 * <p><b>Solo lectura.</b> Si {@link #esEditable} es {@code false}, los campos
 * y las líneas quedan deshabilitados, no hay barra de cambios y las acciones
 * son las que la subclase ponga en {@link #acciones}. Las acciones de estado
 * (confirmar, anular) usan {@link #ejecutarAccion}: al volver el documento
 * con otro estado, el badge late y se resalta.</p>
 *
 * <pre>{@code
 * public class DocumentoCompra extends PantallaDocumento<CompraResponse, LineaCompra> {
 *     protected CompraResponse documentoNuevo() { return CompraResponse.vacia(); }
 *     protected CompraResponse cargarDocumento(long id) { return ctrl.obtener(id); }
 *     protected CompraResponse guardarDocumento(CompraResponse c, Valores v, List<LineaCompra> ls) {
 *         return c.id() == null ? ctrl.crear(req(v, ls)) : ctrl.actualizar(c.id(), req(v, ls));
 *     }
 *     protected Long id(CompraResponse c) { return c.id(); }
 *     protected String tituloDocumento(CompraResponse c) {
 *         return c.id() == null ? "Nueva compra" : "Compra N.º " + c.numero();
 *     }
 *     protected Enum<?> estado(CompraResponse c) { return c.estado(); }
 *     protected boolean esEditable(CompraResponse c) { return c.estado() == EstadoCompra.BORRADOR; }
 *     protected void camposCabecera(Formulario f) { f.agregar(proveedor, fecha); }
 *     protected void mostrarCabecera(Formulario f, CompraResponse c) { proveedor.setValor(...); }
 *     protected void configurarLineas(EditorLineas<LineaCompra> e) { e.texto(...).agregarCon(buscador, ...); }
 *     protected List<LineaCompra> lineasDe(CompraResponse c) { return ...; }
 *     protected List<Total> totales(Valores v, List<LineaCompra> ls) {
 *         return List.of(Total.de("Líneas", "" + ls.size()), Total.destacado("Total", Formato.moneda(suma(ls))));
 *     }
 *     protected void acciones(CompraResponse c, BarraAcciones barra) {
 *         if (esEditable(c)) barra.agregar(Boton.primario("Confirmar compra").alPulsar(this::confirmar));
 *     }
 * }
 * }</pre>
 *
 * @param <D> documento (normalmente el {@code Response} del Controller)
 * @param <L> línea del editor (normalmente un {@code record} inmutable)
 */
public abstract class PantallaDocumento<D, L> extends PantallaBase {

    private static final Logger log = LoggerFactory.getLogger(PantallaDocumento.class);

    /** Ancho fijo del panel de totales. */
    public static final double ANCHO_TOTALES = 300;
    /** Por debajo de este ancho de contenido, los totales pasan debajo de las líneas. */
    static final double ANCHO_PARA_APILAR = 820;
    private static final int FILAS_MAXIMAS = 8;
    private static final KeyCombination GUARDAR = new KeyCodeCombination(KeyCode.S, KeyCombination.SHORTCUT_DOWN);

    /**
     * Una fila del panel de totales. La {@code destacado} (normalmente la
     * última, el total) va separada y en grande.
     */
    public record Total(String etiqueta, String valor, boolean destacado) {
        public static Total de(String etiqueta, String valor) {
            return new Total(etiqueta, valor, false);
        }

        public static Total destacado(String etiqueta, String valor) {
            return new Total(etiqueta, valor, true);
        }
    }

    // ---- nodos
    private EncabezadoPagina encabezado;
    private EstadoBadge badge;
    private Formulario formulario;
    private EditorLineas<L> editor;
    private final VBox filasTotales = new VBox(Tokens.ESPACIO_SM);
    private VBox panelDerecho;
    private Node nodoTotales;
    private Node nodoExtra;
    private final HBox filaTotales = new HBox(Tokens.ESPACIO_LG);
    private final HBox filaAcciones = new HBox();
    private VBox cuerpo;
    private HBox columnas;
    private VBox izquierda;
    private boolean apilado;
    private final StackPane zona = new StackPane();
    private Node contenido;
    private HBox barraCambios;
    private Boton botonGuardar;
    private Boton botonDescartar;

    // ---- estado
    private D documento;
    private List<L> originales = List.of();
    private boolean editable = true;
    private boolean pintando;
    private boolean abierto;
    private Long idCargado;
    private Tarea<?> carga;
    private Tarea<?> guardado;

    // ================================================================ hooks obligatorios

    /** Documento en blanco para "Nueva …" (hilo de UI; sin llamadas al backend). */
    protected abstract D documentoNuevo();

    /** Obtiene el documento (segundo plano: llamada al Controller). */
    protected abstract D cargarDocumento(long id) throws Exception;

    /**
     * Guarda la cabecera y las líneas (segundo plano). {@code actual} es el
     * documento mostrado (sin id si es nuevo); devuelve el documento guardado.
     */
    protected abstract D guardarDocumento(D actual, Valores cabecera, List<L> lineas) throws Exception;

    /** Id del documento ({@code null} si aún no se guardó). */
    protected abstract Long id(D documento);

    /** "Compra N.º 12" o "Nueva compra". */
    protected abstract String tituloDocumento(D documento);

    /** Agrega los campos de cabecera (una sola vez). */
    protected abstract void camposCabecera(Formulario f);

    /** Pone en los campos los valores del documento (al abrir, guardar o descartar). */
    protected abstract void mostrarCabecera(Formulario f, D documento);

    /** Columnas, buscador para agregar ({@code agregarCon}), {@code unico}, {@code vacio}… (una sola vez). */
    protected abstract void configurarLineas(EditorLineas<L> editor);

    /** Líneas del documento para el editor. */
    protected abstract List<L> lineasDe(D documento);

    /** Filas del panel de totales para estos valores (se llama en cada cambio). */
    protected abstract List<Total> totales(Valores cabecera, List<L> lineas);

    // ================================================================ hooks opcionales

    /** Estado para el badge ({@link com.domina.erp.ui.componentes.basicos.Estados}); {@code null} = sin badge. */
    protected Enum<?> estado(D documento) {
        return null;
    }

    /** Línea bajo el título (usuario, fecha); {@code null} = nada. */
    protected String subtituloDocumento(D documento) {
        return null;
    }

    /** ¿Se puede editar? (p. ej. solo en BORRADOR). */
    protected boolean esEditable(D documento) {
        return true;
    }

    /** Botones de estado a la derecha del título; la barra llega vacía cada vez que se muestra un documento. */
    protected void acciones(D documento, BarraAcciones barra) {
    }

    /** Error de una línea ({@code null} = válida). */
    protected String validarLinea(L linea) {
        return null;
    }

    /** Error general antes de guardar ({@code null} = válido). Por defecto exige al menos una línea. */
    protected String validarDocumento(Valores cabecera, List<L> lineas) {
        return lineas.isEmpty() ? "Agrega al menos una línea." : null;
    }

    /** ¿Son iguales las líneas? (para detectar cambios). */
    protected boolean mismasLineas(List<L> guardadas, List<L> actuales) {
        return Objects.equals(guardadas, actuales);
    }

    /** Componente bajo los totales (p. ej. adjunto del comprobante); se crea una vez. {@code null} = nada. */
    protected Node bajoTotales() {
        return null;
    }

    /** Tras pintar un documento (para actualizar {@link #bajoTotales()} u otros). */
    protected void alMostrarDocumento(D documento) {
    }

    /** ¿Mostrar la flecha "volver" a la izquierda del título? */
    protected boolean conVolver() {
        return false;
    }

    /** Vuelve a la lista (la plantilla ya preguntó por los cambios). */
    protected void volver() {
    }

    /** Texto del botón de guardar de la barra de cambios. */
    protected String textoGuardar() {
        return "Guardar";
    }

    /** Toast tras guardar ({@code null} = sin toast). */
    protected String mensajeGuardado(D documento) {
        return tituloDocumento(documento) + " guardada";
    }

    /** Título de la tarjeta de líneas. */
    protected String tituloLineas() {
        return "Detalle";
    }

    /** Título del panel de totales. */
    protected String tituloTotales() {
        return "Resumen";
    }

    /** Máximo de columnas de la cabecera (1–3); se ajusta al ancho. */
    protected int columnasCabecera() {
        return 3;
    }

    /** Ancho mínimo de cada columna de la cabecera. */
    protected double anchoMinimoCampo() {
        return 220;
    }

    // ================================================================ construcción

    @Override
    protected Node construir() {
        encabezado = Piezas.encabezado("", null, null);
        if (conVolver()) {
            Boton volverBtn = Boton.icono(Iconos.FLECHA_IZQ, "Volver a la lista").alPulsar(() -> confirmarSalida(this::volver));
            volverBtn.getStyleClass().add("dm-documento__volver");
            encabezado.setInicio(volverBtn);
        }

        formulario = Formulario.nuevo();
        camposCabecera(formulario);
        formulario.columnasResponsivas(columnasCabecera(), anchoMinimoCampo());
        Tarjeta tarjetaCabecera = new Tarjeta(formulario.nodo());
        tarjetaCabecera.getStyleClass().add("dm-documento__cabecera");

        editor = new EditorLineas<>();
        configurarLineas(editor);
        editor.altoSegunLineas(FILAS_MAXIMAS);
        Label lblLineas = new Label(tituloLineas());
        lblLineas.getStyleClass().addAll("texto-subtitulo", "dm-documento__titulo-tarjeta");
        Tarjeta tarjetaLineas = new Tarjeta(lblLineas, editor.nodo());
        tarjetaLineas.getStyleClass().add("dm-documento__lineas");

        izquierda = new VBox(Tokens.ESPACIO_LG, tarjetaCabecera, tarjetaLineas);
        izquierda.setFillWidth(true);
        izquierda.setMinWidth(0);
        HBox.setHgrow(izquierda, Priority.ALWAYS);

        nodoTotales = tarjetaTotales();
        anchoFijo(nodoTotales);
        nodoExtra = bajoTotales();
        panelDerecho = new VBox(Tokens.ESPACIO_LG, nodoTotales);
        if (nodoExtra != null) {
            anchoFijo(nodoExtra);
            panelDerecho.getChildren().add(nodoExtra);
        }
        panelDerecho.getStyleClass().add("dm-documento__panel");
        anchoFijo(panelDerecho);
        filaTotales.setAlignment(Pos.TOP_RIGHT);
        filaTotales.setFillHeight(false);
        filaTotales.getStyleClass().add("dm-documento__fila-totales");

        columnas = new HBox(Tokens.ESPACIO_XL, izquierda, panelDerecho);
        columnas.setAlignment(Pos.TOP_LEFT);
        columnas.setFillHeight(false);   // cada tarjeta mide su contenido
        columnas.widthProperty().addListener((o, a, ancho) -> acomodarColumnas(ancho.doubleValue()));

        filaAcciones.setAlignment(Pos.CENTER_LEFT);
        filaAcciones.getStyleClass().add("dm-documento__fila-acciones");
        encabezado.tituloLabel().setMinWidth(Region.USE_PREF_SIZE);
        encabezado.widthProperty().addListener((o, a, b) -> acomodarEncabezado());
        encabezado.acciones().getChildren().addListener(
                (javafx.collections.ListChangeListener<Node>) c -> javafx.application.Platform.runLater(this::acomodarEncabezado));
        cuerpo = Piezas.raiz(encabezado, columnas);
        cuerpo.getStyleClass().add("dm-documento");
        ScrollPane scroll = Piezas.raizConScroll(cuerpo);
        contenido = scroll;
        zona.getChildren().setAll(contenido);
        VBox.setVgrow(zona, Priority.ALWAYS);

        barraCambios = barraCambios();
        VBox raiz = new VBox(zona, barraCambios);
        raiz.setFillWidth(true);
        // Ctrl+S con el foco en cualquier parte de la página (también en una celda a medio escribir).
        raiz.addEventFilter(KeyEvent.KEY_PRESSED, e -> {
            if (GUARDAR.match(e)) {
                e.consume();
                guardar((Runnable) null);
            }
        });

        // Totales en vivo: cualquier campo de cabecera o línea.
        for (CampoFormulario<?> c : formulario.campos()) {
            c.entrada().valorProperty().addListener((o, a, b) -> alCambiar());
        }
        editor.alCambiar(this::alCambiar);
        recalcularTotales();
        actualizarBarra();
        return raiz;
    }

    private Tarjeta tarjetaTotales() {
        Label titulo = new Label(tituloTotales());
        titulo.getStyleClass().addAll("texto-subtitulo", "dm-documento__titulo-tarjeta");
        Tarjeta t = new Tarjeta(titulo, filasTotales);
        t.getStyleClass().add("dm-documento__totales");
        return t;
    }

    private HBox barraCambios() {
        Node icono = Iconos.crear(Iconos.ALERTA, Tokens.ICONO_SM);
        icono.getStyleClass().add("dm-alerta__icono");
        Label texto = new Label("Cambios sin guardar · Ctrl+S para guardar");
        texto.getStyleClass().add("dm-alerta__texto");
        Region espacio = new Region();
        HBox.setHgrow(espacio, Priority.ALWAYS);
        botonDescartar = Boton.secundario("Descartar", Iconos.DESHACER).alPulsar(this::descartar);
        botonGuardar = Boton.primario(textoGuardar(), Iconos.GUARDAR).atajo("Ctrl+S").alPulsar(() -> guardar((Runnable) null));
        HBox barra = new HBox(Tokens.ESPACIO_SM, icono, texto, espacio, botonDescartar, botonGuardar);
        barra.setAlignment(Pos.CENTER_LEFT);
        barra.getStyleClass().addAll("dm-alerta", "dm-alerta--advertencia", "dm-documento__barra-cambios");
        VBox.setMargin(barra, new Insets(0, Tokens.ESPACIO_XL, Tokens.ESPACIO_LG, Tokens.ESPACIO_XL));
        return barra;
    }

    /**
     * Totales a la derecha si caben; si no, debajo de las líneas, en una fila
     * alineada a la derecha (el componente extra a su izquierda), con el mismo ancho fijo.
     */
    private void acomodarColumnas(double ancho) {
        boolean apilar = ancho > 0 && debeApilar(ancho);
        if (apilar == apilado) {
            return;
        }
        apilado = apilar;
        if (apilar) {
            columnas.getChildren().remove(panelDerecho);
            panelDerecho.getChildren().clear();
            if (nodoExtra != null) {
                filaTotales.getChildren().add(nodoExtra);
            }
            filaTotales.getChildren().add(nodoTotales);
            izquierda.getChildren().add(filaTotales);
        } else {
            izquierda.getChildren().remove(filaTotales);
            filaTotales.getChildren().clear();
            panelDerecho.getChildren().add(nodoTotales);
            if (nodoExtra != null) {
                panelDerecho.getChildren().add(nodoExtra);
            }
            columnas.getChildren().add(panelDerecho);
        }
    }

    /**
     * Si el título y las acciones no caben en una línea, las acciones pasan a
     * una fila propia bajo el título (nada se recorta con "…").
     */
    private void acomodarEncabezado() {
        double ancho = encabezado.getWidth();
        if (ancho <= 0) {
            return;
        }
        BarraAcciones acciones = encabezado.acciones();
        double necesario = encabezado.getInsets().getLeft() + encabezado.getInsets().getRight();
        int hijos = 0;
        for (Node n : encabezado.getChildren()) {
            if (n != acciones && n.isManaged()) {
                necesario += n.prefWidth(-1);
                hijos++;
            }
        }
        double anchoAcciones = acciones.getChildren().isEmpty() ? 0 : acciones.prefWidth(-1);
        necesario += anchoAcciones + encabezado.getSpacing() * hijos;
        boolean abajo = anchoAcciones > 0 && necesario > ancho;
        boolean estaAbajo = acciones.getParent() == filaAcciones;
        if (abajo == estaAbajo) {
            return;
        }
        if (abajo) {
            encabezado.getChildren().remove(acciones);
            filaAcciones.getChildren().setAll(acciones);
            cuerpo.getChildren().add(cuerpo.getChildren().indexOf(encabezado) + 1, filaAcciones);
        } else {
            filaAcciones.getChildren().clear();
            cuerpo.getChildren().remove(filaAcciones);
            encabezado.getChildren().add(acciones);
        }
    }

    private static void anchoFijo(Node n) {
        if (n instanceof Region r) {
            r.setMinWidth(ANCHO_TOTALES);
            r.setPrefWidth(ANCHO_TOTALES);
            r.setMaxWidth(ANCHO_TOTALES);
        }
    }

    /** ¿Con este ancho de contenido los totales van debajo? (lógica pura, para pruebas). */
    static boolean debeApilar(double anchoContenido) {
        return anchoContenido < ANCHO_PARA_APILAR;
    }

    // ================================================================ ciclo

    @Override
    public void alMostrar() {
        super.alMostrar();
        if (!abierto) {
            abrirNuevo();
        }
    }

    @Override
    protected void refrescar() {
        if (idCargado != null && !hayCambios() && guardado == null) {
            abrir(idCargado);
        }
    }

    @Override
    protected void atajosExtra(Atajos registro) {
        registro.registrar(Atajos.ctrl(KeyCode.S), () -> guardar((Runnable) null));
    }

    @Override
    public boolean tieneCambiosSinGuardar() {
        return hayCambios();
    }

    @Override
    public boolean puedeGuardarCambios() {
        return editable;
    }

    @Override
    public void guardarCambios(Runnable siGuarda) {
        guardar(siGuarda);
    }

    // ================================================================ API

    /** Abre un documento nuevo en blanco (editable). */
    public final void abrirNuevo() {
        vista();
        cancelarCarga();
        abierto = true;
        idCargado = null;
        documento = null;
        mostrar(documentoNuevo());
        Movimiento.entrar(contenido);
    }

    /** Carga el documento {@code id} en segundo plano (esqueleto mientras tanto; error con Reintentar). */
    public final void abrir(long id) {
        vista();
        cancelarCarga();
        abierto = true;
        idCargado = id;
        boolean mismo = documento != null && Objects.equals(id(documento), id);
        if (!mismo) {
            documento = null;
            encabezado.setTitulo("Cargando…");
            encabezado.setSubtitulo(null);
            encabezado.setJuntoAlTitulo(null);
            encabezado.acciones().getChildren().clear();
            zona.getChildren().setAll(esqueleto());
            actualizarBarra();
        }
        carga = tarea(Tareas.ejecutar(() -> cargarDocumento(id), d -> {
            carga = null;
            boolean venia = zona.getChildren().size() != 1 || zona.getChildren().get(0) != contenido;
            zona.getChildren().setAll(contenido);
            mostrar(d);
            if (venia) {
                Movimiento.entrar(contenido);
            }
        }, error -> {
            carga = null;
            Throwable real = Tareas.desenvolver(error);
            log.warn("No se pudo cargar el documento {}: {}", id, real.getMessage());
            documento = null;
            encabezado.setTitulo("No se pudo abrir el documento");
            encabezado.setJuntoAlTitulo(null);
            encabezado.acciones().getChildren().clear();
            String msg = real.getMessage() == null ? "Error inesperado al cargar." : real.getMessage();
            zona.getChildren().setAll(new EstadoError(msg, () -> abrir(id)));
            actualizarBarra();
        }));
    }

    /** Documento mostrado ({@code null} mientras carga o si falló). */
    public final D documento() {
        return documento;
    }

    /** ¿Hay cambios en la cabecera o en las líneas respecto de lo guardado? */
    public final boolean hayCambios() {
        if (documento == null || !editable || formulario == null) {
            return false;
        }
        return formulario.hayCambios() || !mismasLineas(originales, editor.lineas());
    }

    /** ¿El documento mostrado es editable? */
    public final boolean editable() {
        return editable;
    }

    /**
     * Ejecuta {@code accion} directamente si no hay cambios; si los hay,
     * pregunta Guardar (guarda y, si sale bien, sigue) / Descartar / Seguir editando.
     */
    public final void confirmarSalida(Runnable accion) {
        if (!hayCambios()) {
            accion.run();
            return;
        }
        Confirmacion.cambiosSinGuardar("¿Guardar los cambios?",
                "«" + tituloDocumento(documento) + "» tiene cambios sin guardar. Si no los guardas, se perderán.",
                this::guardar,
                () -> {
                    descartarSinPreguntar();
                    accion.run();
                });
    }

    /** Guarda si hay cambios (lo mismo que el botón o {@code Ctrl+S}). */
    public final void guardar() {
        guardar((Runnable) null);
    }

    /**
     * Guarda y, solo si sale bien, ejecuta {@code despues}. Sin cambios lo
     * ejecuta directamente; si la validación falla, no lo ejecuta.
     */
    public final void guardar(Runnable despues) {
        guardar(despues, null);
    }

    /**
     * Como {@link #guardar(Runnable)}, y si no se guarda (validación, error del
     * backend o un guardado ya en curso) ejecuta {@code siNoGuarda}.
     */
    public final void guardar(Runnable despues, Runnable siNoGuarda) {
        Runnable fallo = siNoGuarda == null ? () -> { } : siNoGuarda;
        if (documento == null || !editable || guardado != null) {
            fallo.run();
            return;
        }
        confirmarEdicionEnCurso();
        if (!hayCambios()) {
            if (despues != null) {
                despues.run();
            }
            return;
        }
        if (!formulario.validar()) {
            fallo.run();
            return;
        }
        Valores v = formulario.valores();
        List<L> ls = editor.lineas();
        String general = validarDocumento(v, ls);
        if (general != null) {
            editor.mostrarErrores(new ValidacionException(general));
            fallo.run();
            return;
        }
        if (!editor.validar(this::validarLinea)) {
            fallo.run();
            return;
        }
        D actual = documento;
        Tarea<D> t = tarea(Tareas.ejecutar(() -> guardarDocumento(actual, v, ls), d -> {
            guardado = null;
            mostrar(d);
            String msg = mensajeGuardado(d);
            if (msg != null) {
                Toasts.exito(msg);
            }
            if (despues != null) {
                despues.run();
            }
        }, error -> {
            guardado = null;
            actualizarBarra();
            mostrarError(Tareas.desenvolver(error));
            fallo.run();
        }));
        guardado = t;
        botonGuardar.vincularCarga(t.enCursoProperty());
        t.enCursoProperty().addListener((o, a, enCurso) -> {
            if (!enCurso && guardado == t) {   // cancelada al salir de la página
                guardado = null;
                actualizarBarra();
            }
        });
        actualizarBarra();
    }

    // ================================================================ para subclases

    /**
     * Acción de estado en segundo plano (confirmar, anular, eliminar borrador):
     * pone {@code boton} en carga, ejecuta {@code trabajo} y pinta el documento
     * que devuelve (si cambió el estado, el badge se anima). Luego
     * {@code despues} (p. ej. un toast). Si {@code trabajo} devuelve
     * {@code null}, no repinta (p. ej. tras eliminar, la subclase vuelve a la lista).
     */
    protected final void ejecutarAccion(Boton boton, Callable<D> trabajo, Consumer<D> despues) {
        if (guardado != null) {
            return;
        }
        Tarea<D> t = tarea(Tareas.ejecutar(trabajo, d -> {
            if (d != null) {
                mostrar(d);
            }
            if (despues != null) {
                despues.accept(d);
            }
        }, error -> mostrarError(Tareas.desenvolver(error))));
        if (boton != null) {
            boton.vincularCarga(t.enCursoProperty());
        }
    }

    /**
     * Pide confirmación y luego {@link #ejecutarAccion}. Si hay cambios, los
     * guarda antes (una acción de estado nunca deja cambios atrás).
     */
    protected final void confirmarYEjecutar(Confirmacion.Pregunta pregunta, TipoAccion tipo, Boton boton,
                                            Callable<D> trabajo, Consumer<D> despues) {
        Runnable lanzar = () -> Confirmacion.preguntar(pregunta.titulo(), pregunta.mensaje(), pregunta.textoBoton(),
                tipo, () -> ejecutarAccion(boton, trabajo, despues));
        if (hayCambios()) {
            guardar(lanzar);
        } else {
            lanzar.run();
        }
    }

    /** Pinta un documento que la subclase ya tiene (p. ej. devuelto por otra acción). */
    protected final void mostrarDocumento(D d) {
        mostrar(d);
    }

    /** Recalcula los totales (p. ej. cuando llega un dato cargado aparte). */
    protected final void recalcularTotales() {
        if (formulario == null) {
            return;
        }
        List<Total> filas = totales(formulario.valores(), editor.lineas());
        filasTotales.getChildren().clear();
        if (filas == null) {
            return;
        }
        for (Total t : filas) {
            filasTotales.getChildren().add(filaTotal(t));
        }
    }

    protected final Formulario formulario() {
        return formulario;
    }

    protected final EditorLineas<L> editor() {
        return editor;
    }

    protected final EncabezadoPagina encabezado() {
        return encabezado;
    }

    // ================================================================ interno

    private void mostrar(D d) {
        Objects.requireNonNull(d, "documento");
        D anterior = documento;
        Enum<?> estadoAnterior = anterior == null ? null : estado(anterior);
        boolean mismoDocumento = anterior != null && id(anterior) != null && Objects.equals(id(anterior), id(d));
        documento = d;
        idCargado = id(d);
        editable = esEditable(d);

        pintando = true;
        try {
            mostrarCabecera(formulario, d);
            formulario.limpiarErrores();
            formulario.tomarInstantanea();
            List<L> deDocumento = lineasDe(d);
            originales = deDocumento == null ? List.of() : List.copyOf(deDocumento);
            editor.setLineas(originales);
            editor.limpiarErrores();
        } finally {
            pintando = false;
        }
        formulario.deshabilitar(!editable);
        editor.soloLectura(!editable);
        zona.pseudoClassStateChanged(javafx.css.PseudoClass.getPseudoClass("solo-lectura"), !editable);

        encabezado.setTitulo(tituloDocumento(d));
        encabezado.setSubtitulo(subtituloDocumento(d));
        Enum<?> est = estado(d);
        if (est == null) {
            encabezado.setJuntoAlTitulo(null);
            badge = null;
        } else {
            if (badge == null) {
                badge = EstadoBadge.de(est);
                badge.getStyleClass().add("dm-documento__estado");
            } else {
                badge.mostrar(est);
            }
            encabezado.setJuntoAlTitulo(badge);
            if (mismoDocumento && estadoAnterior != null && estadoAnterior != est) {
                Movimiento.pulso(badge);
                Movimiento.resaltar(badge);
            }
        }
        encabezado.acciones().getChildren().clear();
        acciones(d, encabezado.acciones());

        recalcularTotales();
        actualizarBarra();
        alMostrarDocumento(d);
    }

    private void alCambiar() {
        if (pintando) {
            return;
        }
        recalcularTotales();
        actualizarBarra();
    }

    private void actualizarBarra() {
        if (barraCambios == null) {
            return;
        }
        boolean mostrar = hayCambios() || guardado != null;
        boolean antes = barraCambios.isVisible();
        barraCambios.setVisible(mostrar);
        barraCambios.setManaged(mostrar);
        botonDescartar.setDisable(guardado != null);
        if (mostrar && !antes) {
            Movimiento.entrar(barraCambios);
        }
    }

    private void descartar() {
        if (!hayCambios()) {
            return;
        }
        Confirmacion.preguntar("¿Descartar los cambios?",
                "Se perderán los cambios de «" + tituloDocumento(documento) + "» que no se han guardado.",
                "Descartar", TipoAccion.PELIGRO, "Seguir editando", this::descartarSinPreguntar, null);
    }

    private void descartarSinPreguntar() {
        if (documento == null) {
            return;
        }
        D d = documento;
        documento = null;   // no es un cambio de estado: sin animación del badge
        mostrar(d);
    }

    private Node filaTotal(Total t) {
        Label etiqueta = new Label(t.etiqueta());
        Label valor = new Label(t.valor());
        etiqueta.setMinWidth(Region.USE_PREF_SIZE);
        valor.setMinWidth(Region.USE_PREF_SIZE);
        Region espacio = new Region();
        HBox.setHgrow(espacio, Priority.ALWAYS);
        HBox fila = new HBox(Tokens.ESPACIO_SM, etiqueta, espacio, valor);
        fila.setAlignment(t.destacado() ? Pos.BASELINE_LEFT : Pos.CENTER_LEFT);
        fila.getStyleClass().add("dm-documento__total");
        etiqueta.getStyleClass().add("dm-documento__total-etiqueta");
        valor.getStyleClass().add("dm-documento__total-valor");
        if (t.destacado()) {
            fila.getStyleClass().add("dm-documento__total--destacado");
        }
        return fila;
    }

    /** Los {@code detalles[i].x} van a su línea; el resto, al formulario de cabecera. */
    private void mostrarError(Throwable real) {
        if (!(real instanceof NegocioException n)) {
            Errores.mostrar(real);
            return;
        }
        List<DetalleError> deLineas = new ArrayList<>();
        List<DetalleError> otros = new ArrayList<>();
        for (DetalleError d : n.getDetalles()) {
            (EditorLineas.esCampoDeLinea(d.campo()) ? deLineas : otros).add(d);
        }
        if (deLineas.isEmpty()) {
            formulario.mostrarErrores(n);
            return;
        }
        editor.mostrarErrores(new NegocioException(n.getCodigo(), n.getMessage(), deLineas));
        if (!otros.isEmpty()) {
            formulario.mostrarErrores(new NegocioException(n.getCodigo(), n.getMessage(), otros));
        }
    }

    /** Si hay una celda a medio escribir, la confirma (quitándole el foco) antes de guardar. */
    private void confirmarEdicionEnCurso() {
        if (editor.tabla().getEditingCell() != null) {
            editor.tabla().requestFocus();
        }
    }

    private void cancelarCarga() {
        if (carga != null) {
            carga.cancelar();
            carga = null;
        }
    }

    private static Node esqueleto() {
        VBox v = new VBox(Tokens.ESPACIO_LG, Esqueleto.lineas(2), Esqueleto.tabla(4, 4));
        v.setPadding(new Insets(Tokens.ESPACIO_XL));
        v.setAlignment(Pos.TOP_LEFT);
        v.setFillWidth(true);
        return v;
    }
}
