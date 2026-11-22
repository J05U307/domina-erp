package com.domina.erp.ui.shell;

/**
 * Parámetro con el que una página abre otra ya filtrada
 * ({@code navegador.ir(PaginaMenu.INSUMOS, FiltroInicial.bajoStock())}).
 *
 * <p>La pantalla destino lo consume implementando
 * {@code ConParametro<FiltroInicial>} y aplica en su barra de filtros lo que
 * venga: Insumos usa {@link #soloBajoStock()} (desde Inicio) y Productos usa
 * {@link #idCategoria()} (desde "Ver productos" en Categorías).</p>
 *
 * @param soloBajoStock abrir solo los elementos con stock bajo
 * @param idCategoria   abrir solo los productos de esa categoría ({@code null} = sin filtro)
 */
public record FiltroInicial(boolean soloBajoStock, Long idCategoria) {

    /** Abrir la lista filtrada por bajo stock. */
    public static FiltroInicial bajoStock() {
        return new FiltroInicial(true, null);
    }

    /** Abrir Productos filtrado por la categoría {@code id}. */
    public static FiltroInicial categoria(Long id) {
        return new FiltroInicial(false, id);
    }
}
