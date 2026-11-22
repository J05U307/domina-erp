package com.domina.erp.ui.modulos.catalogo;

import com.domina.erp.catalogo.controller.CategoriaController;
import com.domina.erp.catalogo.controller.ProductoController;
import com.domina.erp.catalogo.controller.RecetaController;
import com.domina.erp.catalogo.dto.CategoriaResponse;
import com.domina.erp.catalogo.dto.ProductoCreateRequest;
import com.domina.erp.catalogo.dto.ProductoResponse;
import com.domina.erp.catalogo.dto.ProductoUpdateRequest;
import com.domina.erp.catalogo.entity.TipoProducto;
import com.domina.erp.inventario.controller.InsumoController;
import com.domina.erp.seguridad.Roles;
import com.domina.erp.shared.enums.Estado;
import com.domina.erp.ui.componentes.basicos.EstadoBadge;
import com.domina.erp.ui.componentes.bloques.CampoFormulario;
import com.domina.erp.ui.componentes.bloques.EncabezadoPagina;
import com.domina.erp.ui.componentes.complejos.VistaMaestroDetalle;
import com.domina.erp.ui.componentes.entradas.ComboBuscable;
import com.domina.erp.ui.componentes.entradas.ComboEnum;
import com.domina.erp.ui.componentes.overlays.MenuAcciones;
import com.domina.erp.ui.componentes.overlays.ModalFormulario;
import com.domina.erp.ui.componentes.tabla.AccionFila;
import com.domina.erp.ui.componentes.tabla.ContextoAccion;
import com.domina.erp.ui.infra.Atajos;
import com.domina.erp.ui.infra.Hilos;
import com.domina.erp.ui.infra.Permisos;
import com.domina.erp.ui.infra.Tareas;
import com.domina.erp.ui.plantillas.PantallaMaestroDetalle;
import com.domina.erp.ui.shell.ConParametro;
import com.domina.erp.ui.shell.FiltroInicial;
import com.domina.erp.ui.shell.PaginaMenu;
import com.domina.erp.ui.shell.Pantalla;
import com.domina.erp.ui.tema.Iconos;
import com.domina.erp.ui.tema.Tokens;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import org.kordamp.ikonli.Ikon;
import org.springframework.context.annotation.Lazy;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Objects;

/**
 * Productos y variantes (doc 12 · 09-4 tarea 3.7; HU CAT-03 a CAT-08, CAT-10).
 * Izquierda: buscador (servidor) + filtros Categoría / Tipo / Estado, contador
 * y "Limpiar filtros"; lista con "Cargar más". Derecha: {@link FichaProducto}.
 * Producto nuevo/editar en drawer (el tipo no cambia al editar, CAT-04).
 *
 * <p>Acepta {@code FiltroInicial.categoria(id)} ("Ver productos" de
 * Categorías). Lectura ADMINISTRADOR y CAJERO; escritura ADMINISTRADOR.
 * Clic derecho en un producto: Editar · Activar/Desactivar.</p>
 *
 * <p>Cambios sin guardar en la receta: al elegir otro producto, al salir de
 * la página o al cambiar de variante se pregunta Guardar / Descartar /
 * Seguir editando; una recarga (F5, filtros) no rehace la ficha mientras
 * tenga cambios. {@code Ctrl+S} guarda la receta con su pestaña a la vista.</p>
 */
