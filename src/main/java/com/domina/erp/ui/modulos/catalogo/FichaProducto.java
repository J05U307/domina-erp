package com.domina.erp.ui.modulos.catalogo;

import com.domina.erp.catalogo.controller.ProductoController;
import com.domina.erp.catalogo.controller.RecetaController;
import com.domina.erp.catalogo.dto.InsumoResumenResponse;
import com.domina.erp.catalogo.dto.ProductoResponse;
import com.domina.erp.catalogo.dto.VarianteCreateRequest;
import com.domina.erp.catalogo.dto.VarianteResponse;
import com.domina.erp.catalogo.dto.VarianteUpdateRequest;
import com.domina.erp.catalogo.entity.TipoProducto;
import com.domina.erp.inventario.controller.InsumoController;
import com.domina.erp.inventario.dto.InsumoFiltro;
import com.domina.erp.seguridad.Roles;
import com.domina.erp.shared.enums.Estado;
import com.domina.erp.ui.componentes.basicos.Boton;
import com.domina.erp.ui.componentes.basicos.EstadoBadge;
import com.domina.erp.ui.componentes.basicos.Tono;
import com.domina.erp.ui.componentes.bloques.CampoFormulario;
import com.domina.erp.ui.componentes.bloques.Pestanas;
import com.domina.erp.ui.componentes.bloques.Tarjeta;
import com.domina.erp.ui.componentes.entradas.ComboBuscable;
import com.domina.erp.ui.componentes.entradas.Entrada;
import com.domina.erp.ui.componentes.entradas.SegmentedControl;
import com.domina.erp.ui.componentes.estados.EstadoVacio;
import com.domina.erp.ui.componentes.overlays.MenuAcciones;
import com.domina.erp.ui.componentes.overlays.ModalFormulario;
import com.domina.erp.ui.componentes.tabla.AccionFila;
import com.domina.erp.ui.componentes.tabla.ContextoAccion;
import com.domina.erp.ui.componentes.tabla.OrigenLocal;
import com.domina.erp.ui.componentes.tabla.TablaDatos;
import com.domina.erp.ui.infra.Permisos;
import com.domina.erp.ui.infra.Tareas;
import com.domina.erp.ui.tema.Iconos;
import com.domina.erp.ui.tema.Tokens;
import javafx.application.Platform;
import javafx.geometry.Bounds;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.geometry.Side;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Tab;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import java.util.List;
import java.util.Objects;

/**
 * Panel derecho de Productos y variantes (doc 12 · 09-4 tarea 3.7; HU
 * CAT-07, CAT-08, CAT-09, CAT-10): cabecera del producto (Editar y "⋯") y
 * pestañas <b>Variantes</b> ({@link TablaDatos} local) y <b>Receta</b> (solo
 * PREPARADO y solo ADMINISTRADOR, que es quien puede consultar recetas en el
 * backend): selector de variante + {@link EditorReceta}, cargado al abrir la
 * pestaña por primera vez.
 *
 * <p>Se crea de nuevo cada vez que se selecciona un producto. Con cambios
 * sin guardar en la receta, cambiar de variante (selector o acción de fila
 * "Receta") pregunta Guardar / Descartar / Seguir editando, y la pantalla
 * usa {@link #confirmarSalida} antes de cambiar de producto.</p>
 */
final class FichaProducto {

    private final ProductoResponse producto;
    private final ProductoController productos;
    private final RecetaController recetas;
    private final InsumoController insumos;
    private final boolean escribe;
    private final boolean conReceta;

    private final ScrollPane raiz;
    private final VBox contenido;
    private final Pestanas pestanas = new Pestanas();
    private final Tab tabVariantes;
    private Tab tabReceta;
    private final TablaDatos<VarianteResponse> tabla;
    private final Label resumen = new Label();

    private EditorReceta editor;
    private final StackPane zonaSelector = new StackPane();
    private final VBox cuerpoReceta = new VBox(Tokens.ESPACIO_MD);
    private List<VarianteResponse> variantes = List.of();
    private Long idVarianteReceta;
    private Entrada<VarianteResponse> selector;
    private boolean ajustandoSelector;

