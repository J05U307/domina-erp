package com.domina.erp.ui.shell;

/**
 * Parámetro con el que Inicio abre otra página ya filtrada
 * ({@code navegador.ir(PaginaMenu.INSUMOS, FiltroInicial.bajoStock())}).
 *
 * <p>La pantalla de Insumos (Fase 3) lo consume implementando
 * {@code ConParametro<FiltroInicial>}: si {@link #soloBajoStock()} es {@code true}
 * aplica el filtro "Bajo stock" de su barra de filtros.</p>
 *
 * @param soloBajoStock abrir solo los elementos con stock bajo
 */
public record FiltroInicial(boolean soloBajoStock) {

    /** Abrir la lista filtrada por bajo stock. */
    public static FiltroInicial bajoStock() {
        return new FiltroInicial(true);
    }
}
