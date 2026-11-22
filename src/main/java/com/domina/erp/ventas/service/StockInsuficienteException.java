package com.domina.erp.ventas.service;

import com.domina.erp.shared.exception.DetalleError;
import com.domina.erp.shared.exception.ReglaNegocioException;
import com.domina.erp.ventas.dto.FaltanteStock;

import java.util.List;

/**
 * {@code STOCK_INSUFICIENTE} con el detalle estructurado de cada insumo faltante
 * ({@link #getFaltantes()}); {@code getDetalles()} trae lo mismo como texto
 * (campo = insumo, mensaje = "Requiere 600 ml; disponible 450 ml").
 */
public class StockInsuficienteException extends ReglaNegocioException {

    public static final String CODIGO = "STOCK_INSUFICIENTE";

    private final List<FaltanteStock> faltantes;

    public StockInsuficienteException(List<FaltanteStock> faltantes) {
        super(CODIGO, "No hay stock suficiente para registrar la venta", detalles(faltantes));
        this.faltantes = List.copyOf(faltantes);
    }

    public List<FaltanteStock> getFaltantes() {
        return faltantes;
    }

    private static List<DetalleError> detalles(List<FaltanteStock> faltantes) {
        return faltantes.stream()
                .map(f -> new DetalleError(f.insumo(), "Requiere " + f.requerido().toPlainString() + " " + f.unidad()
                        + "; disponible " + f.disponible().toPlainString() + " " + f.unidad()))
                .toList();
    }
}
