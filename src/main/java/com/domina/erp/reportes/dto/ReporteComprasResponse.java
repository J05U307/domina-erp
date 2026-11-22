package com.domina.erp.reportes.dto;

import com.domina.erp.compras.entity.TipoComprobante;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Reporte de compras CONFIRMADAS del periodo (por la fecha del documento de la compra). Montos
 * escala 2. {@code porDia}: todos los días del periodo (0 si no hubo compras).
 */
public record ReporteComprasResponse(
        LocalDate desde,
        LocalDate hasta,
        Kpis kpis,
        List<Dia> porDia,
        List<Proveedor> porProveedor,
        List<InsumoComprado> insumosMasComprados,
        List<Compra> compras) {

    /** {@code proveedores} = proveedores distintos con compras en el periodo. */
    public record Kpis(BigDecimal total, long cantidad, long proveedores) {
    }

    public record Dia(LocalDate fecha, BigDecimal total, long cantidad) {
    }

    /** Mayor total primero. */
    public record Proveedor(Long idProveedor, String proveedor, BigDecimal total, long cantidad) {
    }

    /** Mayor importe primero; cantidad en unidad base. */
    public record InsumoComprado(Long idInsumo, String insumo, BigDecimal cantidad, String unidad, BigDecimal importe) {
    }

    /** Más recientes primero. */
    public record Compra(Long id,
                         LocalDate fecha,
                         String proveedor,
                         TipoComprobante tipoComprobante,
                         String numeroComprobante,
                         BigDecimal total) {
    }
}
