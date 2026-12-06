package com.domina.erp.reportes.dto;

import com.domina.erp.inventario.entity.TipoMovimiento;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Reporte de inventario (CU-18). Los KPIs e insumos son del estado actual (insumos ACTIVOS); las
 * mermas y ajustes, del periodo. Valor = stock × costo promedio (escala 2) y
 * {@code valorInventario} = Σ valores de la tabla completa.
 * Estado: {@code SIN_STOCK} si stock ≤ 0; {@code BAJO} si stock ≤ mínimo; si no {@code OK}.
 * {@code soloBajoStock} deja en {@code insumos} solo BAJO y SIN_STOCK (los KPIs no cambian).
 */
public record ReporteInventarioResponse(
        LocalDate desde,
        LocalDate hasta,
        Kpis kpis,
        List<Insumo> insumos,
        List<Movimiento> mermasYAjustes,
        TotalesMovimientos totalesMovimientos) {

    /** {@code bajoStock} no incluye los que están sin stock. */
    public record Kpis(long activos, long bajoStock, long sinStock, BigDecimal valorInventario) {
    }

    public enum EstadoStock {
        OK,
        BAJO,
        SIN_STOCK
    }

    /** Por nombre. Cantidades en unidad base. */
    public record Insumo(Long id,
                         String nombre,
                         String unidad,
                         BigDecimal stock,
                         BigDecimal minimo,
                         BigDecimal costoPromedio,
                         BigDecimal valor,
                         EstadoStock estado) {
    }

    /**
     * MERMA, AJUSTE_ENTRADA o AJUSTE_SALIDA (más recientes primero). Valor = cantidad × costo
     * guardado; {@code estimado} si el movimiento no tiene costo guardado (se usa el costo promedio actual).
     */
    public record Movimiento(LocalDateTime fecha,
                             Long idInsumo,
                             String insumo,
                             TipoMovimiento tipo,
                             BigDecimal cantidad,
                             String unidad,
                             BigDecimal valor,
                             boolean estimado,
                             String motivo,
                             String usuario) {
    }

    /** Valores (S/) por tipo y número de movimientos. */
    public record TotalesMovimientos(BigDecimal mermas,
                                     BigDecimal ajustesEntrada,
                                     BigDecimal ajustesSalida,
                                     long cantidad) {
    }
}
