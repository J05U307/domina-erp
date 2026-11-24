package com.domina.erp.ui.componentes.entradas;

import javafx.beans.property.ObjectProperty;
import javafx.css.PseudoClass;
import javafx.scene.Node;

/**
 * Contrato común de todos los campos de entrada: un valor tipado, estado de
 * error (borde rojo), deshabilitado y foco.
 *
 * <pre>{@code
 * Entrada<BigDecimal> precio = new CampoMoneda();
 * precio.setValor(new BigDecimal("8.50"));
 * precio.setError(true);
 * }</pre>
 */
public interface Entrada<V> {

    PseudoClass ERROR = PseudoClass.getPseudoClass("error");

    ObjectProperty<V> valorProperty();

    default V getValor() {
        return valorProperty().get();
    }

    default void setValor(V valor) {
        valorProperty().set(valor);
    }

    /** Activa la pseudo-clase {@code :error} (borde rojo). */
    void setError(boolean conError);

    void setDeshabilitada(boolean deshabilitada);

    void enfocar();

    /** Nodo que se agrega a la escena. */
    Node nodo();

    /** Si el texto escrito no se puede convertir al tipo del valor (p. ej. "abc" en un número). */
    default boolean textoInvalido() {
        return false;
    }
}
