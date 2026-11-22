package com.domina.erp.ui.modulos.ventas.ticket;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

/**
 * Datos de un ticket interno de venta, tal como los dibujan {@link VistaTicket}
 * y {@link GeneradorTicketPdf}. Es un modelo propio de la UI: el
 * {@code TicketResponse} del backend se convierte a este record con un mapeo.
 *
 * @param negocio     cabecera (nombre, RUC, dirección, teléfono, mensaje de pie)
 * @param numeroVenta id de la venta; se muestra con 6 dígitos ("000128")
 * @param fecha       fecha y hora de la venta
 * @param caja        nombre de la caja (puede ser {@code null})
 * @param cajero      nombre del cajero
 * @param cliente     {@code null} = "Cliente ocasional"
 * @param lineas      productos vendidos
 * @param total       total de la venta (precios con IGV)
 * @param pagos       pagos registrados (puede haber varios medios)
 * @param vuelto      vuelto total entregado ({@code null} o 0 = sin vuelto)
 * @param anchoMm     ancho del papel térmico: 80 o 58
 */
public record TicketUi(Negocio negocio, long numeroVenta, LocalDateTime fecha, String caja, String cajero,
                       Cliente cliente, List<Linea> lineas, BigDecimal total, List<Pago> pagos,
                       BigDecimal vuelto, int anchoMm) {

    public static final int ANCHO_80 = 80;
    public static final int ANCHO_58 = 58;

    public TicketUi {
        Objects.requireNonNull(negocio, "negocio");
        Objects.requireNonNull(fecha, "fecha");
        Objects.requireNonNull(total, "total");
        lineas = lineas == null ? List.of() : List.copyOf(lineas);
        pagos = pagos == null ? List.of() : List.copyOf(pagos);
        if (anchoMm != ANCHO_80 && anchoMm != ANCHO_58) {
            throw new IllegalArgumentException("Ancho de ticket no soportado: " + anchoMm + " mm (usa 80 o 58)");
        }
    }

    /** Mismo ticket con otro ancho de papel. */
    public TicketUi conAncho(int mm) {
        return new TicketUi(negocio, numeroVenta, fecha, caja, cajero, cliente, lineas, total, pagos, vuelto, mm);
    }

    /** Datos del negocio (configuración {@code domina.negocio.*}). */
    public record Negocio(String nombre, String ruc, String direccion, String telefono, String mensajePie) {
    }

    /** Cliente identificado; {@code tipoDocumento} p. ej. "DNI" o "RUC". */
    public record Cliente(String nombre, String tipoDocumento, String numeroDocumento) {
    }

    /** Línea vendida: {@code descripcion} = "Producto - Variante". */
    public record Linea(String descripcion, BigDecimal cantidad, BigDecimal precioUnitario, BigDecimal subtotal) {
    }

    /**
     * Pago: si {@code montoRecibido} no es {@code null} se trata como efectivo
     * (con recibido y vuelto); {@code referencia} es el n.º de operación.
     */
    public record Pago(String medio, BigDecimal monto, BigDecimal montoRecibido, BigDecimal vuelto,
                       String referencia) {

        public boolean esEfectivo() {
            return montoRecibido != null;
        }
    }
}
