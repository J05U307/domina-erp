package com.domina.erp.ui.infra;

import com.domina.erp.seguridad.controller.AuthController;
import com.domina.erp.seguridad.dto.UsuarioSesionResponse;
import com.domina.erp.shared.session.SesionUsuario;
import com.domina.erp.ui.app.RaizApp;
import com.domina.erp.ui.componentes.bloques.BarraFiltros;
import com.domina.erp.ui.componentes.complejos.PaletaComandos;
import com.domina.erp.ui.componentes.overlays.Confirmacion;
import com.domina.erp.ui.componentes.tabla.AccionFila;
import com.domina.erp.ui.componentes.tabla.TipoAccion;
import com.domina.erp.ui.shell.ConParametro;
import com.domina.erp.ui.shell.PaginaMenu;
import com.domina.erp.ui.shell.PaginaProximamente;
import com.domina.erp.ui.shell.Pantalla;
import com.domina.erp.ui.shell.PantallaConfiguracionInicial;
import com.domina.erp.ui.shell.PantallaLogin;
import com.domina.erp.ui.shell.PantallaModulo;
import com.domina.erp.ui.shell.Shell;
import com.domina.erp.ui.tema.Movimiento;
import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.scene.Node;
import javafx.scene.Scene;
import org.kordamp.ikonli.Ikon;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.support.DefaultSingletonBeanRegistry;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.Map;
import java.util.function.Function;

/**
 * Navegación de la app (doc 12 · 09-3 tarea 2.3).
 *
 * <p>CONTRATO de la Fase 2: las firmas públicas originales ({@code mostrar},
 * {@code abrirShell}, {@code ir}, {@code atras}, {@code paginaActual},
 * {@code cerrarSesion}, {@code mostrarLogin}) las usan Login, Paleta e Inicio
 * y no cambian. Se agregan {@link #paginaActualProperty()},
 * {@link #puedeVer(PaginaMenu)}, {@link #usuario()} y {@link #shell()}.</p>
 *
 * <ul>
 *   <li>Registro de pantallas: beans {@link PantallaModulo} anotados con
 *       {@link Pantalla}, leídos sin instanciarlos.</li>
 *   <li>Las pantallas se crean al primer uso y se cachean por sesión: al
 *       cerrar sesión se destruyen los singletons para que el siguiente
 *       usuario reciba vistas nuevas (permisos de su rol).</li>
 *   <li>Página sin bean → {@link PaginaProximamente}.</li>
 *   <li>Si la pantalla actual tiene cambios sin guardar, se confirma antes de
 *       salir de ella (cambiar de página o cerrar sesión).</li>
 * </ul>
 */
@Component
@Lazy
public class Navegador {

    private static final Logger log = LoggerFactory.getLogger(Navegador.class);
    private static final String TITULO_APP = "Domina ERP";

    private final RaizApp raiz;
    private final ApplicationContext ctx;
    private final SesionUsuario sesion;
    private final AuthController authController;

    private final ReadOnlyObjectWrapper<PaginaMenu> paginaActual = new ReadOnlyObjectWrapper<>();
    private final Map<PaginaMenu, PantallaModulo> cache = new EnumMap<>(PaginaMenu.class);
    private final HistorialNavegacion historial = new HistorialNavegacion();
    private Map<PaginaMenu, String> registro;
    private PantallaModulo pantallaActual;
    private Shell shell;

    public Navegador(@Lazy RaizApp raiz, ApplicationContext ctx, SesionUsuario sesion,
                     AuthController authController) {
        this.raiz = raiz;
        this.ctx = ctx;
        this.sesion = sesion;
        this.authController = authController;
    }

    /** Reemplaza todo el contenido de la ventana (sin shell). */
    public void mostrar(Node contenido) {
        raiz.mostrarContenido(contenido);
    }

    /** Tras el login: crea el Shell del usuario en sesión y va a Inicio. */
    public void abrirShell() {
        UsuarioSesionResponse usuario = sesion.getUsuario();
        if (usuario == null) {
            log.warn("abrirShell() sin sesión: se vuelve al login");
            mostrarLogin();
            return;
        }
        limpiarSesionUi();
        shell = new Shell(usuario, this, ctx);
        Movimiento.fundirCruzado(raiz.capaContenido(), shell);
        ir(PaginaMenu.INICIO);
    }

    /** Va a una página si el rol puede verla. */
    public void ir(PaginaMenu pagina) {
        ir(pagina, null);
    }

    /** Va a una página pasándole un parámetro (si implementa {@code ConParametro}). */
    public void ir(PaginaMenu pagina, Object parametro) {
        ir(pagina, parametro, true);
    }

