package com.domina.erp.ui.plantillas;

import com.domina.erp.shared.exception.NegocioException;
import com.domina.erp.ui.componentes.basicos.Boton;
import com.domina.erp.ui.componentes.bloques.CampoFormulario;
import com.domina.erp.ui.componentes.bloques.EncabezadoPagina;
import com.domina.erp.ui.componentes.bloques.Formulario;
import com.domina.erp.ui.componentes.bloques.Seccion;
import com.domina.erp.ui.componentes.bloques.Tarjeta;
import com.domina.erp.ui.componentes.bloques.Valores;
import com.domina.erp.ui.componentes.overlays.Confirmacion;
import com.domina.erp.ui.componentes.overlays.Toasts;
import com.domina.erp.ui.componentes.tabla.TipoAccion;
import com.domina.erp.ui.infra.Atajos;
import com.domina.erp.ui.infra.Errores;
import com.domina.erp.ui.infra.Tarea;
import com.domina.erp.ui.infra.Tareas;
import com.domina.erp.ui.tema.Tokens;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import org.kordamp.ikonli.Ikon;

/**
 * Formulario guiado de una sola acción (mermas y ajustes, apertura de caja):
 * encabezado + columna izquierda ({@link Formulario} + botón de acción) +
 * columna derecha con la tarjeta "Vista previa" (se recalcula cada vez que
 * cambia un valor) + zona inferior opcional (p. ej. una tabla de solo lectura).
 *
 * <p>Flujo de la acción (botón o {@code Ctrl+Enter}): validar → confirmar
 * (si {@link #confirmacion} devuelve una pregunta) → {@link #ejecutar} en
 * segundo plano con el botón en carga → {@link #alTerminar}. Los errores de
 * negocio se pintan en los campos ({@code Formulario.mostrarErrores}).
 * {@link #tieneCambiosSinGuardar()} avisa si el formulario cambió.</p>
 *
 * <pre>{@code
 * public class PantallaMermas extends PantallaOperacion<MovimientoResponse> {
 *     public PaginaMenu pagina() { return PaginaMenu.MERMAS_AJUSTES; }
 *     protected void campos(Formulario f) { f.agregar(insumo, tipo, cantidad, motivo); }
 *     protected String textoAccion() { return "Registrar"; }
 *     protected Node vistaPrevia(Valores v) { return resumenStock(v); }
 *     protected MovimientoResponse ejecutar(Valores v) { return ctrl.registrar(aRequest(v)); }
 * }
 * }</pre>
 *
 * @param <R> resultado de la acción
 */
public abstract class PantallaOperacion<R> extends PantallaBase {

    private EncabezadoPagina encabezado;
    private Formulario formulario;
    private Boton botonAccion;
    private final StackPane contenidoPrevia = new StackPane();
    private boolean ejecutando;

    /** Agrega los campos al formulario. */
    protected abstract void campos(Formulario f);

    /** Texto del botón principal ("Registrar", "Abrir caja"). */
    protected abstract String textoAccion();

    /** La operación, en segundo plano (llamada al Controller). */
    protected abstract R ejecutar(Valores valores) throws Exception;

    /** Tras ejecutar bien. Por defecto: toast de éxito y {@link #reiniciar()}. */
    protected void alTerminar(R resultado) {
        Toasts.exito("Operación registrada");
        reiniciar();
    }

    /** Pregunta antes de ejecutar ({@code null} = no preguntar). */
    protected Confirmacion.Pregunta confirmacion(Valores valores) {
        return null;
    }

    /** Contenido de la vista previa para estos valores ({@code null} = texto de ayuda). */
    protected Node vistaPrevia(Valores valores) {
        return null;
    }

    /** Título de la tarjeta derecha; {@code null} = sin columna derecha. */
    protected String tituloVistaPrevia() {
        return "Vista previa";
    }

    /** Zona bajo las columnas ({@code null} = nada). */
    protected Node zonaInferior() {
        return null;
    }

    /** Título de la zona inferior ({@code null} = sin título). */
    protected String tituloZonaInferior() {
        return null;
    }

    protected String subtitulo() {
        return null;
    }

    protected Ikon icono() {
        return null;
    }

    protected int columnasFormulario() {
        return 1;
    }

