package com.domina.erp.ui.componentes.tabla;

import com.domina.erp.shared.dto.EstadoRequest;
import com.domina.erp.shared.enums.Estado;
import com.domina.erp.ui.componentes.overlays.Confirmacion;
import com.domina.erp.ui.componentes.overlays.Toasts;
import com.domina.erp.ui.infra.Tareas;
import com.domina.erp.ui.tema.Iconos;
import javafx.scene.input.KeyCode;
import org.kordamp.ikonli.Ikon;

import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * Acción sobre una fila (o tarjeta), definida una sola vez. La tabla genera a
 * partir de ella el botón de ícono, el ítem del menú "⋯", el menú contextual
 * y el atajo de teclado.
 *
 * <pre>{@code
 * AccionFila.<InsumoResponse>nueva("Kardex", Iconos.KARDEX)
 *     .roles(Roles.ALMACEN)
 *     .habilitadaSi(i -> i.estado() == Estado.ACTIVO)
 *     .ejecutar(i -> navegador.ir(PaginaMenu.MOVIMIENTOS, i.id()));
 * AccionFila.editar(this::abrirFormulario);
 * AccionFila.cambiarEstado(CategoriaResponse::estado, (c, e) -> ctrl.cambiarEstado(c.id(), new EstadoRequest(e)))
 *     .nombrando(CategoriaResponse::nombre);
 * }</pre>
 */
public final class AccionFila<T> {

    private Function<T, String> texto;
    private Function<T, Ikon> icono;
    private TipoAccion tipo = TipoAccion.NORMAL;
    private String[] roles = new String[0];
    private Predicate<T> visibleSi = t -> true;
    private Predicate<T> habilitadaSi = t -> true;
    private Function<T, Confirmacion.Pregunta> confirmacion;
    private BiConsumer<T, ContextoAccion<T>> ejecutar = (t, c) -> { };
    private boolean requiereEscritura;
    private AccionFila<T> versionLectura;
    private KeyCode atajo;
    private Function<T, String> nombre = t -> "";

    private AccionFila() {
    }

    public static <T> AccionFila<T> nueva(String texto, Ikon icono) {
        AccionFila<T> a = new AccionFila<>();
        a.texto = t -> texto;
        a.icono = t -> icono;
        return a;
    }

    /** "Editar"; si la pantalla es de solo lectura para el rol, se convierte en "Ver". */
    public static <T> AccionFila<T> editar(Consumer<T> abrir) {
        AccionFila<T> a = AccionFila.<T>nueva("Editar", Iconos.EDITAR).ejecutar(abrir);
        a.requiereEscritura = true;
        a.versionLectura = AccionFila.<T>nueva("Ver", Iconos.OJO).ejecutar(abrir);
        return a;
    }

    public static <T> AccionFila<T> ver(Consumer<T> abrir) {
        return AccionFila.<T>nueva("Ver", Iconos.OJO).ejecutar(abrir);
    }

    /**
     * "Activar"/"Desactivar" según la fila. Se ejecuta al instante en segundo
     * plano y el toast ofrece "Deshacer". Atajo: Supr.
     */
    public static <T> AccionFila<T> cambiarEstado(Function<T, Estado> getter, BiFunction<T, Estado, ?> cambiar) {
        AccionFila<T> a = new AccionFila<>();
        a.texto = t -> getter.apply(t) == Estado.ACTIVO ? "Desactivar" : "Activar";
        a.icono = t -> getter.apply(t) == Estado.ACTIVO ? Iconos.DESACTIVAR : Iconos.ACTIVAR;
        a.requiereEscritura = true;
        a.atajo = KeyCode.DELETE;
        a.ejecutar = (item, ctx) -> {
            Estado anterior = getter.apply(item);
            Estado nuevo = anterior == Estado.ACTIVO ? Estado.INACTIVO : Estado.ACTIVO;
            String quien = a.nombre.apply(item);
            Tareas.ejecutar(() -> cambiar.apply(item, nuevo), r -> {
                ctx.recargarYResaltar(item);
                String msg = (nuevo == Estado.ACTIVO ? "Activado" : "Desactivado")
                        + (quien == null || quien.isBlank() ? "" : ": " + quien);
                Toasts.exito(msg).accion("Deshacer", () ->
                        Tareas.ejecutar(() -> cambiar.apply(item, anterior), r2 -> {
                            ctx.recargarYResaltar(item);
                            Toasts.info("Cambio deshecho");
                        }));
            });
        };
        return a;
    }

