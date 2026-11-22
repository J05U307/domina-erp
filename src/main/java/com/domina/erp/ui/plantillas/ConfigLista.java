package com.domina.erp.ui.plantillas;

import com.domina.erp.ui.componentes.bloques.Filtros;
import com.domina.erp.ui.componentes.tabla.ConfigColumnas;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.Objects;
import java.util.function.BiFunction;
import java.util.function.Consumer;

/**
 * Configuración de una {@link PantallaLista}: lo común de
 * {@link ConfigColeccion} (encabezado, origen local, búsqueda, filtros,
 * acciones, "nuevo", vacío, KPIs) + columnas, origen servidor y clic en fila.
 *
 * <pre>{@code
 * c.pagina(PaginaMenu.CATEGORIAS).icono(Iconos.CATEGORIA)
 *  .escritura(Roles.ADMINISTRADOR)
 *  .origenLocal(ctrl::listar)
 *  .busquedaPor(CategoriaResponse::nombre)
 *  .filtroEstado(CategoriaResponse::estado)
 *  .columnas(t -> t.texto("Nombre", CategoriaResponse::nombre).principal())
 *  .nuevo("Nueva categoría", () -> abrirFormulario(null));
 * }</pre>
 */
public final class ConfigLista<T> extends ConfigColeccion<T, ConfigLista<T>> {

    private BiFunction<Filtros, Pageable, Page<T>> origenServidor;
    private Consumer<ConfigColumnas<T>> columnas;
    private Consumer<T> alSeleccionarFila;

    ConfigLista() {
    }

    /** Consulta paginada en el servidor (agrega {@code Paginador}). Excluye {@link #origenLocal}. */
    public ConfigLista<T> origenServidor(BiFunction<Filtros, Pageable, Page<T>> consulta) {
        this.origenServidor = Objects.requireNonNull(consulta, "consulta");
        return this;
    }

    public ConfigLista<T> columnas(Consumer<ConfigColumnas<T>> config) {
        this.columnas = config;
        return this;
    }

    /** Tablas sin acciones: clic o Enter en la fila (p. ej. detalle en un drawer). */
    public ConfigLista<T> alSeleccionarFila(Consumer<T> accion) {
        this.alSeleccionarFila = accion;
        return this;
    }

    BiFunction<Filtros, Pageable, Page<T>> origenServidor() {
        return origenServidor;
    }

    Consumer<ConfigColumnas<T>> columnas() {
        return columnas;
    }

    Consumer<T> alSeleccionarFila() {
        return alSeleccionarFila;
    }

    boolean esServidor() {
        return origenServidor != null;
    }

    /** Revisa que la configuración sea usable; lanza {@link IllegalStateException} si no. */
    void validar() {
        if (origenLocal() == null && origenServidor == null) {
            throw new IllegalStateException("ConfigLista: falta origenLocal(...) u origenServidor(...)");
        }
        if (origenLocal() != null && origenServidor != null) {
            throw new IllegalStateException("ConfigLista: usa origenLocal o origenServidor, no ambos");
        }
        if (columnas == null) {
            throw new IllegalStateException("ConfigLista: falta columnas(...)");
        }
    }
}
