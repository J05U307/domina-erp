package com.domina.erp.ui.modulos.catalogo;

import com.domina.erp.catalogo.controller.RecetaController;
import com.domina.erp.catalogo.dto.InsumoResumenResponse;
import com.domina.erp.catalogo.dto.RecetaResponse;
import com.domina.erp.catalogo.dto.VarianteResponse;
import com.domina.erp.inventario.controller.InsumoController;
import com.domina.erp.inventario.dto.InsumoFiltro;
import com.domina.erp.inventario.dto.InsumoResponse;
import com.domina.erp.shared.enums.Estado;
import com.domina.erp.shared.exception.NegocioException;
import com.domina.erp.shared.exception.NoEncontradoException;
import com.domina.erp.shared.exception.ValidacionException;
import com.domina.erp.ui.componentes.basicos.Boton;
import com.domina.erp.ui.componentes.complejos.EditorLineas;
import com.domina.erp.ui.componentes.entradas.ComboBuscable;
import com.domina.erp.ui.componentes.estados.EstadoError;
import com.domina.erp.ui.componentes.estados.Esqueleto;
import com.domina.erp.ui.componentes.overlays.Confirmacion;
import com.domina.erp.ui.componentes.overlays.Toasts;
import com.domina.erp.ui.componentes.tabla.TipoAccion;
import com.domina.erp.ui.infra.Errores;
import com.domina.erp.ui.infra.Tarea;
import com.domina.erp.ui.infra.Tareas;
import com.domina.erp.ui.modulos.catalogo.LogicaCatalogo.LineaReceta;
import com.domina.erp.ui.tema.Iconos;
import com.domina.erp.ui.tema.Tokens;
import javafx.beans.property.ReadOnlyBooleanProperty;
import javafx.beans.property.ReadOnlyBooleanWrapper;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCodeCombination;
import javafx.scene.input.KeyCombination;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

/**
 * Editor de la receta de una variante PREPARADA (doc 12 · 09-4 tareas 3.7 y
 * 3.8; HU CAT-09, CAT-10). Lo usan la pestaña "Receta" de Productos y el
 * drawer de Recetas.
 *
 * <p>Arriba, un buscador de insumos activos agrega líneas (sin repetir: si
 * ya está, la resalta) y deja el foco en su cantidad. Cada línea: insumo,
 * cantidad editable con el símbolo de su unidad y papelera con "Deshacer".
 * <b>Desvíos del doc 06:</b> el insumo de una línea no se cambia con un combo
 * en la celda (al agregar, el foco iría al combo y no a la cantidad): se
 * quita y se agrega otro; y no hay columna "Unidad" aparte: el símbolo va
 * junto a la cantidad ("18 g"), donde se lee y se edita.</p>
 *
 * <p>"Guardar receta" se habilita solo con cambios; valida en local
 * (al menos un insumo, cantidades &gt; 0, insumos activos) y luego llama a
 * {@code recetaController.guardar}, que reemplaza todos los detalles.
 * Con cambios, la fila bajo la tabla se vuelve una barra de aviso
 * ("Cambios sin guardar" · Descartar · Guardar receta) y {@code Ctrl+S}
 * guarda desde cualquier parte del editor. Para salir (otra variante, otro
 * producto, cerrar) se usa {@link #confirmarSalida}, que ofrece
 * Guardar / Descartar / Seguir editando.</p>
 *
 * <pre>{@code
 * EditorReceta e = new EditorReceta(recetaController, insumoController)
 *     .alGuardar(r -> tablaVariantes.recargar());
 * e.cargar(variante);
 * contenedor.getChildren().add(e.nodo());
 * }</pre>
 */
public final class EditorReceta {

    private static final double ALTO_FILA = 46;
    private static final double ALTO_CABECERA = 40;
    private static final int FILAS_MAXIMAS = 8;
    private static final double ALTO_VACIO = 190;
    private static final KeyCombination GUARDAR = new KeyCodeCombination(KeyCode.S, KeyCombination.SHORTCUT_DOWN);

    private final RecetaController recetas;
    private final InsumoController insumos;
    private final ComboBuscable<InsumoResumenResponse> buscador = new ComboBuscable<InsumoResumenResponse>()
            .texto(InsumoResumenResponse::nombre)
            .subtexto(InsumoResumenResponse::simbolo)
            .placeholder("Agregar insumo… (escribe para buscar)");
    private final EditorLineas<LineaReceta> editor = new EditorLineas<>();
    private final Boton guardar = Boton.primario("Guardar receta", Iconos.GUARDAR);
    private final Boton descartar = Boton.secundario("Descartar", Iconos.DESHACER);
    private final Label estado = new Label();
    private final Node iconoAviso = Iconos.crear(Iconos.ALERTA, Tokens.ICONO_SM);
    private final HBox acciones;
    private final StackPane zona = new StackPane();
    private final VBox raiz;
    private final ReadOnlyBooleanWrapper cambios = new ReadOnlyBooleanWrapper(false);