    /** Atajo para Controllers con firma {@code cambiarEstado(id, EstadoRequest)}. */
    public static <T> AccionFila<T> cambiarEstadoPorId(Function<T, Estado> getter, Function<T, Long> id,
                                                       BiFunction<Long, EstadoRequest, ?> cambiar) {
        return cambiarEstado(getter, (t, e) -> cambiar.apply(id.apply(t), new EstadoRequest(e)));
    }

    // ===== Configuración =====

    public AccionFila<T> ejecutar(Consumer<T> accion) {
        this.ejecutar = (t, c) -> accion.accept(t);
        return this;
    }

    public AccionFila<T> ejecutarCon(BiConsumer<T, ContextoAccion<T>> accion) {
        this.ejecutar = accion;
        return this;
    }

    public AccionFila<T> roles(String... rolesPermitidos) {
        this.roles = rolesPermitidos;
        return this;
    }

    public AccionFila<T> visibleSi(Predicate<T> condicion) {
        this.visibleSi = condicion;
        return this;
    }

    public AccionFila<T> habilitadaSi(Predicate<T> condicion) {
        this.habilitadaSi = condicion;
        return this;
    }

    public AccionFila<T> tipo(TipoAccion tipoAccion) {
        this.tipo = tipoAccion;
        return this;
    }

    /** Texto e ícono que dependen de la fila (p. ej. "Editar" un borrador y "Ver" una confirmada). */
    public AccionFila<T> segunFila(Function<T, String> textoFn, Function<T, Ikon> iconoFn) {
        this.texto = textoFn;
        this.icono = iconoFn;
        return this;
    }

    /** Pide confirmación antes de ejecutar (acciones críticas). */
    public AccionFila<T> confirmar(Function<T, Confirmacion.Pregunta> pregunta) {
        this.confirmacion = pregunta;
        return this;
    }

    /** Solo se muestra si la pantalla permite escribir al rol actual. */
    public AccionFila<T> requiereEscritura() {
        this.requiereEscritura = true;
        return this;
    }

    public AccionFila<T> atajo(KeyCode tecla) {
        this.atajo = tecla;
        return this;
    }

    /** Nombre del registro para los mensajes ("Desactivado: Bebidas"). */
    public AccionFila<T> nombrando(Function<T, String> fn) {
        this.nombre = fn;
        if (versionLectura != null) {
            versionLectura.nombre = fn;
        }
        return this;
    }

    // ===== Resolución =====

    /** La acción a usar según el permiso de escritura ({@code null} si se oculta). */
    public AccionFila<T> resolver(boolean puedeEscribir) {
        if (requiereEscritura && !puedeEscribir) {
            return versionLectura;
        }
        return this;
    }

    public boolean visiblePara(T item) {
        return visibleSi.test(item);
    }

    public boolean habilitadaPara(T item) {
        return habilitadaSi.test(item);
    }

    public String[] roles() {
        return roles;
    }

    public String texto(T item) {
        return texto.apply(item);
    }

    public Ikon icono(T item) {
        return icono.apply(item);
    }

    public TipoAccion tipo() {
        return tipo;
    }

    public KeyCode atajo() {
        return atajo;
    }

    /** Ejecuta la acción (con confirmación si se configuró). */
    public void ejecutar(T item, ContextoAccion<T> contexto) {
        if (!habilitadaPara(item)) {
            return;
        }
        if (confirmacion != null) {
            Confirmacion.Pregunta p = confirmacion.apply(item);
            Confirmacion.preguntar(p.titulo(), p.mensaje(), p.textoBoton(), tipo, () -> ejecutar.accept(item, contexto));
        } else {
            ejecutar.accept(item, contexto);
        }
    }
}
