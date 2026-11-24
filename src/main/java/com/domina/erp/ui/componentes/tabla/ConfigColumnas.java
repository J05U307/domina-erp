package com.domina.erp.ui.componentes.tabla;

import com.domina.erp.shared.enums.Estado;
import com.domina.erp.ui.componentes.basicos.Estados;
import com.domina.erp.ui.componentes.basicos.Tono;
import com.domina.erp.ui.componentes.tabla.celdas.CeldaAvatar;
import com.domina.erp.ui.componentes.tabla.celdas.CeldaBadge;
import com.domina.erp.ui.componentes.tabla.celdas.CeldaBase;
import com.domina.erp.ui.componentes.tabla.celdas.CeldaBooleano;
import com.domina.erp.ui.componentes.tabla.celdas.CeldaCantidad;
import com.domina.erp.ui.componentes.tabla.celdas.CeldaCantidadConSigno;
import com.domina.erp.ui.componentes.tabla.celdas.CeldaDobleLinea;
import com.domina.erp.ui.componentes.tabla.celdas.CeldaFecha;
import com.domina.erp.ui.componentes.tabla.celdas.CeldaMoneda;
import com.domina.erp.ui.componentes.tabla.celdas.CeldaPersonalizada;
import com.domina.erp.ui.componentes.tabla.celdas.CeldaStock;
import com.domina.erp.ui.componentes.tabla.celdas.CeldaTexto;
import com.domina.erp.ui.infra.Formato;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.scene.Node;
import javafx.scene.control.TableColumn;

