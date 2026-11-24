package com.domina.erp.ui.componentes.tabla;

/**
 * Texto del contador de resultados de la {@code BarraFiltros} (lógica pura).
 *
 * <pre>{@code
 * TextoContador.local(3, 12, "categoría", "categorías"); // "3 de 12 categorías"
 * TextoContador.local(12, 12, "categoría", "categorías"); // "12 categorías"
 * TextoContador.servidor(134, "insumo", "insumos");       // "134 insumos"
 * }</pre>
 */
public final class TextoContador {

    private TextoContador() {
    }

    /** Lista en memoria: "N sustantivos" o, si hay filtro, "V de N sustantivos". */
    public static String local(int visibles, int total, String singular, String plural) {
        String sust = total == 1 ? singular : plural;
        if (visibles == total) {
            return total + " " + sust;
        }
        return visibles + " de " + total + " " + sust;
    }

    /** Lista paginada en el servidor: "N sustantivos" (total de todas las páginas). */
    public static String servidor(long total, String singular, String plural) {
        return total + " " + (total == 1 ? singular : plural);
    }
}
