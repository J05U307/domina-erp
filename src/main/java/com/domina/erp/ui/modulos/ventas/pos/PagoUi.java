package com.domina.erp.ui.modulos.ventas.pos;

import java.math.BigDecimal;

/**
 * Pago que el cajero armó en {@link ModalCobro}.
 *
 * @param medio      medio de pago elegido
 * @param monto      monto que se aplica a la venta
 * @param recibido   solo efectivo: lo que entregó el cliente ({@code null} = el monto exacto)
 * @param referencia digital/tarjeta: n.º de operación opcional ({@code null} si no hay)
 */
public record PagoUi(MedioPagoPos medio, BigDecimal monto, BigDecimal recibido, String referencia) {

    public PagoUi {
        monto = monto == null ? BigDecimal.ZERO : monto;
        referencia = referencia == null || referencia.isBlank() ? null : referencia.strip();
        if (medio != null && !medio.esEfectivo()) {
            recibido = null;
        }
    }

    public boolean esEfectivo() {
        return medio != null && medio.esEfectivo();
    }

    /** Recibido efectivo: el informado o, si no hay, el monto. */
    public BigDecimal recibidoEfectivo() {
        return recibido == null ? monto : recibido;
    }
}
