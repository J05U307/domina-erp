package com.domina.erp.inventario.entity;

public enum TipoMovimiento {
    ENTRADA_COMPRA,
    SALIDA_VENTA,
    MERMA,
    AJUSTE_ENTRADA,
    AJUSTE_SALIDA;

    public boolean esEntrada() {
        return this == ENTRADA_COMPRA || this == AJUSTE_ENTRADA;
    }
}
