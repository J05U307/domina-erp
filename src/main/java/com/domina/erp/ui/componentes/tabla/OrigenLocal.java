package com.domina.erp.ui.componentes.tabla;

import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;

/**
 * Lista corta que se carga una vez (en segundo plano) y se filtra/ordena en
 * memoria.
 *
 * <pre>{@code
 * .origen(OrigenLocal.de(categoriaController::listar))
 * }</pre>
 */
public final class OrigenLocal<T> implements OrigenDatos<T> {

    private final Supplier<List<T>> cargador;

    private OrigenLocal(Supplier<List<T>> cargador) {
        this.cargador = Objects.requireNonNull(cargador, "cargador");
    }

    public static <T> OrigenLocal<T> de(Supplier<List<T>> cargador) {
        return new OrigenLocal<>(cargador);
    }

    /** Se llama fuera del hilo de UI. */
    public List<T> cargar() {
        List<T> r = cargador.get();
        return r == null ? List.of() : r;
    }
}