    private VarianteResponse variante;
    private List<LineaReceta> originales = List.of();
    private Set<Long> activos;
    private Consumer<RecetaResponse> alGuardar = r -> { };
    private Tarea<?> carga;
    private Tarea<?> guardado;

    public EditorReceta(RecetaController recetas, InsumoController insumos) {
        this.recetas = recetas;
        this.insumos = insumos;
        editor.texto("Insumo", l -> l.insumo().nombre())
              .cantidadEditable("Cantidad", LineaReceta::cantidad, LineaReceta::conCantidad, LineaReceta::simbolo)
              .agregarCon(buscador, i -> new LineaReceta(i, null))
              .unico(LineaReceta::idInsumo)
              .vacio("Esta variante aún no tiene receta", "Agrega el primer insumo con el buscador de arriba.")
              .alCambiar(this::alCambiar);

        // La tabla mide sus líneas (la mínima de EditorLineas deja hueco con una o dos).
        editor.tabla().setMinHeight(Region.USE_PREF_SIZE);
        estado.getStyleClass().addAll("texto-muted", "texto-pequeno");
        guardar.alPulsar(this::guardar);
        descartar.alPulsar(this::descartar);
        Region espacio = new Region();
        HBox.setHgrow(espacio, Priority.ALWAYS);
        iconoAviso.getStyleClass().add("dm-alerta__icono");
        acciones = new HBox(Tokens.ESPACIO_SM, iconoAviso, estado, espacio, descartar, guardar);
        acciones.setAlignment(Pos.CENTER_LEFT);

        zona.getChildren().add(editor.nodo());
        raiz = new VBox(Tokens.ESPACIO_MD, zona, acciones);
        raiz.setFillWidth(true);
        // Ctrl+S guarda con el foco en cualquier parte del editor (también en una cantidad a medio escribir).
        raiz.addEventFilter(KeyEvent.KEY_PRESSED, e -> {
            if (GUARDAR.match(e)) {
                e.consume();
                guardar();
            }
        });
        actualizarEstado();
    }

    // ---------------------------------------------------------------- API

    /** Se llama (hilo de UI) tras cada guardado correcto. */
    public EditorReceta alGuardar(Consumer<RecetaResponse> oyente) {
        this.alGuardar = oyente == null ? r -> { } : oyente;
        return this;
    }

    /** Oculta la fila de botones propia (el drawer de Recetas los pone en su pie). */
    public EditorReceta sinAccionesPropias() {
        raiz.getChildren().remove(acciones);
        return this;
    }

    /** Carga los insumos activos y la receta de la variante (sin receta = lista vacía). */
    public void cargar(VarianteResponse v) {
        cancelar();
        this.variante = v;
        zona.getChildren().setAll(Esqueleto.lineas(4));
        guardar.setDisable(true);
        boolean conInsumos = activos != null;
        carga = Tareas.ejecutar(() -> new Carga(conInsumos ? null : insumosActivos(), recetaDe(v.id())),
                c -> {
                    if (c.insumos() != null) {
                        buscador.setItems(c.insumos());
                        activos = new HashSet<>();
                        c.insumos().forEach(i -> activos.add(i.id()));
                    }
                    mostrarLineas(LogicaCatalogo.lineasDe(c.receta()));
                    zona.getChildren().setAll(editor.nodo());
                },
                e -> zona.getChildren().setAll(new EstadoError(Tareas.desenvolver(e).getMessage(), () -> cargar(v))));
    }

    /** ¿Hay líneas distintas de las guardadas? */
    public boolean hayCambios() {
        return cambios.get();
    }

    public ReadOnlyBooleanProperty cambiosProperty() {
        return cambios.getReadOnlyProperty();
    }

    /**
     * Para salir de la receta (otra variante, otro producto, cerrar): ejecuta
     * {@code accion} directamente si no hay cambios; si los hay, pregunta
     * Guardar (guarda y, si sale bien, sigue) / Descartar / Seguir editando.
     */
    public void confirmarSalida(Runnable accion) {
        if (!hayCambios()) {
            accion.run();
            return;
        }
        String nombre = variante == null ? "la variante" : "«" + LogicaCatalogo.nombreCompleto(variante) + "»";
        Confirmacion.cambiosSinGuardar("¿Guardar los cambios de la receta?",
                "La receta de " + nombre + " tiene cambios sin guardar. Si no los guardas, se perderán.",
                this::guardar, accion);
    }

    /**
     * Ejecuta {@code accion} directamente si no hay cambios; si los hay,
     * pregunta antes "¿Descartar cambios de la receta?" (botón "Descartar").
     */
    public void confirmarDescarte(Runnable accion) {
        if (!hayCambios()) {
            accion.run();
            return;
        }
        Confirmacion.preguntar("¿Descartar cambios de la receta?",
                "Los cambios de la receta no se han guardado y se perderán.",
                "Descartar", TipoAccion.PELIGRO, "Seguir editando", accion, null);
    }

    /** Botón "Guardar receta" (para ponerlo en el pie de un drawer). */
    public Boton botonGuardar() {
        return guardar;
    }

    public VarianteResponse variante() {
        return variante;
    }

    public void cancelar() {
        if (carga != null) {
            carga.cancelar();
            carga = null;
        }
    }

