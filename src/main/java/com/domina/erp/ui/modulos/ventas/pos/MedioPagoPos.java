package com.domina.erp.ui.modulos.ventas.pos;

import com.domina.erp.configuracion.entity.TipoMedioPago;

/**
 * Medio de pago activo que el POS ofrece como botón (record de UI).
 * El ícono sale del tipo ({@code Estados.presentacion(tipo).icono()}).
 */
public record MedioPagoPos(long id, String nombre, TipoMedioPago tipo) {

    public MedioPagoPos {
        nombre = nombre == null ? "" : nombre.strip();
        tipo = tipo == null ? TipoMedioPago.OTRO : tipo;
    }

    public boolean esEfectivo() {
        return tipo == TipoMedioPago.EFECTIVO;
    }

    /** Digital y tarjeta piden un n.º de operación (opcional). */
    public boolean pideReferencia() {
        return tipo == TipoMedioPago.DIGITAL || tipo == TipoMedioPago.TARJETA;
    }
}
