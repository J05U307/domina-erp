package com.domina.erp.ui.plantillas;

import com.domina.erp.ui.app.RaizApp;
import com.domina.erp.ui.componentes.basicos.Boton;
import com.domina.erp.ui.componentes.bloques.EncabezadoPagina;
import com.domina.erp.ui.shell.PaginaMenu;
import com.domina.erp.ui.infra.Atajos;
import com.domina.erp.ui.infra.Permisos;
import com.domina.erp.ui.infra.Tarea;
import com.domina.erp.ui.shell.PantallaModulo;
import com.domina.erp.ui.tema.Iconos;
import com.domina.erp.ui.tema.Movimiento;
import javafx.beans.value.ChangeListener;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.input.KeyCode;

/**
 * Base de todas las plantillas: ciclo de vida, tareas y atajos de página.
 *
 * <ul>
 *   <li>{@link #vista()} construye la página una sola vez ({@link #construir()})
 *       y le pone la clase CSS {@code dm-pagina}.</li>
 *   <li>{@link #tarea(Tarea)} y {@link #cancelarAlOcultar(Runnable)} registran
 *       lo que {@link #alOcultar()} debe cancelar.</li>
 *   <li>{@link #alMostrar()}: refresca permisos ({@link #refrescarPermisos()}),
 *       refresca datos ({@link #refrescar()}; no la primera vez, porque los
 *       componentes ya cargan al conectarse), aplica {@code Movimiento.entrar} y
 *       registra los atajos: {@code Ctrl+N} → {@link #nuevo()}, {@code Ctrl+F} →
 *       {@link #buscar()}, {@code F5} → {@link #refrescar()}, {@code Alt+RePág/AvPág} →
 *       {@link #paginaAnterior()}/{@link #paginaSiguiente()}, más
 *       {@link #atajosExtra(Atajos)}.</li>
 *   <li>{@link #alOcultar()}: cancela tareas y quita los atajos.</li>
 * </ul>
 *
 * Las subclases que sobrescriban {@code alMostrar}/{@code alOcultar} deben
 * llamar a {@code super}.
 *
 * <pre>{@code
 * public class PantallaSimple extends PantallaBase {
 *     public PaginaMenu pagina() { return PaginaMenu.REPORTE_VENTAS; }
 *     protected Node construir() { return new Label("Hola"); }
 *     protected void refrescar() { tarea(Tareas.ejecutar(ctrl::datos, this::pintar)); }
 * }
 * }</pre>
 */
public abstract class PantallaBase implements PantallaModulo {

    private final Cancelables cancelables = new Cancelables();
    private Node vista;
    private boolean mostradaAntes;
    private boolean visible;
    private Atajos atajos;
    private ChangeListener<Scene> esperaEscena;

    private Runnable accionNuevo;
    private Boton botonNuevo;
    private String[] rolesNuevo = new String[0];

    @Override
    public final Node vista() {
        if (vista == null) {
            vista = construir();
            vista.getStyleClass().add("dm-pagina");
        }
        return vista;
    }

    /** Arma la página (se llama una sola vez, en el hilo de UI). */
    protected abstract Node construir();

    /** Título por defecto: el de la página del menú. */
    protected String titulo() {
        PaginaMenu p = pagina();
        return p == null ? "" : p.titulo();
    }

    @Override
    public void alMostrar() {
        Node v = vista();
        visible = true;
        refrescarPermisos();
        if (mostradaAntes) {
            refrescar();
        }
        mostradaAntes = true;
        Movimiento.entrar(v);
        instalarAtajos(v);
    }

    @Override
    public void alOcultar() {
        visible = false;
        cancelables.cancelarTodo();
        quitarAtajos();
    }

    // ===== Para subclases =====

    /** Registra una tarea para cancelarla al ocultar la página. Devuelve la misma tarea. */
    protected final <T> Tarea<T> tarea(Tarea<T> tarea) {
        return cancelables.tarea(tarea);
    }