@Component
@Lazy
@Pantalla(PaginaMenu.PRODUCTOS)
public class PantallaProductos extends PantallaMaestroDetalle<ProductoResponse>
        implements ConParametro<FiltroInicial> {

    private final ProductoController productos;
    private final CategoriaController categorias;
    private final RecetaController recetas;
    private final InsumoController insumos;

    private final ComboBuscable<CategoriaResponse> filtroCategoria = new ComboBuscable<CategoriaResponse>()
            .texto(CategoriaResponse::nombre)
            .subtexto(c -> c.estado() == Estado.ACTIVO ? "" : "Inactiva")
            .permitirVacio("Todas las categorías")
            .placeholder("Todas las categorías");
    private final ComboEnum<TipoProducto> filtroTipo = ComboEnum.de(TipoProducto.class).opcionTodos("Todos los tipos");
    private final ComboEnum<Estado> filtroEstado = ComboEnum.de(Estado.class).opcionTodos("Todos los estados");
    private final Label contador = new Label();
    private final Hyperlink limpiar = new Hyperlink("Limpiar filtros");

    // Copia de los filtros para leerlos desde el hilo de la consulta.
    private volatile Long idCategoria;
    private volatile TipoProducto tipo;
    private volatile Estado estado = Estado.ACTIVO;
    private Long categoriaPendiente;
    private boolean categoriasCargadas;
    private FichaProducto ficha;

    public PantallaProductos(ProductoController productos, CategoriaController categorias,
                             RecetaController recetas, InsumoController insumos) {
        this.productos = productos;
        this.categorias = categorias;
        this.recetas = recetas;
        this.insumos = insumos;
    }

    @Override
    public PaginaMenu pagina() {
        return PaginaMenu.PRODUCTOS;
    }

    @Override
    protected Ikon icono() {
        return Iconos.PRODUCTO;
    }

    @Override
    protected void configurar(VistaMaestroDetalle<ProductoResponse> v, EncabezadoPagina e) {
        v.celda(this::celda).id(ProductoResponse::id)
         .placeholderBusqueda("Buscar producto…")
         .origenServidor((texto, pagina) -> {
             var r = productos.listar(LogicaCatalogo.filtro(texto, estado, idCategoria, tipo),
                     PageRequest.of(pagina.getPageNumber(), pagina.getPageSize(), Sort.by("nombre")));
             long total = r.getTotalElements();
             Hilos.enUi(() -> contador.setText(total == 1 ? "1 producto" : total + " productos"));
             return r;
         })
         .detalle(this::crearFicha)
         .confirmarCambio(seguir -> {
             if (ficha == null) {
                 seguir.run();
             } else {
                 ficha.confirmarSalida(seguir);
             }
         })
         .conservarDetalleSi(this::tieneCambiosSinGuardar)
         .setFiltros(filtros())
         .vacio("Aún no hay productos", "Crea el primero con «Nuevo producto».")
         .sinSeleccion("Elige un producto", "Verás sus variantes y, si es preparado, su receta.");
        botonNuevo(e, "Nuevo producto", () -> abrirProducto(null), Roles.ADMINISTRADOR);
        cargarCategorias();
    }

    // ---------------------------------------------------------------- filtros

    private Node filtros() {
        filtroEstado.setValor(Estado.ACTIVO);
        GridPane g = new GridPane();
        g.setHgap(Tokens.ESPACIO_SM);
        g.setVgap(Tokens.ESPACIO_SM);
        ColumnConstraints c0 = new ColumnConstraints();
        ColumnConstraints c1 = new ColumnConstraints();
        c1.setHgrow(Priority.ALWAYS);
        c1.setFillWidth(true);
        g.getColumnConstraints().addAll(c0, c1);
        fila(g, 0, "Categoría", filtroCategoria.nodo());
        fila(g, 1, "Tipo", filtroTipo.nodo());
        fila(g, 2, "Estado", filtroEstado.nodo());

        contador.getStyleClass().addAll("texto-muted", "texto-pequeno");
        limpiar.getStyleClass().add("dm-enlace");
        limpiar.setOnAction(e -> limpiarFiltros());
        Region espacio = new Region();
        HBox.setHgrow(espacio, Priority.ALWAYS);
        HBox pie = new HBox(Tokens.ESPACIO_SM, contador, espacio, limpiar);
        pie.setAlignment(Pos.CENTER_LEFT);

        filtroCategoria.valorProperty().addListener((o, a, b) -> {
            idCategoria = b == null ? null : b.id();
            alCambiarFiltro();
        });
        filtroTipo.valorProperty().addListener((o, a, b) -> {
            tipo = b;
            alCambiarFiltro();
        });
        filtroEstado.valorProperty().addListener((o, a, b) -> {
            estado = b;
            alCambiarFiltro();
        });
        actualizarLimpiar();
        return new VBox(Tokens.ESPACIO_SM, g, pie);
    }

    private static void fila(GridPane g, int fila, String texto, Node control) {
        Label l = new Label(texto);
        l.getStyleClass().add("texto-etiqueta");
        if (control instanceof Region r) {
            r.setMaxWidth(Double.MAX_VALUE);
            r.setPrefWidth(160);
        }
        g.addRow(fila, l, control);
    }

    private void alCambiarFiltro() {
        actualizarLimpiar();
        if (maestro() != null) {
            maestro().recargar();
        }
    }

    private void actualizarLimpiar() {
        boolean activos = idCategoria != null || tipo != null || estado != Estado.ACTIVO;
        limpiar.setVisible(activos);
        limpiar.setManaged(activos);
    }

    private void limpiarFiltros() {
        filtroCategoria.setValor(null);
        filtroTipo.setValor(null);
        filtroEstado.setValor(Estado.ACTIVO);
        maestro().campoBusqueda().limpiar();
    }

    private void cargarCategorias() {
        tarea(Tareas.ejecutar(categorias::listar, lista -> {
            filtroCategoria.setItems(lista);
            categoriasCargadas = true;
            if (categoriaPendiente != null) {
                elegirCategoria(categoriaPendiente);
            }
        }));
    }

    private void elegirCategoria(Long id) {
        CategoriaResponse c = filtroCategoria.items().stream()
                .filter(x -> Objects.equals(x.id(), id)).findFirst().orElse(null);
        categoriaPendiente = null;
        if (c != null) {
            filtroCategoria.setValor(c);
        }
    }

    /** Desde "Ver productos" de Categorías: filtra por esa categoría. */
    @Override
    public void aplicarParametro(FiltroInicial filtro) {
        if (filtro == null || filtro.idCategoria() == null) {
            return;
        }
        if (categoriasCargadas) {
            elegirCategoria(filtro.idCategoria());
        } else {
            categoriaPendiente = filtro.idCategoria();
        }
    }

    @Override
    protected void refrescar() {
        super.refrescar();
        cargarCategorias();
    }

    @Override
    public boolean tieneCambiosSinGuardar() {
        return ficha != null && ficha.hayCambios();
    }

    /** "Guardar" del aviso al salir de la página: guarda la receta y, si sale bien, sale. */
    @Override
    public boolean puedeGuardarCambios() {
        return true;
    }

    @Override
    public void guardarCambios(Runnable siGuarda) {
        if (ficha == null) {
            siGuarda.run();
        } else {
            ficha.guardarAntesDeSalir(siGuarda);
        }
    }

    @Override
    protected void atajosExtra(Atajos registro) {
        registro.registrar(Atajos.ctrl(KeyCode.S), () -> {
            if (ficha != null) {
                ficha.guardarReceta();
            }
        });
    }

    @Override
    public void alOcultar() {
        super.alOcultar();
        if (ficha != null) {
            ficha.cancelar();
        }
    }

    // ---------------------------------------------------------------- lista y ficha

    private Node celda(ProductoResponse p) {
        Label nombre = new Label(p.nombre());
        nombre.getStyleClass().add("dm-maestro-detalle__titulo");
        Label sub = new Label(p.categoria() == null ? "Sin categoría" : p.categoria().nombre());
        sub.getStyleClass().addAll("texto-muted", "texto-pequeno");
        VBox textos = new VBox(2, nombre, sub);
        textos.setMinWidth(0);
        HBox.setHgrow(textos, Priority.ALWAYS);
        HBox caja = new HBox(Tokens.ESPACIO_SM, textos, EstadoBadge.de(p.tipoProducto()));
        if (p.estado() != Estado.ACTIVO) {
            caja.getChildren().add(EstadoBadge.de(p.estado()));
            textos.setOpacity(0.6);
        }
        caja.setAlignment(Pos.CENTER_LEFT);
        if (Permisos.permite(Roles.ADMINISTRADOR)) {
            caja.setOnContextMenuRequested(e -> {
                List<AccionFila<ProductoResponse>> acciones = List.of(
                        AccionFila.<ProductoResponse>nueva("Editar", Iconos.EDITAR).ejecutar(this::abrirProducto),
                        accionEstado());
                MenuAcciones.crear(acciones, p, contexto()).show(caja, e.getScreenX(), e.getScreenY());
                e.consume();
            });
        }
        return caja;
    }

    private Node crearFicha(ProductoResponse p) {
        if (ficha != null) {
            ficha.cancelar();
        }
        ficha = new FichaProducto(p, productos, recetas, insumos, () -> abrirProducto(p),
                List.of(accionEstado()), contexto());
        return ficha.nodo();
    }

    private AccionFila<ProductoResponse> accionEstado() {
        return AccionFila.cambiarEstadoPorId(ProductoResponse::estado, ProductoResponse::id, productos::cambiarEstado)
                .nombrando(ProductoResponse::nombre);
    }

    private ContextoAccion<ProductoResponse> contexto() {
        return new ContextoAccion<>() {
            @Override
            public void recargarYResaltar(ProductoResponse item) {
                maestro().recargarYSeleccionar(item.id());
            }

            @Override
            public void recargar() {
                maestro().recargar();
            }
        };
    }

    // ---------------------------------------------------------------- formulario

    /** Nuevo ({@code x == null}) o editar, en drawer; carga antes las categorías activas. */
    private void abrirProducto(ProductoResponse x) {
        tarea(Tareas.ejecutar(categorias::listar, lista -> formularioProducto(x,
                lista.stream().filter(c -> c.estado() == Estado.ACTIVO).toList())));
    }

    private void formularioProducto(ProductoResponse x, List<CategoriaResponse> activas) {
        ComboBuscable<CategoriaResponse> combo = new ComboBuscable<CategoriaResponse>()
                .texto(CategoriaResponse::nombre).items(activas).placeholder("Elige una categoría…");
        CategoriaResponse actual = x == null || x.categoria() == null ? preseleccion(activas)
                : activas.stream().filter(c -> c.id().equals(x.categoria().id())).findFirst().orElse(null);
        CampoFormulario<TipoProducto> campoTipo = CampoFormulario.segmentado("tipoProducto", "Tipo", TipoProducto.class)
                .obligatorio().valor(x, ProductoResponse::tipoProducto)
                .ayuda(x == null ? "Preparado: lleva receta. Reventa: se descuenta un insumo del inventario."
                        : "El tipo no se puede cambiar después de crear el producto.");
        if (x != null) {
            campoTipo.deshabilitado();
        }
        ModalFormulario.<ProductoCreateRequest, ProductoResponse>nuevo(x == null ? "Nuevo producto" : "Editar producto")
            .campo(CampoFormulario.texto("nombre", "Nombre").obligatorio().max(120).valor(x, ProductoResponse::nombre),
                   CampoFormulario.combo("idCategoria", "Categoría", combo).obligatorio()
                           .ayuda(x != null && actual == null ? "Su categoría está inactiva: elige otra activa." : null)
                           .valor(actual),
                   campoTipo,
                   CampoFormulario.area("descripcion", "Descripción").max(250).valor(x, ProductoResponse::descripcion))
            .construir(v -> new ProductoCreateRequest(v.<CategoriaResponse>idDe("idCategoria", CategoriaResponse::id),
                    v.texto("nombre"), v.textoONulo("descripcion"),
                    x == null ? v.<TipoProducto>enumeracion("tipoProducto") : x.tipoProducto()))
            .guardar(req -> x == null ? productos.crear(req)
                    : productos.actualizar(x.id(), new ProductoUpdateRequest(req.idCategoria(), req.nombre(),
                            req.descripcion())))
            .enDrawer()
            .exito(r -> "Producto guardado: " + r.nombre())
            .alGuardar(r -> maestro().recargarYSeleccionar(r.id()))
            .abrir();
    }

    /** Al crear: la categoría por la que se está filtrando, si está activa. */
    private CategoriaResponse preseleccion(List<CategoriaResponse> activas) {
        return idCategoria == null ? null
                : activas.stream().filter(c -> c.id().equals(idCategoria)).findFirst().orElse(null);
    }
}
