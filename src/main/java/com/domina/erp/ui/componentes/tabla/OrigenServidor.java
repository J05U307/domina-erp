package com.domina.erp.ui.componentes.tabla;

import com.domina.erp.ui.componentes.bloques.Filtros;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.Objects;
import java.util.function.BiFunction;

/**
 * Lista que el backend filtra y pagina. Se consulta de nuevo al cambiar
 * filtros (volviendo a la página 1), página u orden.
 *
 * <pre>{@code
 * .origen(OrigenServidor.de((filtros, pageable) -> insumoController.listar(aFiltro(filtros), pageable)))
 * }</pre>
 */
public final class OrigenServidor<T> implements OrigenDatos<T> {

    private final BiFunction<Filtros, Pageable, Page<T>> consulta;

    private OrigenServidor(BiFunction<Filtros, Pageable, Page<T>> consulta) {
        this.consulta = Objects.requireNonNull(consulta, "consulta");
    }

    public static <T> OrigenServidor<T> de(BiFunction<Filtros, Pageable, Page<T>> consulta) {
        return new OrigenServidor<>(consulta);
    }

    /** Se llama fuera del hilo de UI. */
    public Page<T> consultar(Filtros filtros, Pageable pageable) {
        return consulta.apply(filtros, pageable);
    }
}
