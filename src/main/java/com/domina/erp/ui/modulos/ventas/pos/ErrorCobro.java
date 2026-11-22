package com.domina.erp.ui.modulos.ventas.pos;

import java.math.BigDecimal;
import java.util.List;

/**
 * Error que el backend devolvió al confirmar la venta, para mostrarlo dentro
 * de {@link ModalCobro} sin cerrarlo.
 *
 * <pre>{@code
 * alError.accept(ErrorCobro.stockInsuficiente(List.of(
 *         new ErrorCobro.Faltante("Leche entera", new BigDecimal("0.5"), new BigDecimal("0.2"), "L"))));
 * alError.accept(ErrorCobro.cajaCerrada("No hay una caja abierta en esta PC"));
 * alError.accept(ErrorCobro.otro(Errores.mensaje(ex)));
 * }</pre>
 */
public record ErrorCobro(Tipo tipo, String mensaje, List<Faltante> faltantes) {

    public enum Tipo { STOCK_INSUFICIENTE, CAJA_CERRADA, OTRO }

    /** Insumo que no alcanza: requerido y disponible en la misma unidad. */
    public record Faltante(String insumo, BigDecimal requerido, BigDecimal disponible, String unidad) {
    }

    public ErrorCobro {
        tipo = tipo == null ? Tipo.OTRO : tipo;
        faltantes = faltantes == null ? List.of() : List.copyOf(faltantes);
    }

    public static ErrorCobro stockInsuficiente(List<Faltante> faltantes) {
        return new ErrorCobro(Tipo.STOCK_INSUFICIENTE,
                "No hay stock suficiente para esta venta. No se cobró nada.", faltantes);
    }

    /** Caja cerrada o no configurada en esta PC (CAJA_CERRADA / CAJA_NO_CONFIGURADA). */
    public static ErrorCobro cajaCerrada(String mensaje) {
        return new ErrorCobro(Tipo.CAJA_CERRADA,
                mensaje == null || mensaje.isBlank() ? "La caja de esta PC está cerrada. Ábrela para vender." : mensaje,
                List.of());
    }

    public static ErrorCobro otro(String mensaje) {
        return new ErrorCobro(Tipo.OTRO,
                mensaje == null || mensaje.isBlank() ? "No se pudo registrar la venta." : mensaje, List.of());
    }
}
