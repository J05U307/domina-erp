package com.domina.erp.ui.plantillas;

import com.domina.erp.shared.enums.Estado;
import com.domina.erp.ui.componentes.bloques.BarraFiltros;
import com.domina.erp.ui.componentes.tabla.AccionFila;
import com.domina.erp.ui.infra.Permisos;
import com.domina.erp.ui.shell.PaginaMenu;
import org.kordamp.ikonli.Ikon;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.BiPredicate;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Configuración común de {@link ConfigLista} (tabla) y {@link ConfigTarjetas}
 * (tarjetas). Solo guarda lo pedido: no crea nodos, así que se puede armar y
 * probar sin toolkit. La plantilla la lee al construir la vista.
 *
 * @param <T> tipo de fila/tarjeta
 * @param <S> tipo concreto (encadenamiento fluido)
 */
public abstract class ConfigColeccion<T, S extends ConfigColeccion<T, S>> {

    /** Clave del filtro de estado en la {@link BarraFiltros} (y en {@code Filtros} para servidor). */
    public static final String CLAVE_ESTADO = "estado";

    private PaginaMenu pagina;
    private String titulo;
    private String subtitulo;
    private Ikon icono;
    private String[] escritura;
    private Supplier<List<T>> origenLocal;
    private final List<Function<T, String>> busqueda = new ArrayList<>();
    private String placeholderBusqueda;
    private boolean conBusqueda = true;
    private Function<T, Estado> estado;
    private Consumer<BarraFiltros> filtros;
    private final Map<String, BiPredicate<T, Object>> filtrosLocales = new LinkedHashMap<>();
    private AccionFila<T> accionPrincipal;
    private AccionFila<T> accionContextual;
    private final List<AccionFila<T>> acciones = new ArrayList<>();
    private String textoNuevo;
    private Runnable accionNuevo;
    private String tituloVacio;
    private String textoVacio;
    private Consumer<FilaKpis<T>> kpis;
    private Consumer<List<T>> alCargar;
    private String singular = "registro";
    private String plural = "registros";
    private Function<T, ?> id;

    ConfigColeccion() {
    }

    @SuppressWarnings("unchecked")
    protected final S self() {
        return (S) this;
    }

    // ===== Encabezado =====

    /** Página del menú (título por defecto, permisos y nombre para recordar filtros). */
    public S pagina(PaginaMenu valor) {
        this.pagina = valor;
        return self();
    }

    /** Título; si no se da, el de {@link #pagina}. */
    public S titulo(String valor) {
        this.titulo = valor;
        return self();
    }

    public S subtitulo(String valor) {
        this.subtitulo = valor;
        return self();
    }

    /** Ícono junto al título y en el estado vacío. */
    public S icono(Ikon valor) {
        this.icono = valor;
        return self();
    }

    /** Roles que pueden escribir (crear, editar, cambiar estado). Sin llamar: todos. */
    public S escritura(String... roles) {
        this.escritura = roles == null ? new String[0] : roles.clone();
        return self();
    }

    // ===== Datos =====

    /** Carga todo de una vez y filtra/ordena en memoria. */
    public S origenLocal(Supplier<List<T>> cargador) {
        this.origenLocal = Objects.requireNonNull(cargador, "cargador");
        return self();
    }

    /** Campos donde busca el texto de la barra (local). */
    @SafeVarargs
    public final S busquedaPor(Function<T, String>... campos) {
        busqueda.addAll(Arrays.asList(campos));
        return self();
    }

    /** Placeholder de la búsqueda (por defecto "Buscar {plural}…"). */
    public S placeholderBusqueda(String texto) {
        this.placeholderBusqueda = texto;
        return self();
    }

    /** Sin caja de búsqueda (pantallas de solo filtros). */
    public S sinBusqueda() {
        this.conBusqueda = false;
        return self();
    }

    /**
     * Combo "Estado" (Todos / Activo / Inactivo), por defecto ACTIVO. En
     * local filtra con el getter; en servidor llega como clave
     * {@value #CLAVE_ESTADO} en los {@code Filtros}.
     */
    public S filtroEstado(Function<T, Estado> getter) {
        this.estado = Objects.requireNonNull(getter, "getter");
        return self();
    }

    /** Filtros extra de la barra (checks, combos, rango). Se agregan después de búsqueda y estado. */
    public S filtros(Consumer<BarraFiltros> config) {
        this.filtros = config;
        return self();
    }

    /** Cómo aplica en memoria la clave de un filtro de {@link #filtros} (solo local). */
    public S filtroLocal(String clave, BiPredicate<T, Object> filtro) {
        filtrosLocales.put(clave, filtro);
        return self();
    }

    // ===== Acciones =====