    /**
     * Acción de fila que abre otra página con un parámetro sacado de la fila
     * (p. ej. "Ver productos" de una categoría). Solo la ven los roles que
     * pueden ver la página destino (los de {@link PaginaMenu#roles()}).
     *
     * <pre>{@code
     * navegador.accionIr("Ver productos", Iconos.PRODUCTO, PaginaMenu.PRODUCTOS,
     *         c -> FiltroInicial.categoria(c.id()))
     * }</pre>
     */
    public <T> AccionFila<T> accionIr(String texto, Ikon icono, PaginaMenu destino, Function<T, ?> parametro) {
        return AccionFila.<T>nueva(texto, icono)
                .roles(destino.roles().toArray(String[]::new))
                .ejecutar(t -> ir(destino, parametro.apply(t)));
    }

    /** Vuelve a la página anterior (Alt+←). */
    public void atras() {
        if (shell == null) {
            return;
        }
        historial.anterior(paginaActual.get(), this::puedeVer)
                .ifPresent(p -> ir(p, null, false));
    }

    /** Página visible ahora, o {@code null} si no hay shell. */
    public PaginaMenu paginaActual() {
        return paginaActual.get();
    }

    /** Página visible (observable): la usan Sidebar y Topbar. */
    public ReadOnlyObjectProperty<PaginaMenu> paginaActualProperty() {
        return paginaActual.getReadOnlyProperty();
    }

    /** {@code true} si el usuario en sesión puede ver la página (ADMINISTRADOR: siempre). */
    public boolean puedeVer(PaginaMenu pagina) {
        UsuarioSesionResponse u = sesion.getUsuario();
        return pagina != null && u != null && pagina.visiblePara(u.rol());
    }

    /** Usuario en sesión, o {@code null}. */
    public UsuarioSesionResponse usuario() {
        return sesion.getUsuario();
    }

    /** Shell activo, o {@code null} si se está en el login. */
    public Shell shell() {
        return shell;
    }

    /** Pregunta si hay cambios sin guardar, cierra la sesión y vuelve al login. */
    public void cerrarSesion() {
        confirmarSalida(this::cerrarSesionAhora);
    }

    /**
     * Muestra la pantalla de login (tras cerrar sesión y en el arranque cuando ya hay un
     * administrador; la decisión del primer arranque la toma {@code ArranqueUi}).
     */
    public void mostrarLogin() {
        mostrarLogin(null);
    }

    /** Login con {@code usuario} ya escrito (p. ej. tras la configuración inicial); {@code null} = normal. */
    public void mostrarLogin(String usuario) {
        PantallaLogin login = ctx.getBean(PantallaLogin.class);
        Node vista = login.vista();
        Movimiento.fundirCruzado(raiz.capaContenido(), vista);
        actualizarTitulo(null);
        login.alMostrar();
        if (usuario != null && !usuario.isBlank()) {
            login.sugerirUsuario(usuario);
        }
    }

    /** Primer arranque sin administrador: pantalla "Configuración inicial". */
    public void mostrarConfiguracionInicial() {
        PantallaConfiguracionInicial instalacion = ctx.getBean(PantallaConfiguracionInicial.class);
        Node vista = instalacion.vista();
        Movimiento.fundirCruzado(raiz.capaContenido(), vista);
        actualizarTitulo(null);
        instalacion.alMostrar();
    }

    // ------------------------------------------------------------ interno

    private void ir(PaginaMenu pagina, Object parametro, boolean registrarHistorial) {
        if (pagina == null) {
            return;
        }
        if (shell == null) {
            log.warn("ir({}) sin shell abierto", pagina);
            return;
        }
        if (!puedeVer(pagina)) {
            log.warn("El rol {} no puede ver {}", sesion.getUsuario() == null ? "-" : sesion.getUsuario().rol(), pagina);
            return;
        }
        if (pagina == paginaActual.get() && pantallaActual != null) {
            if (parametro != null) {
                aplicarParametro(pantallaActual, parametro);
            }
            return;
        }
        confirmarSalida(() -> cambiarA(pagina, parametro, registrarHistorial));
    }

