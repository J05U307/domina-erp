package com.domina.erp.ui.modulos.ventas.pos;

import java.math.BigDecimal;
import java.util.List;

/**
 * Cálculos puros del cobro (doc 12 · 07 §8.4, decisión 7): pagado, falta,
 * vuelto y si los pagos cuadran con el total. Todo en {@link BigDecimal}
 * comparado con {@code compareTo} (2.5 == 2.50).
 *
 * <ul>
 *   <li>Σ monto de los pagos debe ser exactamente el total.</li>
 *   <li>Vuelto solo del efectivo: recibido − monto (recibido ≥ monto).</li>
 *   <li>Digital, tarjeta y otros: monto exacto, sin vuelto.</li>
 * </ul>
 */
public final class LogicaCobro {

    private LogicaCobro() {
    }

    /** Σ monto de los pagos. */
    public static BigDecimal pagado(List<PagoUi> pagos) {
        BigDecimal suma = BigDecimal.ZERO;
        for (PagoUi p : pagos) {
            suma = suma.add(cero(p.monto()));
        }
        return suma;
    }

    /** Lo que falta para llegar al total (nunca negativo). */
    public static BigDecimal falta(BigDecimal total, List<PagoUi> pagos) {
        BigDecimal f = cero(total).subtract(pagado(pagos));
        return f.signum() > 0 ? f : BigDecimal.ZERO;
    }

    /** Lo que los montos superan al total (nunca negativo); si hay exceso, no cuadra. */
    public static BigDecimal exceso(BigDecimal total, List<PagoUi> pagos) {
        BigDecimal e = pagado(pagos).subtract(cero(total));
        return e.signum() > 0 ? e : BigDecimal.ZERO;
    }

    /** Vuelto de un pago: recibido − monto si es efectivo y el recibido alcanza; si no, cero. */
    public static BigDecimal vuelto(PagoUi pago) {
        if (!pago.esEfectivo() || pago.recibido() == null) {
            return BigDecimal.ZERO;
        }
        BigDecimal v = pago.recibido().subtract(cero(pago.monto()));
        return v.signum() > 0 ? v : BigDecimal.ZERO;
    }

    /** Vuelto total (solo de las líneas en efectivo). */
    public static BigDecimal vuelto(List<PagoUi> pagos) {
        BigDecimal suma = BigDecimal.ZERO;
        for (PagoUi p : pagos) {
            suma = suma.add(vuelto(p));
        }
        return suma;
    }

    /** ¿El pago tiene un problema propio? Monto ≤ 0 o, en efectivo, recibido menor al monto. */
    public static String problema(PagoUi pago) {
        if (pago.monto() == null || pago.monto().signum() <= 0) {
            return "Escribe un monto mayor a cero";
        }
        if (pago.esEfectivo() && pago.recibido() != null && pago.recibido().compareTo(pago.monto()) < 0) {
            return "El recibido no cubre el monto";
        }
        return null;
    }

    /**
     * Cuadra si hay al menos un pago, el total es mayor a cero, ningún pago
     * tiene problemas y Σ montos == total exacto.
     */
    public static boolean cuadra(BigDecimal total, List<PagoUi> pagos) {
        if (total == null || total.signum() <= 0 || pagos.isEmpty()) {
            return false;
        }
        for (PagoUi p : pagos) {
            if (problema(p) != null) {
                return false;
            }
        }
        return pagado(pagos).compareTo(total) == 0;
    }

    /**
     * Monto que debe tener el pago {@code indice} para que todo sume el total:
     * total − (pagado de los demás), nunca negativo.
     */
    public static BigDecimal montoExacto(BigDecimal total, List<PagoUi> pagos, int indice) {
        BigDecimal otros = BigDecimal.ZERO;
        for (int i = 0; i < pagos.size(); i++) {
            if (i != indice) {
                otros = otros.add(cero(pagos.get(i).monto()));
            }
        }
        BigDecimal m = cero(total).subtract(otros);
        return m.signum() > 0 ? m : BigDecimal.ZERO;
    }

    /** Monto con que nace un pago nuevo: lo que falta. */
    public static BigDecimal montoInicial(BigDecimal total, List<PagoUi> pagos) {
        return falta(total, pagos);
    }

    private static BigDecimal cero(BigDecimal v) {
        return v == null ? BigDecimal.ZERO : v;
    }
}