    public S accionPrincipal(AccionFila<T> accion) {
        this.accionPrincipal = accion;
        return self();
    }

    public S accionContextual(AccionFila<T> accion) {
        this.accionContextual = accion;
        return self();
    }

    @SafeVarargs
    public final S acciones(AccionFila<T>... resto) {
        Arrays.stream(resto).filter(Objects::nonNull).forEach(acciones::add);
        return self();
    }

    /**
     * Botón primario "Nuevo …" en el encabezado (solo con permiso de
     * {@link #escritura}), con atajo {@code Ctrl+N}. El estado vacío muestra
     * el mismo botón.
     */
    public S nuevo(String texto, Runnable accion) {
        this.textoNuevo = Objects.requireNonNull(texto, "texto");
        this.accionNuevo = Objects.requireNonNull(accion, "accion");
        return self();
    }

    /** Estado vacío cuando no hay registros. */
    public S vacio(String tituloTexto, String texto) {
        this.tituloVacio = tituloTexto;
        this.textoVacio = texto;
        return self();
    }

    /** Fila de {@code TarjetaKpi} arriba de los filtros; se recalcula en cada carga. */
    public S kpis(Consumer<FilaKpis<T>> config) {
        this.kpis = config;
        return self();
    }

    /** Tras cada carga correcta (además de los KPIs). */
    public S alCargar(Consumer<List<T>> oyente) {
        this.alCargar = oyente;
        return self();
    }

    /** Para contadores y textos: "1 categoría", "12 categorías". */
    public S sustantivo(String singularTexto, String pluralTexto) {
        this.singular = singularTexto;
        this.plural = pluralTexto;
        return self();
    }

    /** Identificador estable (selección, resaltar tras guardar). */
    public S id(Function<T, ?> fn) {
        this.id = fn;
        return self();
    }

    // ===== Lectura (plantillas y pruebas) =====

    PaginaMenu pagina() {
        return pagina;
    }

    String tituloEfectivo() {
        if (titulo != null) {
            return titulo;
        }
        return pagina == null ? "" : pagina.titulo();
    }

    String subtitulo() {
        return subtitulo;
    }

    Ikon icono() {
        return icono;
    }

    /** Roles de escritura; {@code null} = sin restricción. */
    String[] escritura() {
        return escritura == null ? null : escritura.clone();
    }

    /** ¿La sesión actual puede escribir? (sin {@link #escritura}: sí; ADMINISTRADOR: siempre). */
    boolean permiteEscribir() {
        return escritura == null || Permisos.permite(escritura);
    }

    /** Roles para el botón "Nuevo" (vacío = cualquiera con sesión). */
    String[] rolesNuevo() {
        return escritura == null ? new String[0] : escritura.clone();
    }

    Supplier<List<T>> origenLocal() {
        return origenLocal;
    }

    List<Function<T, String>> busqueda() {
        return List.copyOf(busqueda);
    }

    boolean conBusqueda() {
        return conBusqueda;
    }

    String placeholderEfectivo() {
        return placeholderBusqueda != null ? placeholderBusqueda : "Buscar " + plural + "…";
    }

    Function<T, Estado> estado() {
        return estado;
    }

    Consumer<BarraFiltros> filtros() {
        return filtros;
    }

    /** Filtros locales, incluido el de estado si se pidió {@link #filtroEstado}. */
    Map<String, BiPredicate<T, Object>> filtrosLocalesEfectivos() {
        Map<String, BiPredicate<T, Object>> m = new LinkedHashMap<>(filtrosLocales);
        if (estado != null) {
            Function<T, Estado> g = estado;
            m.putIfAbsent(CLAVE_ESTADO, (t, v) -> g.apply(t) == v);
        }
        return m;
    }

    AccionFila<T> accionPrincipal() {
        return accionPrincipal;
    }

    AccionFila<T> accionContextual() {
        return accionContextual;
    }

    List<AccionFila<T>> acciones() {
        return List.copyOf(acciones);
    }

    String textoNuevo() {
        return textoNuevo;
    }

    Runnable accionNuevo() {
        return accionNuevo;
    }

    String tituloVacio() {
        return tituloVacio != null ? tituloVacio : "Aún no hay " + plural;
    }

    String textoVacio() {
        return textoVacio;
    }

    Consumer<FilaKpis<T>> kpis() {
        return kpis;
    }

    Consumer<List<T>> alCargar() {
        return alCargar;
    }

    String singular() {
        return singular;
    }

    String plural() {
        return plural;
    }

    Function<T, ?> id() {
        return id;
    }

    /** Nombre para {@code BarraFiltros.recordarComo}. */
    String idRecordar(Class<?> pantalla) {
        return pagina != null ? pagina.name() : pantalla.getName();
    }
}
