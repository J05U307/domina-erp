package com.domina.erp.ui.modulos.ventas.pos;

import java.math.BigDecimal;
import java.util.List;

/** Lo que {@link ModalCobro} entrega al terminar bien: total cobrado, vuelto y pagos. */
public record ResultadoCobro(BigDecimal total, BigDecimal vuelto, List<PagoUi> pagos) {

    public ResultadoCobro {
        pagos = pagos == null ? List.of() : List.copyOf(pagos);
    }
}