import java.math.BigDecimal;
import java.text.Collator;
import java.time.temporal.Temporal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * Definición fluida de las columnas de una {@link TablaDatos} (doc 06 §2).
 * Cada método agrega una columna; los modificadores ({@link #principal()},
 * {@link #prioridad(int)}, {@link #ancho(double)}, {@link #ordenable()}…)
 * se aplican a la última columna agregada.
 *
 * <pre>{@code
 * c -> c.dobleLinea("Insumo", InsumoResponse::nombre, InsumoResponse::descripcion).principal()
 *       .texto("Unidad", i -> i.unidadBase().simbolo()).ancho(80)
 *       .cantidad("Mínimo", InsumoResponse::stockMinimo, i -> i.unidadBase().simbolo()).prioridad(2)
 *       .estado("Estado", InsumoResponse::estado)
 * }</pre>
 *
 * Alineación: texto y fechas a la izquierda; números a la derecha; badges al
 * centro. Ninguna columna es ordenable salvo que se pida con
 * {@link #ordenable()} (origen local) u {@link #ordenServidor(String)}
 * (origen servidor).
 */
public final class ConfigColumnas<T> {

    /** Alineación del contenido y del encabezado de una columna. */
    public enum Alineacion { IZQUIERDA, CENTRO, DERECHA }

    private static final Collator COLLATOR = Collator.getInstance(Formato.PERU);

    static {
        COLLATOR.setStrength(Collator.PRIMARY);
    }

    /** Definición de una columna (uso interno de la tabla). */
    static final class Definicion<T> {
        final String titulo;
        final Supplier<CeldaBase<T>> fabrica;
        Comparator<T> comparador;
        Alineacion alineacion;
        double anchoPreferido;
        double anchoMinimo;
        double ancho = -1;
        int prioridad = 1;
        boolean ordenable;
        String ordenServidor;
        final List<String> clases = new ArrayList<>();

        Definicion(String titulo, Supplier<CeldaBase<T>> fabrica, Alineacion alineacion,
                   double anchoMinimo, double anchoPreferido) {
            this.titulo = titulo;
            this.fabrica = fabrica;
            this.alineacion = alineacion;
            this.anchoMinimo = anchoMinimo;
            this.anchoPreferido = anchoPreferido;
        }

        TableColumn<T, T> crear() {
            TableColumn<T, T> col = new TableColumn<>(titulo);
            col.getStyleClass().add("dm-col");
            col.getStyleClass().add(switch (alineacion) {
                case IZQUIERDA -> "dm-col--izquierda";
                case CENTRO -> "dm-col--centro";
                case DERECHA -> "dm-col--derecha";
            });
            col.getStyleClass().addAll(clases);
            col.setReorderable(false);
            col.setCellValueFactory(f -> new ReadOnlyObjectWrapper<>(f.getValue()));
            col.setCellFactory(c -> fabrica.get());
            if (comparador != null) {
                col.setComparator(comparador);
            }
            if (ancho > 0) {
                col.setMinWidth(ancho);
                col.setPrefWidth(ancho);
                col.setMaxWidth(ancho);
                col.setResizable(false);
            } else {
                col.setMinWidth(Math.min(anchoMinimo, anchoPreferido));
                col.setPrefWidth(anchoPreferido);
            }
            return col;
        }
    }

    private final List<Definicion<T>> definiciones = new ArrayList<>();
    private final List<Function<T, String>> textosBusqueda = new ArrayList<>();
    private Function<T, ? extends Enum<?>> estadoPorDefecto;
    private boolean conDosLineas;

    ConfigColumnas() {
    }

    // ===== Tipos de columna =====

    /** Texto de una línea. Con {@link #principal()} va en negrita; con {@link #secundaria()}, apagado. */
    public ConfigColumnas<T> texto(String titulo, Function<T, String> fn) {
        textosBusqueda.add(fn);
        return agregar(new Definicion<>(titulo, () -> new CeldaTexto<>(fn), Alineacion.IZQUIERDA, 60, 160), porTexto(fn));
    }

    /** Texto principal + texto secundario pequeño debajo. */
    public ConfigColumnas<T> dobleLinea(String titulo, Function<T, String> principal, Function<T, String> secundaria) {
        textosBusqueda.add(principal);
        if (secundaria != null) {
            textosBusqueda.add(secundaria);
        }
        conDosLineas = true;
        return agregar(new Definicion<>(titulo, () -> new CeldaDobleLinea<>(principal, secundaria),
                Alineacion.IZQUIERDA, 120, 240), porTexto(principal));
    }

    /** Avatar con iniciales + nombre + subtexto (p. ej. "@usuario"). */
    public ConfigColumnas<T> avatar(String titulo, Function<T, String> nombre, Function<T, String> subtexto) {
        textosBusqueda.add(nombre);
        if (subtexto != null) {
            textosBusqueda.add(subtexto);
        }
        conDosLineas = true;
        return agregar(new Definicion<>(titulo, () -> new CeldaAvatar<>(nombre, subtexto),
                Alineacion.IZQUIERDA, 140, 240), porTexto(nombre));
    }

    /** "S/ 12.50", a la derecha. */
    public ConfigColumnas<T> moneda(String titulo, Function<T, BigDecimal> fn) {
        return agregar(new Definicion<>(titulo, () -> new CeldaMoneda<>(fn), Alineacion.DERECHA, 84, 110), porClave(fn));
    }

    /** "250" sin unidad, a la derecha. */
    public ConfigColumnas<T> cantidad(String titulo, Function<T, BigDecimal> fn) {
        return cantidad(titulo, fn, null);
    }

    /** "250 g", a la derecha. */
    public ConfigColumnas<T> cantidad(String titulo, Function<T, BigDecimal> fn, Function<T, String> unidad) {
        return agregar(new Definicion<>(titulo, () -> new CeldaCantidad<>(fn, unidad), Alineacion.DERECHA, 70, 110),
                porClave(fn));
    }

    /**
     * "+5 kg" verde si {@code esEntrada}, "−2 kg" rojo si no (movimientos).
     * Ordena por el valor con signo.
     */
    public ConfigColumnas<T> cantidadConSigno(String titulo, Function<T, BigDecimal> fn, Function<T, String> unidad,
                                              Predicate<T> esEntrada) {
        Function<T, BigDecimal> conSigno = t -> {
            BigDecimal v = fn.apply(t);
            return v == null ? null : esEntrada.test(t) ? v.abs() : v.abs().negate();
        };
        return agregar(new Definicion<>(titulo, () -> new CeldaCantidadConSigno<>(fn, unidad, esEntrada),
                Alineacion.DERECHA, 76, 120), porClave(conSigno));
    }

    /** "17/11/2026" ({@code LocalDate} o {@code LocalDateTime}). */
    public ConfigColumnas<T> fecha(String titulo, Function<T, ? extends Temporal> fn) {
        return agregar(new Definicion<>(titulo, () -> new CeldaFecha<>(fn, false), Alineacion.IZQUIERDA, 96, 120),
                porTemporal(fn));
    }

    /** "17/11/2026 09:30". */
    public ConfigColumnas<T> fechaHora(String titulo, Function<T, ? extends Temporal> fn) {
        return agregar(new Definicion<>(titulo, () -> new CeldaFecha<>(fn, true), Alineacion.IZQUIERDA, 140, 170),
                porTemporal(fn));
    }

    /**
     * Badge de estado ({@code EstadoBadge}). Si no se define
     * {@code filaInactivaSi}, la tabla toma como inactivas las filas cuyo
     * primer estado sea {@link Estado#INACTIVO}.
     */
    public ConfigColumnas<T> estado(String titulo, Function<T, ? extends Enum<?>> fn) {
        if (estadoPorDefecto == null) {
            estadoPorDefecto = fn;
        }
        return agregar(new Definicion<>(titulo, () -> new CeldaBadge<>(fn, null), Alineacion.CENTRO, 84, 110),
                porTexto(t -> Estados.texto(fn.apply(t))));
    }

    /** Badge de cualquier enum según el registro {@link Estados} (tipo de producto, de movimiento…). */
    public ConfigColumnas<T> badge(String titulo, Function<T, ? extends Enum<?>> fn) {
        return agregar(new Definicion<>(titulo, () -> new CeldaBadge<>(fn, null), Alineacion.CENTRO, 96, 130),
                porTexto(t -> Estados.texto(fn.apply(t))));
    }

    /** Badge de un enum con una presentación propia (sin tocar el registro global). */
    @SuppressWarnings("unchecked")
    public <E extends Enum<E>> ConfigColumnas<T> badge(String titulo, Function<T, E> fn,
                                                       Function<E, Estados.Presentacion> mapa) {
        Function<Enum<?>, Estados.Presentacion> m = e -> mapa.apply((E) e);
        return agregar(new Definicion<>(titulo, () -> new CeldaBadge<>(fn, m), Alineacion.CENTRO, 96, 130),
                porTexto(t -> {
                    E v = fn.apply(t);
                    Estados.Presentacion p = v == null ? null : mapa.apply(v);
                    return p == null ? Estados.texto(v) : p.texto();
                }));
    }

    /** Badge sí/no: verde con {@code siTexto}, neutro con {@code noTexto} (vacío = sin badge). */
    public ConfigColumnas<T> booleano(String titulo, Predicate<T> fn, String siTexto, String noTexto) {
        return booleano(titulo, fn, siTexto, Tono.EXITO, noTexto, Tono.NEUTRO);
    }

    public ConfigColumnas<T> booleano(String titulo, Predicate<T> fn, String siTexto, Tono siTono,
                                      String noTexto, Tono noTono) {
        return agregar(new Definicion<>(titulo, () -> new CeldaBooleano<>(fn, siTexto, siTono, noTexto, noTono),
                Alineacion.CENTRO, 90, 120), porClave(fn::test));
    }

    /** {@code BarraStock} + "1.25 kg". */
    public ConfigColumnas<T> stock(String titulo, Function<T, BigDecimal> actual, Function<T, BigDecimal> minimo,
                                   Function<T, String> unidad) {
        return stock(titulo, actual, minimo, unidad, null);
    }

    /** Igual, pero gris cuando {@code activo} es falso. */
    public ConfigColumnas<T> stock(String titulo, Function<T, BigDecimal> actual, Function<T, BigDecimal> minimo,
                                   Function<T, String> unidad, Predicate<T> activo) {
        Definicion<T> d = new Definicion<>(titulo, () -> new CeldaStock<>(actual, minimo, unidad, activo),
                Alineacion.IZQUIERDA, 160, 200);
        agregar(d, porClave(actual));
        return this;
    }

    /** Escape para casos especiales: el nodo de cada fila lo crea {@code fabrica}. */
    public ConfigColumnas<T> personalizada(String titulo, Function<T, Node> fabrica) {
        return agregar(new Definicion<>(titulo, () -> new CeldaPersonalizada<>(fabrica), Alineacion.IZQUIERDA, 72, 140),
                null);
    }

    // ===== Modificadores de la última columna =====

    /** Negrita (dato principal de la fila). */
    public ConfigColumnas<T> principal() {
        ultima().clases.add("dm-col--principal");
        return this;
    }

    /** Texto apagado ({@code -dm-texto-muted}). */
    public ConfigColumnas<T> secundaria() {
        ultima().clases.add("dm-col--secundaria");
        return this;
    }

    /** 1 (siempre visible), 2 (se oculta con menos de 700 px) o 3 (menos de 900 px). */
    public ConfigColumnas<T> prioridad(int prioridad) {
        ultima().prioridad = prioridad;
        return this;
    }

    /** Ancho fijo en px (la columna no se estira ni se redimensiona). */
    public ConfigColumnas<T> ancho(double px) {
        ultima().ancho = px;
        return this;
    }

    /** Ancho mínimo en px (antes de que la columna empiece a truncar). */
    public ConfigColumnas<T> anchoMinimo(double px) {
        ultima().anchoMinimo = px;
        return this;
    }

    /** Ancho preferido en px (la columna sigue repartiéndose el espacio sobrante). */
    public ConfigColumnas<T> anchoPreferido(double px) {
        ultima().anchoPreferido = px;
        return this;
    }

    public ConfigColumnas<T> alinear(Alineacion alineacion) {
        ultima().alineacion = alineacion;
        return this;
    }

    /** Encabezado ordenable por clic (origen local), con el orden natural del tipo de columna. */
    public ConfigColumnas<T> ordenable() {
        Definicion<T> d = ultima();
        if (d.comparador != null) {
            d.ordenable = true;
        }
        return this;
    }

    /** Ordenable (origen local) con una clave propia; útil en columnas personalizadas. */
    public <C extends Comparable<? super C>> ConfigColumnas<T> ordenablePor(Function<T, C> clave) {
        Definicion<T> d = ultima();
        d.comparador = Comparator.comparing(clave, Comparator.nullsLast(Comparator.naturalOrder()));
        d.ordenable = true;
        return this;
    }

    /**
     * Ordenable en origen servidor: al pulsar el encabezado se vuelve a
     * consultar con {@code Sort.by(propiedad)} en el {@code Pageable}.
     */
    public ConfigColumnas<T> ordenServidor(String propiedad) {
        ultima().ordenServidor = propiedad;
        return this;
    }

    // ===== Uso interno =====

    List<Definicion<T>> definiciones() {
        return definiciones;
    }

    List<Function<T, String>> textosBusqueda() {
        return textosBusqueda;
    }

    /** Predicado de fila inactiva por defecto (primer {@code estado} == INACTIVO), o null. */
    Predicate<T> inactivaPorDefecto() {
        if (estadoPorDefecto == null) {
            return null;
        }
        Function<T, ? extends Enum<?>> fn = estadoPorDefecto;
        return t -> fn.apply(t) == Estado.INACTIVO;
    }

    boolean conDosLineas() {
        return conDosLineas;
    }

    private ConfigColumnas<T> agregar(Definicion<T> d, Comparator<T> comparador) {
        d.comparador = comparador;
        definiciones.add(d);
        return this;
    }

    private Definicion<T> ultima() {
        if (definiciones.isEmpty()) {
            throw new IllegalStateException("Agrega una columna antes de usar un modificador");
        }
        return definiciones.get(definiciones.size() - 1);
    }

    private static <T> Comparator<T> porTexto(Function<T, String> fn) {
        Comparator<String> textos = Comparator.nullsLast((a, b) -> COLLATOR.compare(a, b));
        return Comparator.comparing(fn, textos);
    }

    private static <T, C extends Comparable<? super C>> Comparator<T> porClave(Function<T, C> fn) {
        return Comparator.comparing(fn, Comparator.nullsLast(Comparator.naturalOrder()));
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static <T> Comparator<T> porTemporal(Function<T, ? extends Temporal> fn) {
        Comparator<Object> natural = (a, b) -> ((Comparable) a).compareTo(b);
        return Comparator.comparing(t -> (Object) fn.apply(t), Comparator.nullsLast(natural));
    }
}
