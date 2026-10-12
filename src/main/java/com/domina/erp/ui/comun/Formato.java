package com.domina.erp.ui.comun;

import java.math.BigDecimal;
import java.text.DecimalFormat;

public final class Formato {

    private Formato() {
    }

    public static String cantidad(BigDecimal valor) {
        return valor == null ? "" : new DecimalFormat("#0.####").format(valor);
    }

    public static String moneda(BigDecimal valor) {
        return valor == null ? "" : new DecimalFormat("#0.00").format(valor);
    }
}
