package com.domina.erp.ui.modulos.ventas.ticket;

import com.domina.erp.ui.infra.Formato;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.function.ToDoubleFunction;

/**
 * Textos del ticket, sin JavaFX ni PDFBox: los comparten {@link VistaTicket} y
 * {@link GeneradorTicketPdf} para que la pantalla y el PDF digan lo mismo.
 */
public final class LogicaTicket {

    public static final String CLIENTE_OCASIONAL = "Cliente ocasional";
    public static final String LEYENDA_IGV = "Precios incluyen IGV";
    public static final String LEYENDA_NO_COMPROBANTE = "No válido como comprobante de pago";
    public static final List<String> LEYENDAS = List.of(LEYENDA_IGV, LEYENDA_NO_COMPROBANTE);

    /** Fila de dos columnas: texto a la izquierda e importe a la derecha. */
    public record Fila(String izquierda, String derecha, boolean detalle, boolean destacada) {

        static Fila principal(String izq, String der) {
            return new Fila(izq, der, false, false);
        }

        static Fila detalle(String izq, String der) {
            return new Fila(izq, der, true, false);
        }
    }

    private LogicaTicket() {
    }

    /** "000128" (6 dígitos con ceros a la izquierda; más dígitos si el id es mayor). */
    public static String numero(long numeroVenta) {
        return String.format("%06d", numeroVenta);
    }

    /** "Ticket N.º 000128". */
    public static String titulo(long numeroVenta) {
        return "Ticket N.º " + numero(numeroVenta);
    }

    /** Nombre de archivo sugerido: "ticket-000128.pdf". */
    public static String nombreArchivo(long numeroVenta) {
        return "ticket-" + numero(numeroVenta) + ".pdf";
    }

    /** Nombre del cliente o "Cliente ocasional". */
    public static String nombreCliente(TicketUi.Cliente cliente) {
        if (cliente == null || vacio(cliente.nombre())) {
            return CLIENTE_OCASIONAL;
        }
        return cliente.nombre().trim();
    }

    /** "DNI 12345678", o {@code null} si no hay documento. */
    public static String documentoCliente(TicketUi.Cliente cliente) {
        if (cliente == null || vacio(cliente.numeroDocumento())) {
            return null;
        }
        String tipo = vacio(cliente.tipoDocumento()) ? "Doc." : cliente.tipoDocumento().trim();
        return tipo + " " + cliente.numeroDocumento().trim();
    }

    /** "Ana Torres · DNI 12345678", "Ana Torres" o "Cliente ocasional". */
    public static String textoCliente(TicketUi.Cliente cliente) {
        String doc = documentoCliente(cliente);
        String nombre = nombreCliente(cliente);
        return doc == null || CLIENTE_OCASIONAL.equals(nombre) ? nombre : nombre + " · " + doc;
    }

    /** "2 × S/ 10.50". */
    public static String cantidadPorPrecio(TicketUi.Linea linea) {
        return Formato.cantidad(linea.cantidad()) + " × " + Formato.moneda(linea.precioUnitario());
    }

    /** Subtotal de la línea; si no viene, cantidad × precio. */
    public static BigDecimal subtotal(TicketUi.Linea linea) {
        if (linea.subtotal() != null) {
            return linea.subtotal();
        }
        if (linea.cantidad() == null || linea.precioUnitario() == null) {
            return BigDecimal.ZERO;
        }
        return linea.cantidad().multiply(linea.precioUnitario());
    }

    /**
     * Filas de un pago: "Efectivo  S/ 27.00" y, debajo, "Recibido" y "Vuelto"
     * (efectivo) o "Ref. 004512" (si hay referencia).
     */
    public static List<Fila> filasPago(TicketUi.Pago pago) {
        List<Fila> filas = new ArrayList<>();
        filas.add(Fila.principal(vacio(pago.medio()) ? "Pago" : pago.medio(), Formato.moneda(pago.monto())));
        if (pago.esEfectivo()) {
            filas.add(Fila.detalle("Recibido", Formato.moneda(pago.montoRecibido())));
            if (positivo(pago.vuelto())) {
                filas.add(Fila.detalle("Vuelto", Formato.moneda(pago.vuelto())));
            }
        }
        if (!vacio(pago.referencia())) {
            filas.add(Fila.detalle("Ref. " + pago.referencia().trim(), ""));
        }
        return filas;
    }

    /** Todas las filas de pagos, en orden. */
    public static List<Fila> filasPagos(List<TicketUi.Pago> pagos) {
        List<Fila> filas = new ArrayList<>();
        for (TicketUi.Pago p : pagos) {
            filas.addAll(filasPago(p));
        }
        return filas;
    }

    /** Vuelto a mostrar: el del ticket o, si falta, la suma de los vueltos de los pagos. */
    public static BigDecimal vueltoTotal(TicketUi t) {
        if (t.vuelto() != null) {
            return t.vuelto();
        }
        return t.pagos().stream().map(TicketUi.Pago::vuelto).filter(v -> v != null)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /** ¿Se muestra la fila "VUELTO"? */
    public static boolean muestraVuelto(TicketUi t) {
        return positivo(vueltoTotal(t));
    }

    /** Líneas de cabecera del negocio que existen (RUC, dirección, teléfono). */
    public static List<String> datosNegocio(TicketUi.Negocio n) {
        List<String> datos = new ArrayList<>();
        if (!vacio(n.ruc())) {
            datos.add("RUC " + n.ruc().trim());
        }
        if (!vacio(n.direccion())) {
            datos.add(n.direccion().trim());
        }
        if (!vacio(n.telefono())) {
            datos.add("Tel. " + n.telefono().trim());
        }
        return datos;
    }

    /**
     * Corta {@code texto} en renglones que no pasan de {@code ancho} según
     * {@code medir}; respeta palabras y parte las que no caben solas.
     */
    public static List<String> envolver(String texto, double ancho, ToDoubleFunction<String> medir) {
        List<String> renglones = new ArrayList<>();
        if (texto == null || texto.isBlank()) {
            return renglones;
        }
        StringBuilder actual = new StringBuilder();
        for (String palabra : texto.trim().split("\\s+")) {
            String candidato = actual.isEmpty() ? palabra : actual + " " + palabra;
            if (medir.applyAsDouble(candidato) <= ancho) {
                actual.setLength(0);
                actual.append(candidato);
                continue;
            }
            if (!actual.isEmpty()) {
                renglones.add(actual.toString());
                actual.setLength(0);
            }
            // Palabra más larga que el renglón: se parte por caracteres.
            String resto = palabra;
            while (medir.applyAsDouble(resto) > ancho && resto.length() > 1) {
                int corte = resto.length() - 1;
                while (corte > 1 && medir.applyAsDouble(resto.substring(0, corte)) > ancho) {
                    corte--;
                }
                renglones.add(resto.substring(0, corte));
                resto = resto.substring(corte);
            }
            actual.append(resto);
        }
        if (!actual.isEmpty()) {
            renglones.add(actual.toString());
        }
        return renglones;
    }

    static boolean vacio(String s) {
        return s == null || s.isBlank();
    }

    static boolean positivo(BigDecimal v) {
        return v != null && v.signum() > 0;
    }
}
