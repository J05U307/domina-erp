package com.domina.erp.ui.infra.exportacion;

/**
 * Tipo de dato de una columna o KPI. Decide el formato en CSV (valor crudo y
 * portable) y en PDF (legible, con separador de miles).
 */
public enum TipoColumna {
    /** Cualquier texto (se usa {@code toString()}). */
    TEXTO,
    /** Monto en soles: {@code BigDecimal}/{@code Number}; sin "S/", 2 decimales. */
    MONEDA,
    /** Número o cantidad: entero o decimal sin ceros sobrantes. */
    NUMERO,
    /** {@code LocalDate} o {@code LocalDateTime}; dd/MM/yyyy. */
    FECHA,
    /** Valor ya expresado en porcentaje (12.5 = 12.5 %). */
    PORCENTAJE
}