    /** Acción a ejecutar cada vez que la página se oculta (p. ej. {@code tabla::cancelar}). */
    protected final void cancelarAlOcultar(Runnable cancelar) {
        cancelables.siempre(cancelar);
    }

    /** ¿La página está mostrada ahora? */
    protected final boolean estaVisible() {
        return visible;
    }

    /**
     * Crea el botón primario "Nuevo …" en el encabezado (solo si la sesión
     * tiene alguno de los roles; sin roles, siempre) y lo asocia a
     * {@code Ctrl+N}. Devuelve el botón (o {@code null} si no se agregó).
     */
    protected final Boton botonNuevo(EncabezadoPagina encabezado, String texto, Runnable accion,
                                     String... roles) {
        this.accionNuevo = accion;
        this.rolesNuevo = roles == null ? new String[0] : roles;
        Boton b = Boton.primario(texto, Iconos.MAS).atajo("Ctrl+N").alPulsar(accion);
        this.botonNuevo = b;
        encabezado.acciones().agregarNodo(b);
        actualizarBotonNuevo();
        return b;
    }

    /** ¿Puede la sesión usar "Nuevo"? (hay acción y el rol lo permite). */
    protected final boolean puedeCrear() {
        return accionNuevo != null && Permisos.permite(rolesNuevo);
    }

    /** Vuelve a evaluar lo que depende del rol. Por defecto, el botón "Nuevo". */
    protected void refrescarPermisos() {
        actualizarBotonNuevo();
    }

    /** {@code Ctrl+N}. Por defecto, la acción de {@link #botonNuevo}. */
    protected void nuevo() {
        if (puedeCrear()) {
            accionNuevo.run();
        }
    }

    /** {@code Ctrl+F}: enfocar la búsqueda. */
    protected void buscar() {
    }

    /** {@code F5} y al volver a la página: recargar datos. */
    protected void refrescar() {
    }

    /** {@code Alt+RePág}. */
    protected void paginaAnterior() {
    }

    /** {@code Alt+AvPág}. */
    protected void paginaSiguiente() {
    }

    /** Atajos propios de la página (se registran y quitan junto con los estándar). */
    protected void atajosExtra(Atajos registro) {
    }

    // ===== Interno =====

    private void actualizarBotonNuevo() {
        if (botonNuevo != null) {
            boolean puede = puedeCrear();
            botonNuevo.setVisible(puede);
            botonNuevo.setManaged(puede);
        }
    }

    private void instalarAtajos(Node v) {
        Scene escena = v.getScene();
        if (escena == null && RaizApp.actual() != null) {
            escena = RaizApp.actual().escena();
        }
        if (escena != null) {
            registrarAtajos(escena);
            return;
        }
        // Aún no está en una escena: registrar cuando entre.
        esperaEscena = (o, antes, nueva) -> {
            if (nueva != null) {
                v.sceneProperty().removeListener(esperaEscena);
                esperaEscena = null;
                if (visible) {
                    registrarAtajos(nueva);
                }
            }
        };
        v.sceneProperty().addListener(esperaEscena);
    }

    private void registrarAtajos(Scene escena) {
        atajos = Atajos.de(escena);
        atajos.quitarTodosDePagina();
        atajos.registrar(Atajos.ctrl(KeyCode.N), this::nuevo)
              .registrar(Atajos.ctrl(KeyCode.F), this::buscar)
              .registrar(Atajos.tecla(KeyCode.F5), this::refrescar)
              .registrar(Atajos.alt(KeyCode.PAGE_UP), this::paginaAnterior)
              .registrar(Atajos.alt(KeyCode.PAGE_DOWN), this::paginaSiguiente);
        atajosExtra(atajos);
    }

    private void quitarAtajos() {
        if (esperaEscena != null && vista != null) {
            vista.sceneProperty().removeListener(esperaEscena);
            esperaEscena = null;
        }
        if (atajos != null) {
            atajos.quitarTodosDePagina();
            atajos = null;
        }
    }
}