    @Override
    protected Node construir() {
        encabezado = Piezas.encabezado(titulo(), subtitulo(), icono());
        formulario = Formulario.nuevo().columnas(columnasFormulario());
        campos(formulario);
        botonAccion = Boton.primario(textoAccion()).atajo("Ctrl+Enter").alPulsar(this::accionar);
        HBox pie = new HBox(Tokens.ESPACIO_SM, botonAccion);
        pie.setAlignment(Pos.CENTER_RIGHT);
        Tarjeta izquierda = new Tarjeta(formulario.nodo(), pie);
        izquierda.getStyleClass().add("dm-operacion__formulario");
        izquierda.setSpacing(Tokens.ESPACIO_LG);
        HBox.setHgrow(izquierda, Priority.ALWAYS);

        HBox columnas = new HBox(Tokens.ESPACIO_XL, izquierda);
        columnas.getStyleClass().add("dm-operacion__columnas");
        columnas.setAlignment(Pos.TOP_LEFT);
        columnas.setFillHeight(false);   // cada tarjeta mide su contenido
        String tituloPrevia = tituloVistaPrevia();
        if (tituloPrevia != null) {
            Label lbl = new Label(tituloPrevia);
            lbl.getStyleClass().addAll("texto-subtitulo", "dm-operacion__titulo-previa");
            contenidoPrevia.setAlignment(Pos.TOP_LEFT);
            Tarjeta derecha = new Tarjeta(lbl, contenidoPrevia);
            derecha.getStyleClass().add("dm-operacion__vista-previa");
            columnas.getChildren().add(derecha);
            for (CampoFormulario<?> c : formulario.campos()) {
                c.entrada().valorProperty().addListener((o, a, b) -> actualizarVistaPrevia());
            }
        }

        VBox raiz = Piezas.raiz(encabezado, columnas);
        Node inferior = zonaInferior();
        if (inferior != null) {
            inferior.getStyleClass().add("dm-operacion__inferior");
            String t = tituloZonaInferior();
            raiz.getChildren().add(t == null ? inferior : new Seccion(t, inferior));
        }
        formulario.tomarInstantanea();
        actualizarVistaPrevia();
        return Piezas.raizConScroll(raiz);
    }

    @Override
    public void alMostrar() {
        super.alMostrar();
        formulario.enfocarPrimero();
    }

    @Override
    public boolean tieneCambiosSinGuardar() {
        return formulario != null && formulario.hayCambios();
    }

    @Override
    protected void atajosExtra(Atajos registro) {
        registro.registrar(Atajos.ctrl(KeyCode.ENTER), this::accionar);
    }

    // ===== Para subclases =====

    /** Recalcula la vista previa (p. ej. cuando llega un dato cargado aparte). */
    protected final void actualizarVistaPrevia() {
        if (formulario == null || tituloVistaPrevia() == null) {
            return;
        }
        Node n = vistaPrevia(formulario.valores());
        if (n == null) {
            Label ayuda = new Label("Completa el formulario para ver el resultado.");
            ayuda.getStyleClass().addAll("texto-muted");
            ayuda.setWrapText(true);
            n = ayuda;
        }
        contenidoPrevia.getChildren().setAll(n);
    }

    /** Vuelve el formulario a sus valores iniciales y enfoca el primer campo. */
    protected final void reiniciar() {
        formulario.limpiar();
        formulario.enfocarPrimero();
        actualizarVistaPrevia();
    }

    /** Ejecuta la acción como si se pulsara el botón. */
    protected final void accionar() {
        if (ejecutando || !formulario.validar()) {
            return;
        }
        Valores v = formulario.valores();
        Confirmacion.Pregunta p = confirmacion(v);
        if (p == null) {
            lanzar(v);
        } else {
            Confirmacion.preguntar(p.titulo(), p.mensaje(), p.textoBoton(), TipoAccion.NORMAL, () -> lanzar(v));
        }
    }

    protected final Formulario formulario() {
        return formulario;
    }

    protected final EncabezadoPagina encabezado() {
        return encabezado;
    }

    protected final Boton botonAccion() {
        return botonAccion;
    }

    private void lanzar(Valores v) {
        ejecutando = true;
        formulario.limpiarErrores();
        formulario.deshabilitar(true);
        Tarea<R> t = tarea(Tareas.ejecutar(() -> ejecutar(v), r -> {
            ejecutando = false;
            formulario.deshabilitar(false);
            alTerminar(r);
        }, error -> {
            ejecutando = false;
            formulario.deshabilitar(false);
            Throwable real = Tareas.desenvolver(error);
            if (real instanceof NegocioException negocio) {
                formulario.mostrarErrores(negocio);
            } else {
                Errores.mostrar(real);
            }
        }));
        botonAccion.vincularCarga(t.enCursoProperty());
        t.enCursoProperty().addListener((o, a, enCurso) -> {
            if (!enCurso && ejecutando) {   // cancelada al salir de la página
                ejecutando = false;
                formulario.deshabilitar(false);
            }
        });
    }
}
