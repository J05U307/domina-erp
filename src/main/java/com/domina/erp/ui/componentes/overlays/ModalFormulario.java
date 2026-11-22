package com.domina.erp.ui.componentes.overlays;

import com.domina.erp.shared.exception.NegocioException;
import com.domina.erp.ui.componentes.basicos.Boton;
import com.domina.erp.ui.componentes.bloques.CampoFormulario;
import com.domina.erp.ui.componentes.bloques.Formulario;
import com.domina.erp.ui.componentes.bloques.Valores;
import com.domina.erp.ui.componentes.tabla.TipoAccion;
import com.domina.erp.ui.infra.Errores;
import com.domina.erp.ui.infra.Tarea;
import com.domina.erp.ui.infra.Tareas;
import com.domina.erp.ui.tema.Tokens;
import javafx.scene.Node;
import javafx.scene.control.TextArea;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.VBox;

import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Formulario completo en un {@link Modal} (o {@link Drawer}) con el flujo de
 * guardado estándar: validar, construir el request, guardar en segundo plano
 * (botón en carga y formulario deshabilitado), y según el resultado cerrar,
 * "crear otro" o mostrar los errores del backend.
 *
 * <p>Desviación del plan: lleva dos tipos, {@code Q} (request) y {@code R}
 * (respuesta), para que {@code construir} y {@code guardar} queden tipados.</p>
 *
 * <pre>{@code
 * ModalFormulario.<CategoriaRequest, CategoriaResponse>nuevo("Nueva categoría")
 *     .campo(nombre, descripcion).columnas(1)
 *     .construir(v -> new CategoriaRequest(v.texto("nombre"), v.textoONulo("descripcion")))
 *     .guardar(categoriaController::crear)
 *     .alGuardar(r -> recargar())
 *     .abrir();
 * }</pre>
 *
 * Enter guarda (en un {@code TextArea}: Ctrl+Enter). Cerrar con cambios pide
 * confirmar "¿Descartar cambios?".
 *
 * <p>Para pantallas con rol de solo lectura, {@link #soloLectura(boolean)}
 * muestra el mismo formulario deshabilitado y con un único botón "Cerrar"
 * (la acción "Ver" de {@code AccionFila.editar} abre el mismo método).
 * {@link #exito(Function)} da el texto del toast de cada guardado (también
 * con "Guardar y crear otro"), para no repetir toasts en {@code alGuardar}.</p>
 */
public final class ModalFormulario<Q, R> {

    private final String titulo;
    private final Formulario formulario = Formulario.nuevo();
    private String subtitulo;
    private Function<Valores, Q> constructor;
    private Function<Q, R> guardador;
    private Consumer<R> alGuardar;
    private boolean crearOtro;
    private String textoCrearOtro = "Guardar y crear otro";
    private boolean soloLectura;
    private Function<R, String> exito;
    private boolean enDrawer;
    private Node nodoExtra;
    private String textoGuardar = "Guardar";
    private int columnas = 1;
    private Double ancho;

    private OverlayBase<?> overlay;
    private boolean guardando;

    private ModalFormulario(String titulo) {
        this.titulo = titulo;
    }

    public static <Q, R> ModalFormulario<Q, R> nuevo(String titulo) {
        return new ModalFormulario<>(titulo);
    }

    public ModalFormulario<Q, R> subtitulo(String texto) {
        this.subtitulo = texto;
        return this;
    }

    public ModalFormulario<Q, R> campo(CampoFormulario<?>... campos) {
        formulario.agregar(campos);
        return this;
    }

    /** 1 o 2 columnas; con 2 el modal es más ancho. */
    public ModalFormulario<Q, R> columnas(int cantidad) {
        this.columnas = cantidad;
        formulario.columnas(cantidad);
        return this;
    }

    public ModalFormulario<Q, R> ancho(double valor) {
        this.ancho = valor;
        return this;
    }

    /** Convierte los valores del formulario en el request. */
    public ModalFormulario<Q, R> construir(Function<Valores, Q> constructor) {
        this.constructor = constructor;
        return this;
    }

    /** Llamada al Controller; corre en segundo plano. */
    public ModalFormulario<Q, R> guardar(Function<Q, R> guardador) {
        this.guardador = guardador;
        return this;
    }

    /** Muestra además el botón "Guardar y crear otro". */
    public ModalFormulario<Q, R> guardarYCrearOtro(boolean valor) {
        this.crearOtro = valor;
        return this;
    }

    /** Como {@link #guardarYCrearOtro(boolean)} con otro texto (concordancia: "Guardar y crear otra"). */
    public ModalFormulario<Q, R> guardarYCrearOtro(boolean valor, String texto) {
        this.crearOtro = valor;
        this.textoCrearOtro = texto;
        return this;
    }

    /** Formulario deshabilitado, sin guardar: solo "Cerrar" (Esc). */
    public ModalFormulario<Q, R> soloLectura(boolean valor) {
        this.soloLectura = valor;
        return this;
    }

    /** Toast de éxito tras cada guardado, con el texto que devuelve {@code mensaje}. */
    public ModalFormulario<Q, R> exito(Function<R, String> mensaje) {
        this.exito = mensaje;
        return this;
    }

    /** Se llama (en el hilo de UI) con la respuesta de cada guardado exitoso. */
    public ModalFormulario<Q, R> alGuardar(Consumer<R> accion) {
        this.alGuardar = accion;
        return this;
    }

    /** Traduce el campo del backend a la clave del formulario (ver {@link Formulario#alias}). */
    public ModalFormulario<Q, R> alias(String campoBackend, String clave) {
        formulario.alias(campoBackend, clave);
        return this;
    }

    /** Contenido adicional bajo el formulario (texto informativo, vista previa). */
    public ModalFormulario<Q, R> nodoExtra(Node nodo) {
        this.nodoExtra = nodo;
        return this;
    }

    public ModalFormulario<Q, R> enDrawer() {
        this.enDrawer = true;
        return this;
    }

    public ModalFormulario<Q, R> textoGuardar(String texto) {
        this.textoGuardar = texto;
        return this;
    }

    /** El formulario subyacente (para enlazar campos dependientes antes de abrir). */
    public Formulario formulario() {
        return formulario;
    }

    public void cerrar() {
        if (overlay != null) {
            overlay.cerrar();
        }
    }

    public ModalFormulario<Q, R> abrir() {
        if (constructor == null || guardador == null) {
            throw new IllegalStateException("ModalFormulario requiere construir(...) y guardar(...)");
        }
        formulario.tomarInstantanea();

        VBox cuerpo = new VBox(Tokens.ESPACIO_LG, formulario.nodo());
        if (nodoExtra != null) {
            cuerpo.getChildren().add(nodoExtra);
        }

        Boton cancelar = soloLectura ? Boton.secundario("Cerrar") : Boton.fantasma("Cancelar");
        Boton otro = crearOtro && !soloLectura ? Boton.secundario(textoCrearOtro) : null;
        Boton guardar = Boton.primario(textoGuardar);
        Node[] pie = soloLectura ? new Node[]{cancelar}
                : otro == null ? new Node[]{cancelar, guardar} : new Node[]{cancelar, otro, guardar};
        formulario.deshabilitar(soloLectura);

        double anchoModal = ancho != null ? ancho
                : (columnas >= 2 ? Tokens.ANCHO_MODAL_LG : Tokens.ANCHO_MODAL_MD);
        if (enDrawer) {
            overlay = Drawer.nuevo(titulo);
        } else {
            overlay = Modal.nuevo(titulo);
            overlay.ancho(anchoModal);
        }
        overlay.subtitulo(subtitulo);
        overlay.contenido(cuerpo);
        overlay.pie(pie);
        overlay.focoInicial(soloLectura ? cancelar::requestFocus : formulario::enfocarPrimero);
        overlay.antesDeCerrar(this::pedirCierre);

        cancelar.setOnAction(e -> overlay.solicitarCierre());
        guardar.setOnAction(e -> guardar(guardar, false));
        if (otro != null) {
            otro.setOnAction(e -> guardar(otro, true));
        }

        // Ctrl+Enter siempre guarda; Enter guarda salvo en un TextArea.
        cuerpo.addEventFilter(KeyEvent.KEY_PRESSED, e -> {
            if (e.getCode() == KeyCode.ENTER && e.isShortcutDown()) {
                e.consume();
                guardar(guardar, false);
            }
        });
        cuerpo.addEventHandler(KeyEvent.KEY_PRESSED, e -> {
            if (e.getCode() == KeyCode.ENTER && !e.isConsumed() && !e.isShortcutDown()
                    && !e.isShiftDown() && !enAreaTexto(cuerpo)) {
                e.consume();
                guardar(guardar, false);
            }
        });
        overlay.abrir();
        return this;
    }

    private static boolean enAreaTexto(Node cuerpo) {
        if (cuerpo.getScene() == null) {
            return false;
        }
        for (Node n = cuerpo.getScene().getFocusOwner(); n != null && n != cuerpo; n = n.getParent()) {
            if (n instanceof TextArea) {
                return true;
            }
        }
        return false;
    }

    // ----------------------------------------------------------- cierre

    /** Esc, X, Cancelar: pregunta si hay cambios sin guardar. */
    private void pedirCierre(Runnable cerrarDeVerdad) {
        if (guardando) {
            return;
        }
        if (!formulario.hayCambios()) {
            cerrarDeVerdad.run();
            return;
        }
        Confirmacion.preguntar("¿Descartar cambios?",
                "Los cambios que hiciste no se han guardado y se perderán.",
                "Descartar", TipoAccion.PELIGRO, "Seguir editando", cerrarDeVerdad, null);
    }

    // ---------------------------------------------------------- guardado

    private void guardar(Boton boton, boolean crearOtroDespues) {
        if (soloLectura || guardando || !formulario.validar()) {
            return;
        }
        Q request;
        try {
            request = constructor.apply(formulario.valores());
        } catch (RuntimeException ex) {
            Errores.mostrar(ex);
            return;
        }
        guardando = true;
        formulario.limpiarErrores();
        formulario.deshabilitar(true);
        Tarea<R> tarea = Tareas.ejecutar(() -> guardador.apply(request), respuesta -> {
            guardando = false;
            formulario.deshabilitar(false);
            if (alGuardar != null) {
                alGuardar.accept(respuesta);
            }
            if (exito != null) {
                Toasts.exito(exito.apply(respuesta));
            } else if (crearOtroDespues) {
                Toasts.exito("Guardado. Puedes crear otro.");
            }
            if (crearOtroDespues) {
                formulario.limpiar();
                formulario.tomarInstantanea();
                formulario.enfocarPrimero();
            } else {
                overlay.cerrar();
            }
        }, error -> {
            guardando = false;
            formulario.deshabilitar(false);
            Throwable real = Tareas.desenvolver(error);
            if (real instanceof NegocioException negocio) {
                formulario.mostrarErrores(negocio);
            } else {
                Errores.mostrar(real);
            }
        });
        boton.vincularCarga(tarea.enCursoProperty());
    }
}
