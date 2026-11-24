package com.domina.erp.ui.modulos.inventario;

import com.domina.erp.inventario.entity.TipoMovimiento;
import com.domina.erp.ui.infra.Formato;

import java.math.BigDecimal;

/**
 * Lógica pura de Mermas y ajustes: tipos de operación, cálculo de la vista
 * previa del stock y textos del resultado (sin JavaFX, probada aparte).
 */
final class LogicaMermas {

    /** Operación que ofrece la pantalla; se mapea a un {@link TipoMovimiento}. */
    enum Operacion {
        MERMA("Merma", "Merma registrada", TipoMovimiento.MERMA, false),
        AJUSTE_ENTRADA("Ajuste de entrada", "Ajuste de entrada registrado", TipoMovimiento.AJUSTE_ENTRADA, true),
        AJUSTE_SALIDA("Ajuste de salida", "Ajuste de salida registrado", TipoMovimiento.AJUSTE_SALIDA, false);

        private final String texto;
        private final String exito;
        private final TipoMovimiento movimiento;
        private final boolean suma;

        Operacion(String texto, String exito, TipoMovimiento movimiento, boolean suma) {
            this.texto = texto;
            this.exito = exito;
            this.movimiento = movimiento;
            this.suma = suma;
        }

        String texto() {
            return texto;
        }

        TipoMovimiento movimiento() {
            return movimiento;
        }

        /** ¿Suma al stock? (solo el ajuste de entrada). */
        boolean suma() {
            return suma;
        }

        boolean esMerma() {
            return this == MERMA;
        }
    }

    /** Estado del stock resultante. */
    enum Nivel { OK, BAJO_MINIMO, NEGATIVO }

    /**
     * Vista previa: {@code cambio} y {@code resultante} son {@code null} mientras
     * no haya una cantidad válida.
     */
    record Vista(BigDecimal actual, BigDecimal cambio, BigDecimal resultante, Nivel nivel) {
    }

    private LogicaMermas() {
    }

    static Vista calcular(BigDecimal actual, BigDecimal minimo, Operacion operacion, BigDecimal cantidad) {
        BigDecimal base = actual == null ? BigDecimal.ZERO : actual;
        if (operacion == null || cantidad == null || cantidad.signum() <= 0) {
            return new Vista(base, null, null, Nivel.OK);
        }
        BigDecimal cambio = operacion.suma() ? cantidad : cantidad.negate();
        BigDecimal resultante = base.add(cambio);
        Nivel nivel = resultante.signum() < 0 ? Nivel.NEGATIVO
                : minimo != null && resultante.compareTo(minimo) <= 0 ? Nivel.BAJO_MINIMO : Nivel.OK;
        return new Vista(base, cambio, resultante, nivel);
    }

    /** "+2.5 L" / "−0.5 L" (con signo menos tipográfico). */
    static String conSigno(BigDecimal valor, String unidad) {
        if (valor == null) {
            return "";
        }
        String signo = valor.signum() < 0 ? "−" : "+";
        return signo + Formato.cantidad(valor.abs(), unidad);
    }

    /** "Merma registrada: −0.5 L de Leche entera". */
    static String mensajeExito(Operacion operacion, BigDecimal cantidad, String unidad, String insumo) {
        BigDecimal cambio = operacion.suma() ? cantidad : cantidad.negate();
        return operacion.exito + ": " + conSigno(cambio, unidad) + " de " + insumo;
    }
}