    FichaProducto(ProductoResponse producto, ProductoController productos, RecetaController recetas,
                  InsumoController insumos, Runnable editarProducto, List<AccionFila<ProductoResponse>> menu,
                  ContextoAccion<ProductoResponse> contexto) {
        this.producto = producto;
        this.productos = productos;
        this.recetas = recetas;
        this.insumos = insumos;
        this.escribe = Permisos.permite(Roles.ADMINISTRADOR);
        this.conReceta = producto.tipoProducto() == TipoProducto.PREPARADO && escribe;

        tabla = crearTabla();
        tabVariantes = pestanas.agregar("Variantes", contenidoVariantes());
        if (conReceta) {
            tabReceta = pestanas.agregar("Receta", contenidoReceta());
            tabReceta.selectedProperty().addListener((o, a, sel) -> {
                if (sel) {
                    asegurarEditor();
                }
            });
        }

        contenido = new VBox(Tokens.ESPACIO_LG, cabecera(editarProducto, menu, contexto), pestanas);
        contenido.setPadding(new Insets(Tokens.ESPACIO_XL));
        contenido.setFillWidth(true);
        raiz = new ScrollPane(contenido);
        raiz.setFitToWidth(true);
        raiz.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        raiz.getStyleClass().add("dm-pagina__scroll");
        tabla.conectar();
    }

    Node nodo() {
        return raiz;
    }

    boolean hayCambios() {
        return editor != null && editor.hayCambios();
    }

    /** Antes de dejar este producto: pregunta si la receta tiene cambios sin guardar. */
    void confirmarSalida(Runnable accion) {
        if (editor == null) {
            accion.run();
        } else {
            editor.confirmarSalida(accion);
        }
    }

    /** Guarda la receta (si tiene cambios) y, solo si sale bien, ejecuta {@code despues}. */
    void guardarAntesDeSalir(Runnable despues) {
        if (editor == null) {
            despues.run();
        } else {
            editor.guardar(despues);
        }
    }

    /** {@code Ctrl+S} de la página: guarda la receta si su pestaña está a la vista. */
    void guardarReceta() {
        if (editor != null && tabReceta != null && tabReceta.isSelected()) {
            editor.guardar();
        }
    }

    void cancelar() {
        tabla.cancelar();
        if (editor != null) {
            editor.cancelar();
        }
    }

    /** Abre el modal de nueva variante (lo usa también el estado vacío). */
    void nuevaVariante() {
        abrirVariante(null);
    }

    // ---------------------------------------------------------------- cabecera

    private Node cabecera(Runnable editarProducto, List<AccionFila<ProductoResponse>> menu,
                          ContextoAccion<ProductoResponse> contexto) {
        Label titulo = new Label(producto.nombre());
        titulo.getStyleClass().add("texto-titulo");
        titulo.setWrapText(true);
        HBox nombre = new HBox(Tokens.ESPACIO_SM, titulo, EstadoBadge.de(producto.tipoProducto()),
                EstadoBadge.de(producto.estado()));
        nombre.setAlignment(Pos.CENTER_LEFT);
        Region espacio = new Region();
        HBox.setHgrow(espacio, Priority.ALWAYS);
        HBox fila = new HBox(Tokens.ESPACIO_SM, nombre, espacio);
        fila.setAlignment(Pos.CENTER_LEFT);
        if (escribe) {
            Boton editar = Boton.secundario("Editar", Iconos.EDITAR).alPulsar(editarProducto);
            Boton mas = Boton.icono(Iconos.MAS_OPCIONES, "Más acciones");
            mas.alPulsar(() -> MenuAcciones.crear(menu, producto, contexto).show(mas, Side.BOTTOM, 0, 4));
            fila.getChildren().addAll(editar, mas);
        }

        Label categoria = new Label(producto.categoria() == null ? "Sin categoría" : producto.categoria().nombre(),
                Iconos.crear(Iconos.CATEGORIA, Tokens.ICONO_SM));
        categoria.getStyleClass().add("texto-secundario");
        VBox caja = new VBox(Tokens.ESPACIO_SM, fila, categoria);
        if (producto.descripcion() != null && !producto.descripcion().isBlank()) {
            Label desc = new Label(producto.descripcion());
            desc.setWrapText(true);
            desc.getStyleClass().add("texto-muted");
            caja.getChildren().add(desc);
        }
        return new Tarjeta(caja);
    }

