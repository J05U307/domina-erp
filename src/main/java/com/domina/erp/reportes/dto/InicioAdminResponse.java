package com.domina.erp.reportes.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Inicio del ADMINISTRADOR. Ventas CONFIRMADAS. {@code variacionPct} = (hoy − ayer) / ayer × 100
 * (null si ayer no hubo ventas). {@code topProductos}: 5 de hoy, o de los últimos 7 días si hoy no
 * hubo ventas ({@code topDeSieteDias} = true). {@code bajoStock}: insumos ACTIVOS con stock ≤ mínimo
 * (incluye sin stock), con los 5 primeros (sin stock primero, luego por nombre).
 */
public record InicioAdminResponse(
        Hoy hoy,
        BigDecimal totalAyer,
        BigDecimal variacionPct,
        List<ReporteVentasResponse.Dia> ultimos7Dias,
        List<ReporteVentasResponse.Producto> topProductos,
        boolean topDeSieteDias,
        long bajoStock,
        List<ReporteInventarioResponse.Insumo> primerosBajoStock,
        long comprasBorrador,
        List<CajaAbierta> cajasAbiertas,
        List<Alerta> alertas) {

    public record Hoy(BigDecimal total,
                      long ventas,
                      BigDecimal ticketPromedio,
                      BigDecimal ganancia,
                      boolean gananciaEstimada) {
    }

    /** {@code esperado} = efectivo esperado en vivo; {@code deOtroDia} si se abrió antes de hoy. */
    public record CajaAbierta(Long idSesion,
                              Long idCaja,
                              String caja,
                              LocalDateTime desde,
                              String usuario,
                              BigDecimal esperado,
                              boolean deOtroDia) {
    }

    public enum TipoAlerta {
        CAJA_ABIERTA_OTRO_DIA,
        SIN_STOCK
    }

    public record Alerta(TipoAlerta tipo, String mensaje) {
    }
}
