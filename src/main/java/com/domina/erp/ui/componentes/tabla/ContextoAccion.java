package com.domina.erp.ui.componentes.tabla;

/** Lo que una acción de fila puede pedirle a la tabla o lista que la ejecuta. */
public interface ContextoAccion<T> {

    /** Recarga los datos y resalta la fila de ese registro. */
    void recargarYResaltar(T item);

    void recargar();
}