    // ---------------------------------------------------------------- variantes

    private TablaDatos<VarianteResponse> crearTabla() {
        boolean reventa = producto.tipoProducto() == TipoProducto.REVENTA;
        TablaDatos<VarianteResponse> t = TablaDatos.<VarianteResponse>nueva()
                .columnas(c -> {
                    c.texto("Variante", VarianteResponse::nombre).principal()
                     .moneda("Precio", VarianteResponse::precio);
                    if (reventa) {
                        c.texto("Insumo asociado", v -> v.insumoReventa() == null ? "—"
                                : v.insumoReventa().nombre() + " (" + v.insumoReventa().simbolo() + ")")
                         .prioridad(2);
                    }
                    c.booleano("Vendible", VarianteResponse::vendible, "Vendible", Tono.EXITO,
                                    LogicaCatalogo.textoNoVendible(producto.tipoProducto()), Tono.ADVERTENCIA)
                     .estado("Estado", VarianteResponse::estado);
                })
                .accionPrincipal(AccionFila.editar(this::abrirVariante))
                .acciones(AccionFila.cambiarEstadoPorId(VarianteResponse::estado, VarianteResponse::id,
                        productos::cambiarEstadoVariante).nombrando(VarianteResponse::nombre))
                .escritura(Roles.ADMINISTRADOR)
                .origen(OrigenLocal.de(() -> productos.listarVariantes(producto.id())))
                .id(VarianteResponse::id)
                .sustantivo("variante", "variantes")
                .vacio(Iconos.PRODUCTO, "Este producto aún no tiene variantes",
                        "Crea la primera con su nombre y precio (p. ej. Chico, Grande).",
                        escribe ? Boton.primario("Nueva variante", Iconos.MAS).alPulsar(this::nuevaVariante) : null)
                .alCargar(this::alCargarVariantes);
        if (conReceta) {
            t.accionContextual(AccionFila.<VarianteResponse>nueva("Receta", Iconos.RECETA)
                    .ejecutar(v -> irAReceta(v.id())));
        }
        return t;
    }

    private Node contenidoVariantes() {
        resumen.getStyleClass().addAll("texto-muted", "texto-pequeno");
        Region espacio = new Region();
        HBox.setHgrow(espacio, Priority.ALWAYS);
        HBox barra = new HBox(Tokens.ESPACIO_SM, resumen, espacio);
        barra.setAlignment(Pos.CENTER_LEFT);
        if (escribe) {
            barra.getChildren().add(Boton.secundario("Nueva variante", Iconos.MAS).alPulsar(this::nuevaVariante));
        }
        // Que la tabla mida sus filas (la mínima de TablaDatos deja hueco con 1 o 2 variantes).
        ((Region) tabla.nodo()).setMinHeight(Region.USE_PREF_SIZE);
        VBox v = new VBox(Tokens.ESPACIO_MD, barra, tabla.nodo());
        v.setPadding(new Insets(Tokens.ESPACIO_MD, 0, 0, 0));
        return v;
    }

    private void alCargarVariantes(List<VarianteResponse> datos) {
        variantes = datos == null ? List.of() : datos;
        resumen.setText(LogicaCatalogo.resumenVariantes(variantes, producto.tipoProducto()));
        tabVariantes.setText(LogicaCatalogo.tituloVariantes(variantes));
        if (conReceta) {
            tabReceta.setText(LogicaCatalogo.tituloReceta(variantes));
            reconstruirSelector();
        }
    }

    private void abrirVariante(VarianteResponse x) {
        boolean reventa = producto.tipoProducto() == TipoProducto.REVENTA;
        if (reventa && escribe) {
            Tareas.ejecutar(() -> insumos.listar(new InsumoFiltro(null, Estado.ACTIVO, false),
                            PageRequest.of(0, 1000, Sort.by("nombre"))).getContent().stream()
                            .map(i -> new InsumoResumenResponse(i.id(), i.nombre(),
                                    i.unidadBase() == null ? null : i.unidadBase().simbolo()))
                            .toList(),
                    lista -> formularioVariante(x, lista));
        } else {
            formularioVariante(x, x == null || x.insumoReventa() == null ? List.of() : List.of(x.insumoReventa()));
        }
    }

