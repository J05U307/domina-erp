package com.domina.erp.reportes.dto;

import com.domina.erp.caja.entity.EstadoSesionCaja;
import com.domina.erp.configuracion.entity.TipoMedioPago;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Reporte de ventas CONFIRMADAS del periodo (CU-17). Montos escala 2 HALF_UP.
 * <ul>
 *   <li>Costo de una venta = Σ cantidad descontada × costo unitario guardado en el movimiento
 *       (V4); si falta (ventas anteriores a V4) se usa el costo promedio actual y la ganancia se
 *       marca {@code estimada}. Ganancia = total − costo; margen % = ganancia / total × 100.</li>
 *   <li>{@code porDia}: todos los días del periodo (0 si no hubo ventas); {@code porHora}: las 24
 *       horas (0–23) con 0 si no hubo ventas.</li>
 *   <li>{@code topProductos}: todos los vendidos, de más a menos unidades (la UI corta el top).
 *       El costo de cada venta se reparte entre sus líneas según la receta (o el insumo de
 *       reventa); así Σ costo de productos = costo total.</li>
 *   <li>{@code sesionesCaja}: sesiones abiertas en el periodo (más recientes primero); el esperado
 *       de una sesión ABIERTA se calcula en vivo y contado/diferencia/cierre van null.</li>
 * </ul>
 */
public record ReporteVentasResponse(
        LocalDate desde,
        LocalDate hasta,
        Kpis kpis,
        List<Dia> porDia,
        List<MedioPago> porMedioPago,
        List<Producto> topProductos,
        List<Categoria> porCategoria,
        List<Cajero> porCajero,
        List<Caja> porCaja,
        List<Hora> porHora,
        List<Sesion> sesionesCaja) {

    /** {@code unidades} = Σ cantidades vendidas; {@code gananciaEstimada} si alguna venta no tenía costo guardado. */
    public record Kpis(BigDecimal total,
                       long cantidadVentas,
                       BigDecimal ticketPromedio,
                       BigDecimal unidades,
                       BigDecimal costo,
                       BigDecimal ganancia,
                       BigDecimal margenPct,
                       boolean gananciaEstimada) {
    }

    public record Dia(LocalDate fecha, BigDecimal total, long cantidad) {
    }

    /** {@code total} = Σ montos cobrados con el medio; {@code cantidad} = ventas en que se usó. Mayor total primero. */
    public record MedioPago(String medio, TipoMedioPago tipo, BigDecimal total, long cantidad) {
    }

    public record Producto(Long idVariante,
                           String producto,
                           String variante,
                           String categoria,
                           BigDecimal unidades,
                           BigDecimal importe,
                           BigDecimal costo,
                           BigDecimal ganancia,
                           boolean estimada) {
    }

    /** Mayor importe primero. */
    public record Categoria(String categoria,
                            BigDecimal unidades,
                            BigDecimal importe,
                            BigDecimal ganancia,
                            boolean estimada) {
    }

    /** Mayor total primero. */
    public record Cajero(Long idUsuario, String cajero, BigDecimal total, long cantidad, BigDecimal ticketPromedio) {
    }

    /** Mayor total primero. */
    public record Caja(Long idCaja, String caja, BigDecimal total, long cantidad) {
    }

    public record Hora(int hora, BigDecimal total, long cantidad) {
    }

    public record Sesion(Long idSesion,
                         String caja,
                         LocalDateTime apertura,
                         LocalDateTime cierre,
                         String usuarioApertura,
                         String usuarioCierre,
                         BigDecimal montoInicial,
                         BigDecimal esperado,
                         BigDecimal contado,
                         BigDecimal diferencia,
                         EstadoSesionCaja estado) {
    }
}
