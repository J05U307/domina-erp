package com.domina.erp.ui.componentes.tabla;

/**
 * Qué muestra una tabla o lista de tarjetas en vez de (o además de) sus
 * datos. Lógica pura compartida por {@link TablaDatos} y {@code ListaTarjetas}.
 *
 * <pre>{@code
 * EstadoVista.local(false, false, 12, 0);      // SIN_RESULTADOS
 * EstadoVista.servidor(false, false, 0, true); // SIN_RESULTADOS
 * }</pre>
 */
public enum EstadoVista {
    /** Primera carga en curso: esqueleto. */
    ESQUELETO,
    /** Falló la carga y no hay datos que mostrar: error con "Reintentar". */
    ERROR,
    /** No hay registros (sin filtros). */
    VACIO,
    /** Hay registros pero ninguno pasa los filtros. */
    SIN_RESULTADOS,
    /** Hay filas visibles. */
    DATOS;

    /** Origen local: {@code total} = registros cargados, {@code visibles} = los que pasan el filtro. */
    public static EstadoVista local(boolean primeraCarga, boolean conError, int total, int visibles) {
        if (conError) {
            return ERROR;
        }
        if (primeraCarga) {
            return ESQUELETO;
        }
        if (total == 0) {
            return VACIO;
        }
        return visibles == 0 ? SIN_RESULTADOS : DATOS;
    }

    /** Origen servidor: {@code total} = total de elementos según el {@code Page}. */
    public static EstadoVista servidor(boolean primeraCarga, boolean conError, long total, boolean hayFiltros) {
        if (conError) {
            return ERROR;
        }
        if (primeraCarga) {
            return ESQUELETO;
        }
        if (total == 0) {
            return hayFiltros ? SIN_RESULTADOS : VACIO;
        }
        return DATOS;
    }
}