    private void formularioVariante(VarianteResponse x, List<InsumoResumenResponse> opciones) {
        boolean reventa = producto.tipoProducto() == TipoProducto.REVENTA;
        String titulo = x == null ? "Nueva variante" : escribe ? "Editar variante" : "Variante";
        ModalFormulario<VarianteCreateRequest, VarianteResponse> m =
                ModalFormulario.<VarianteCreateRequest, VarianteResponse>nuevo(titulo)
                        .subtitulo(producto.nombre())
                        .campo(CampoFormulario.texto("nombre", "Nombre").obligatorio().max(100)
                                        .placeholder("Chico, Grande, 500 ml…").valor(x, VarianteResponse::nombre),
                               CampoFormulario.moneda("precio", "Precio de venta").obligatorio()
                                       .validar(p -> p != null && p.signum() < 0 ? "El precio no puede ser negativo" : null)
                                       .valor(x, VarianteResponse::precio));
        if (reventa) {
            ComboBuscable<InsumoResumenResponse> combo = new ComboBuscable<InsumoResumenResponse>()
                    .texto(InsumoResumenResponse::nombre).subtexto(InsumoResumenResponse::simbolo)
                    .items(opciones).placeholder("Buscar insumo…");
            m.campo(CampoFormulario.combo("idInsumoReventa", "Insumo asociado", combo).obligatorio()
                    .ayuda("Insumo activo que se descuenta del inventario al vender esta variante.")
                    .valor(x, VarianteResponse::insumoReventa));
        }
        m.construir(v -> new VarianteCreateRequest(v.texto("nombre"), v.decimal("precio"),
                        reventa ? v.<InsumoResumenResponse>idDe("idInsumoReventa", InsumoResumenResponse::id) : null))
         .guardar(req -> x == null ? productos.crearVariante(producto.id(), req)
                 : productos.actualizarVariante(x.id(),
                         new VarianteUpdateRequest(req.nombre(), req.precio(), req.idInsumoReventa())))
         .guardarYCrearOtro(x == null, "Guardar y crear otra")
         .soloLectura(!escribe)
         .exito(r -> "Variante guardada: " + r.nombre())
         .alGuardar(r -> tabla.recargarYResaltarId(r.id()))
         .abrir();
    }

    // ---------------------------------------------------------------- receta

    private Node contenidoReceta() {
        Label etiqueta = new Label("Variante");
        etiqueta.getStyleClass().add("texto-etiqueta");
        HBox fila = new HBox(Tokens.ESPACIO_MD, etiqueta, zonaSelector);
        fila.setAlignment(Pos.CENTER_LEFT);
        cuerpoReceta.getChildren().setAll(fila);
        cuerpoReceta.setPadding(new Insets(Tokens.ESPACIO_MD, 0, 0, 0));
        return cuerpoReceta;
    }

    /**
     * Acción de fila "Receta": primero fija la variante (así, si el editor aún
     * no existe, se crea y carga directamente con ella, sin una carga previa
     * de otra variante) y luego cambia de pestaña.
     */
    private void irAReceta(Long idVariante) {
        elegirVariante(idVariante);
        pestanas.seleccionar(tabReceta);
    }

    private VarianteResponse buscar(Long id) {
        return variantes.stream().filter(v -> Objects.equals(v.id(), id)).findFirst().orElse(null);
    }

