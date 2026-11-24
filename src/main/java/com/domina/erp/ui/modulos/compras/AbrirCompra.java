package com.domina.erp.ui.modulos.compras;

import com.domina.erp.inventario.dto.InsumoResponse;

/**
 * Parámetro de {@code navegador.ir(PaginaMenu.COMPRAS, …)} que abre directamente
 * el documento de compra en lugar de la lista.
 *
 * <pre>{@code
 * navegador.ir(PaginaMenu.COMPRAS, AbrirCompra.conInsumo(insumo));   // Inicio, bajo stock
 * }</pre>
 *
 * @param idCompra compra a abrir ({@code null} = nueva)
 * @param insumo   insumo que la compra nueva trae ya agregado como primera línea ({@code null} = ninguno)
 */
public record AbrirCompra(Long idCompra, InsumoResponse insumo) {

    public static AbrirCompra nueva() {
        return new AbrirCompra(null, null);
    }

    public static AbrirCompra existente(Long idCompra) {
        return new AbrirCompra(idCompra, null);
    }

    /** Compra nueva con este insumo como primera línea. */
    public static AbrirCompra conInsumo(InsumoResponse insumo) {
        return new AbrirCompra(null, insumo);
    }
}