    private void cambiarA(PaginaMenu pagina, Object parametro, boolean registrarHistorial) {
        PantallaModulo nueva;
        try {
            nueva = obtener(pagina);
        } catch (RuntimeException ex) {
            log.error("No se pudo crear la pantalla {}", pagina, ex);
            Errores.mostrar(ex);
            return;
        }
        Node vista;
        try {
            vista = nueva.vista();
        } catch (RuntimeException ex) {
            log.error("No se pudo construir la vista de {}", pagina, ex);
            Errores.mostrar(ex);
            return;
        }
        PaginaMenu saliente = paginaActual.get();
        ocultarActual();
        if (registrarHistorial) {
            historial.registrar(saliente);
        }
        if (parametro != null) {
            aplicarParametro(nueva, parametro);
        }
        pantallaActual = nueva;
        shell.mostrarPagina(vista);
        paginaActual.set(pagina);
        actualizarTitulo(pagina);
        try {
            nueva.alMostrar();
        } catch (RuntimeException ex) {
            log.error("Error al mostrar {}", pagina, ex);
            Errores.mostrar(ex);
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void aplicarParametro(PantallaModulo pantalla, Object parametro) {
        if (pantalla instanceof ConParametro cp) {
            try {
                cp.aplicarParametro(parametro);
            } catch (ClassCastException ex) {
                log.warn("Parámetro de tipo {} no válido para {}", parametro.getClass().getSimpleName(),
                        pantalla.pagina());
            }
        } else {
            log.debug("{} no acepta parámetros; se ignora {}", pantalla.pagina(), parametro);
        }
    }

    /** Ejecuta {@code accion}, confirmando antes si la pantalla actual tiene cambios sin guardar. */
    private void confirmarSalida(Runnable accion) {
        boolean cambios;
        try {
            cambios = pantallaActual != null && pantallaActual.tieneCambiosSinGuardar();
        } catch (RuntimeException ex) {
            log.warn("tieneCambiosSinGuardar() falló", ex);
            cambios = false;
        }
        if (!cambios) {
            accion.run();
            return;
        }
        PantallaModulo actual = pantallaActual;
        if (actual.puedeGuardarCambios()) {
            Confirmacion.cambiosSinGuardar("¿Guardar los cambios?",
                    "Hay cambios en esta página que no se han guardado. Si no los guardas, se perderán.",
                    actual::guardarCambios, accion);
            return;
        }
        PantallaModulo.AvisoSalida aviso = actual.avisoSalida();
        if (aviso != null) {
            Confirmacion.preguntar(aviso.titulo(), aviso.mensaje(), aviso.botonSalir(), TipoAccion.NORMAL,
                    aviso.botonQuedarse(), accion, null);
            return;
        }
        Confirmacion.preguntar("¿Salir sin guardar?",
                "Hay cambios en esta página que no se han guardado y se perderán.",
                "Salir sin guardar", TipoAccion.PELIGRO, "Seguir editando", accion, null);
    }

    private void cerrarSesionAhora() {
        Tareas.ejecutar(authController::cerrarSesion, () -> {
            limpiarSesionUi();
            mostrarLogin();
        });
    }

    /** Oculta la pantalla actual, destruye la caché por sesión y olvida filtros e historial. */
    private void limpiarSesionUi() {
        ocultarActual();
        pantallaActual = null;
        paginaActual.set(null);
        historial.limpiar();
        BarraFiltros.olvidarTodo();
        DefaultSingletonBeanRegistry fabrica = ctx instanceof ConfigurableApplicationContext c
                && c.getBeanFactory() instanceof DefaultSingletonBeanRegistry r ? r : null;
        cache.keySet().forEach(pagina -> {
            String nombre = registro().get(pagina);
            if (fabrica != null && nombre != null && fabrica.containsSingleton(nombre)) {
                try {
                    fabrica.destroySingleton(nombre);
                } catch (RuntimeException ex) {
                    log.warn("No se pudo descartar la pantalla {}", nombre, ex);
                }
            }
        });
        cache.clear();
        shell = null;
    }

    private void ocultarActual() {
        if (pantallaActual == null) {
            return;
        }
        try {
            pantallaActual.alOcultar();
        } catch (RuntimeException ex) {
            log.warn("Error al ocultar {}", pantallaActual.pagina(), ex);
        }
        Scene escena = raiz.escena();
        if (escena != null) {
            Atajos.de(escena).quitarTodosDePagina();
        }
        PaletaComandos.quitarRegistrados();
    }

    private PantallaModulo obtener(PaginaMenu pagina) {
        return cache.computeIfAbsent(pagina, p -> {
            String nombre = registro().get(p);
            if (nombre == null) {
                return new PaginaProximamente(p);
            }
            return ctx.getBean(nombre, PantallaModulo.class);
        });
    }

    /** Página → nombre de bean, leído una vez y sin instanciar los beans. */
    private Map<PaginaMenu, String> registro() {
        if (registro == null) {
            Map<PaginaMenu, String> r = new EnumMap<>(PaginaMenu.class);
            for (String nombre : ctx.getBeanNamesForType(PantallaModulo.class, true, false)) {
                Pantalla anotacion = ctx.findAnnotationOnBean(nombre, Pantalla.class);
                if (anotacion == null) {
                    continue;
                }
                String previo = r.putIfAbsent(anotacion.value(), nombre);
                if (previo != null) {
                    log.warn("Dos pantallas para {}: {} y {}; se usa {}", anotacion.value(), previo, nombre, previo);
                }
            }
            log.info("Pantallas registradas: {}", r);
            registro = r;
        }
        return registro;
    }

    private void actualizarTitulo(PaginaMenu pagina) {
        if (raiz.ventana() == null) {
            return;
        }
        raiz.ventana().setTitle(pagina == null
                ? TITULO_APP + " · Café de Especialidad"
                : pagina.titulo() + " · " + TITULO_APP);
    }
}