    /** Rehace el selector con las variantes actuales, conservando la elegida. */
    private void reconstruirSelector() {
        if (variantes.isEmpty()) {
            selector = null;
            idVarianteReceta = null;
            cuerpoReceta.getChildren().setAll(EstadoVacio.sinDatos(Iconos.RECETA, "Primero crea una variante",
                    "La receta se define por variante (p. ej. Chico y Grande llevan cantidades distintas).",
                    Boton.primario("Nueva variante", Iconos.MAS).alPulsar(this::nuevaVariante)));
            return;
        }
        if (cuerpoReceta.getChildren().size() == 1 && cuerpoReceta.getChildren().get(0) instanceof EstadoVacio) {
            contenidoReceta();
            if (editor != null) {
                cuerpoReceta.getChildren().add(editor.nodo());
            }
        }
        if (buscar(idVarianteReceta) == null) {
            idVarianteReceta = variantes.stream().filter(v -> !v.vendible()).findFirst()
                    .orElse(variantes.get(0)).id();
        }
        VarianteResponse actual = buscar(idVarianteReceta);
        if (LogicaCatalogo.usarSegmentado(variantes.size())) {
            selector = SegmentedControl.de(variantes, v -> v.nombre() + (v.vendible() ? "" : " · sin receta"));
        } else {
            ComboBuscable<VarianteResponse> combo = new ComboBuscable<VarianteResponse>()
                    .texto(VarianteResponse::nombre)
                    .subtexto(v -> v.vendible() ? "" : "Sin receta")
                    .items(variantes);
            ((Region) combo.nodo()).setPrefWidth(260);
            selector = combo;
        }
        ajustandoSelector = true;
        selector.setValor(actual);
        ajustandoSelector = false;
        selector.valorProperty().addListener((o, antes, nueva) -> {
            if (ajustandoSelector || nueva == null || Objects.equals(nueva.id(), idVarianteReceta)) {
                return;
            }
            Long nuevoId = nueva.id();
            ajustandoSelector = true;
            selector.setValor(antes);
            ajustandoSelector = false;
            elegirVariante(nuevoId);
        });
        zonaSelector.getChildren().setAll(selector.nodo());
        if (editor == null) {
            if (tabReceta.isSelected()) {
                asegurarEditor();
            }
            return;
        }
        if (editor.variante() != null && Objects.equals(editor.variante().id(), idVarianteReceta)) {
            return;
        }
        editor.cargar(actual);
    }

    /** Cambia la variante de la receta, preguntando si hay cambios sin guardar. */
    private void elegirVariante(Long id) {
        VarianteResponse v = buscar(id);
        if (v == null) {
            return;
        }
        if (editor == null) {
            idVarianteReceta = id;
            marcarSelector(v);
            return;
        }
        if (Objects.equals(id, idVarianteReceta) && editor.variante() != null) {
            return;
        }
        editor.confirmarSalida(() -> {
            idVarianteReceta = id;
            marcarSelector(v);
            editor.cargar(v);
        });
    }

    /** Desplaza la ficha lo justo para que el borde inferior de {@code nodo} se vea. */
    private void mostrarAbajo(Node nodo) {
        if (nodo.getScene() == null) {
            return;
        }
        double total = contenido.getLayoutBounds().getHeight();
        double visible = raiz.getViewportBounds().getHeight();
        if (total <= visible || visible <= 0) {
            return;
        }
        Bounds b = contenido.sceneToLocal(nodo.localToScene(nodo.getLayoutBounds()));
        double arriba = raiz.getVvalue() * (total - visible);
        double fondo = b.getMaxY() + Tokens.ESPACIO_MD;
        if (fondo > arriba + visible) {
            raiz.setVvalue(Math.min(1, (fondo - visible) / (total - visible)));
        }
    }

    private void marcarSelector(VarianteResponse v) {
        if (selector != null) {
            ajustandoSelector = true;
            selector.setValor(v);
            ajustandoSelector = false;
        }
    }

    /** Crea y carga el editor la primera vez que se abre la pestaña Receta. */
    private void asegurarEditor() {
        if (editor != null || variantes.isEmpty()) {
            return;
        }
        editor = new EditorReceta(recetas, insumos)
                .alGuardar(r -> tabla.recargarYResaltarId(r.idVariante()));
        cuerpoReceta.getChildren().add(editor.nodo());
        // Al aparecer cambios, que la barra "Cambios sin guardar" quede a la vista.
        editor.cambiosProperty().addListener((o, a, hay) -> {
            if (hay) {
                Platform.runLater(() -> mostrarAbajo(editor.nodo()));
            }
        });
        VarianteResponse v = buscar(idVarianteReceta);
        if (v != null) {
            editor.cargar(v);
        }
    }
}