    public Node nodo() {
        return raiz;
    }

    /** Enfoca el buscador de insumos (para agregar el primero). */
    public void enfocar() {
        buscador.enfocar();
    }

    // ---------------------------------------------------------------- interno

    private record Carga(List<InsumoResumenResponse> insumos, RecetaResponse receta) {
    }

    private List<InsumoResumenResponse> insumosActivos() {
        return insumos.listar(new InsumoFiltro(null, Estado.ACTIVO, false),
                        PageRequest.of(0, 1000, Sort.by("nombre")))
                .getContent().stream()
                .map(EditorReceta::resumen)
                .toList();
    }

    private static InsumoResumenResponse resumen(InsumoResponse i) {
        return new InsumoResumenResponse(i.id(), i.nombre(), i.unidadBase() == null ? null : i.unidadBase().simbolo());
    }

    private RecetaResponse recetaDe(Long idVariante) {
        try {
            return recetas.obtenerPorVariante(idVariante);
        } catch (NoEncontradoException sinReceta) {
            return null;
        }
    }

    private void mostrarLineas(List<LineaReceta> lineas) {
        originales = List.copyOf(lineas);
        editor.setLineas(lineas);
        editor.limpiarErrores();
        alCambiar();
    }

    private void alCambiar() {
        cambios.set(LogicaCatalogo.hayCambios(originales, editor.lineas()));
        int filas = Math.min(Math.max(editor.lineas().size(), 0), FILAS_MAXIMAS);
        editor.alto(filas == 0 ? ALTO_VACIO : ALTO_CABECERA + filas * ALTO_FILA + 2);
        actualizarEstado();
    }

    /** Si hay una cantidad a medio escribir, la confirma (quitándole el foco) antes de guardar. */
    private void confirmarEdicionEnCurso() {
        if (editor.tabla().getEditingCell() != null) {
            editor.tabla().requestFocus();
        }
    }

    private void actualizarEstado() {
        boolean hay = cambios.get();
        boolean ocupado = guardado != null;
        guardar.setDisable(!hay || ocupado);
        descartar.setVisible(hay);
        descartar.setManaged(hay);
        iconoAviso.setVisible(hay);
        iconoAviso.setManaged(hay);
        // Con cambios, la fila es una barra de aviso bien visible (estilo de Alerta advertencia).
        acciones.getStyleClass().removeAll("dm-alerta", "dm-alerta--advertencia");
        if (hay) {
            acciones.getStyleClass().addAll("dm-alerta", "dm-alerta--advertencia");
        }
        estado.getStyleClass().removeAll("texto-muted", "texto-pequeno", "dm-alerta__texto");
        estado.getStyleClass().addAll(hay ? List.of("dm-alerta__texto") : List.of("texto-muted", "texto-pequeno"));
        if (hay) {
            estado.setText("Cambios sin guardar · Ctrl+S para guardar");
        } else if (originales.isEmpty()) {
            estado.setText("Sin receta: la variante no se puede vender todavía.");
        } else {
            estado.setText("Receta guardada · la variante está lista para venderse.");
        }
    }

    private void descartar() {
        confirmarDescarte(() -> mostrarLineas(originales));
    }

    /** Guarda si hay cambios (lo mismo que "Guardar receta" o {@code Ctrl+S}). */
    public void guardar() {
        guardar(null);
    }

    /**
     * Guarda y, solo si sale bien, ejecuta {@code despues} (tras
     * {@link #alGuardar}). Si la validación falla, muestra los errores y no
     * ejecuta nada. Sin cambios, ejecuta {@code despues} directamente.
     */
    public void guardar(Runnable despues) {
        confirmarEdicionEnCurso();
        if (variante == null || guardado != null) {
            return;
        }
        if (!hayCambios()) {
            if (despues != null) {
                despues.run();
            }
            return;
        }
        List<LineaReceta> lineas = editor.lineas();
        if (lineas.isEmpty()) {
            editor.mostrarErrores(new ValidacionException("La receta debe tener al menos un insumo."));
            return;
        }
        Set<Long> act = activos;
        if (!editor.validar(l -> LogicaCatalogo.validarLinea(l, act))) {
            return;
        }
        VarianteResponse v = variante;
        Tarea<RecetaResponse> t = Tareas.ejecutar(() -> recetas.guardar(v.id(), LogicaCatalogo.request(lineas)),
                r -> {
                    guardado = null;
                    mostrarLineas(LogicaCatalogo.lineasDe(r));
                    Toasts.exito("Receta guardada: " + LogicaCatalogo.nombreCompleto(v));
                    alGuardar.accept(r);
                    if (despues != null) {
                        despues.run();
                    }
                },
                e -> {
                    guardado = null;
                    actualizarEstado();
                    Throwable real = Tareas.desenvolver(e);
                    if (real instanceof NegocioException n) {
                        editor.mostrarErrores(n);
                    } else {
                        Errores.mostrar(real);
                    }
                });
        guardado = t;
        guardar.vincularCarga(t.enCursoProperty());
        actualizarEstado();
    }
}
