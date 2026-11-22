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
 * @param idInsumo      abrir Movimientos solo de ese insumo ({@code null} = todos)
 * @param soloBorradores abrir Compras solo con las compras en borrador
 */
public record FiltroInicial(boolean soloBajoStock, Long idCategoria, Long idInsumo, boolean soloBorradores) {

    /** Constructor de las versiones anteriores (sin borradores). */
    public FiltroInicial(boolean soloBajoStock, Long idCategoria, Long idInsumo) {
        this(soloBajoStock, idCategoria, idInsumo, false);
    }

    /** Constructor de las versiones anteriores (sin insumo). */
    public FiltroInicial(boolean soloBajoStock, Long idCategoria) {
        this(soloBajoStock, idCategoria, null);
    }

    /** Abrir Movimientos (kardex) filtrado por el insumo {@code id}. */
    public static FiltroInicial insumo(Long id) {
        return new FiltroInicial(false, null, id);
    }

    /** Abrir la lista filtrada por bajo stock. */
    public static FiltroInicial bajoStock() {
        return new FiltroInicial(true, null);
    }

    /** Abrir Productos filtrado por la categoría {@code id}. */
    public static FiltroInicial categoria(Long id) {
        return new FiltroInicial(false, id);
    }

    /** Abrir Compras filtrado por las compras en borrador. */
    public static FiltroInicial comprasBorrador() {
        return new FiltroInicial(false, null, null, true);
    }
}
