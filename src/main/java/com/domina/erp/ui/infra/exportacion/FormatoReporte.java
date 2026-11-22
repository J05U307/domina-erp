package com.domina.erp.ui.infra.exportacion;

import com.domina.erp.ui.infra.Formato;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** Convierte valores de celda a texto para CSV (crudo, portable) o PDF (legible). */
final class FormatoReporte {

    private FormatoReporte() {
    }

    private static BigDecimal decimal(Object v) {
        if (v instanceof BigDecimal b) {
            return b;
        }
        if (v instanceof Number n) {
            return new BigDecimal(n.toString());
        }
        return new BigDecimal(v.toString().trim());
    }

    /** CSV: decimales con punto, sin separador de miles, sin "S/", fechas dd/MM/yyyy. */
    static String csv(Object v, TipoColumna tipo) {
        if (v == null) {
            return "";
        }
        try {
            return switch (tipo) {
                case MONEDA, PORCENTAJE -> decimal(v).setScale(2, RoundingMode.HALF_UP).toPlainString();
                case NUMERO -> {
                    BigDecimal d = decimal(v);
                    yield (d.scale() > 0 ? d.stripTrailingZeros() : d).toPlainString();
                }
                case FECHA -> fecha(v);
                case TEXTO -> v.toString();
            };
        } catch (NumberFormatException ex) {
            return v.toString();
        }
    }

    /** PDF: con separador de miles ("1,234.50"), porcentaje con " %". */
    static String pdf(Object v, TipoColumna tipo) {
        if (v == null) {
            return "";
        }
        try {
            return switch (tipo) {
                case MONEDA -> Formato.decimal2(decimal(v).setScale(2, RoundingMode.HALF_UP));
                case PORCENTAJE -> Formato.decimal2(decimal(v).setScale(2, RoundingMode.HALF_UP)) + " %";
                case NUMERO -> Formato.cantidad(decimal(v));
                case FECHA -> fecha(v);
                case TEXTO -> v.toString();
            };
        } catch (NumberFormatException ex) {
            return v.toString();
        }
    }

    private static String fecha(Object v) {
        if (v instanceof LocalDate d) {
            return Formato.fecha(d);
        }
        if (v instanceof LocalDateTime d) {
            return Formato.fecha(d);
        }
        return v.toString();
    }
}
