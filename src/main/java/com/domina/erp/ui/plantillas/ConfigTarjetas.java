package com.domina.erp.ui.plantillas;

import javafx.scene.Node;
import org.kordamp.ikonli.Ikon;

import java.util.Comparator;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * Configuración de una {@link PantallaTarjetas}: lo común de
 * {@link ConfigColeccion} + cómo se ve cada tarjeta y cómo se agrupan.
 *
 * <pre>{@code
 * c.pagina(PaginaMenu.UNIDADES).escritura(Roles.ADMINISTRADOR)
 *  .origenLocal(ctrl::listar)
 *  .porDefecto(u -> Iconos.UNIDAD, UnidadResponse::nombre, UnidadResponse::simbolo, UnidadResponse::estado)
 *  .agruparPor(u -> Estados.texto(u.magnitud()))
 *  .nuevo("Nueva unidad", () -> abrir(null));
 * }</pre>
 */
public final class ConfigTarjetas<T> extends ConfigColeccion<T, ConfigTarjetas<T>> {

    private Function<T, Node> tarjeta;
    private Function<T, Ikon> iconoTarjeta;
    private Function<T, String> tituloTarjeta;
    private Function<T, String> subtituloTarjeta;
    private Function<T, ? extends Enum<?>> estadoTarjeta;
    private Function<T, String> grupo;
    private Comparator<String> ordenGrupos;
    private Comparator<T> orden;
    private Consumer<T> alSeleccionar;
    private Predicate<T> inactivaSi;

    ConfigTarjetas() {
    }

    /** Contenido propio de cada tarjeta. */
    public ConfigTarjetas<T> tarjeta(Function<T, Node> fabrica) {
        this.tarjeta = fabrica;
        return this;
    }

    /** Tarjeta estándar: ícono, título, subtítulo y badge de estado (cualquiera puede ser {@code null}). */
    public ConfigTarjetas<T> porDefecto(Function<T, Ikon> icono, Function<T, String> titulo,
                                        Function<T, String> subtitulo, Function<T, ? extends Enum<?>> estado) {
        this.iconoTarjeta = icono;
        this.tituloTarjeta = titulo;
        this.subtituloTarjeta = subtitulo;
        this.estadoTarjeta = estado;
        return this;
    }

    /** Secciones con título por grupo ("Masa", "Volumen"…). */
    public ConfigTarjetas<T> agruparPor(Function<T, String> fn) {
        this.grupo = fn;
        return this;
    }

    public ConfigTarjetas<T> ordenGrupos(Comparator<String> comparador) {
        this.ordenGrupos = comparador;
        return this;
    }

    public ConfigTarjetas<T> ordenarPor(Comparator<T> comparador) {
        this.orden = comparador;
        return this;
    }

    /** Tarjetas sin acciones: clic o Enter. */
    public ConfigTarjetas<T> alSeleccionar(Consumer<T> accion) {
        this.alSeleccionar = accion;
        return this;
    }

    /** Tarjetas con texto apagado (útil con {@link #tarjeta}; {@code porDefecto} ya lo deduce del estado). */
    public ConfigTarjetas<T> inactivaSi(Predicate<T> condicion) {
        this.inactivaSi = condicion;
        return this;
    }

    Predicate<T> inactivaSi() {
        return inactivaSi;
    }

    Function<T, Node> tarjeta() {
        return tarjeta;
    }

    boolean usaPorDefecto() {
        return tarjeta == null && (tituloTarjeta != null || iconoTarjeta != null);
    }

    Function<T, Ikon> iconoTarjeta() {
        return iconoTarjeta;
    }

    Function<T, String> tituloTarjeta() {
        return tituloTarjeta;
    }

    Function<T, String> subtituloTarjeta() {
        return subtituloTarjeta;
    }

    Function<T, ? extends Enum<?>> estadoTarjeta() {
        return estadoTarjeta;
    }

    Function<T, String> grupo() {
        return grupo;
    }

    Comparator<String> ordenGrupos() {
        return ordenGrupos;
    }

    Comparator<T> orden() {
        return orden;
    }

    Consumer<T> alSeleccionar() {
        return alSeleccionar;
    }

    void validar() {
        if (origenLocal() == null) {
            throw new IllegalStateException("ConfigTarjetas: falta origenLocal(...)");
        }
        if (tarjeta == null && !usaPorDefecto()) {
            throw new IllegalStateException("ConfigTarjetas: falta tarjeta(...) o porDefecto(...)");
        }
    }
}
