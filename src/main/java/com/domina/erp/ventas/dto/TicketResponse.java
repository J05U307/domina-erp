package com.domina.erp.ventas.dto;

import com.domina.erp.configuracion.entity.TipoMedioPago;
import com.domina.erp.terceros.entity.TipoDocumento;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Ticket interno de una venta CONFIRMADA. {@code cliente} null = "Cliente ocasional" (lo pone la UI).
 * {@code numero} = id con 6 dígitos ("000128"). {@code anchoMm}: 80 o 58.
 */
public record TicketResponse(
        Negocio negocio,
        int anchoMm,
        String numero,
        Long idVenta,
        LocalDateTime fecha,
        String caja,
        String cajero,
        Cliente cliente,
        List<Linea> lineas,
        BigDecimal total,
        List<Pago> pagos,
        BigDecimal vueltoTotal,
        List<String> leyendas) {

    public record Negocio(String nombre, String ruc, String direccion, String telefono, String mensajePie) {
    }

    public record Cliente(String nombre, TipoDocumento tipoDocumento, String numeroDocumento) {
    }

    /** {@code descripcion} = "Producto - Variante". */
    public record Linea(String descripcion, int cantidad, BigDecimal precioUnitario, BigDecimal subtotal) {
    }

    /** {@code montoRecibido} y {@code vuelto}: solo EFECTIVO (null en los demás). */
    public record Pago(String medio, TipoMedioPago tipo, BigDecimal monto, BigDecimal montoRecibido,
                       BigDecimal vuelto, String referencia) {
    }
}
