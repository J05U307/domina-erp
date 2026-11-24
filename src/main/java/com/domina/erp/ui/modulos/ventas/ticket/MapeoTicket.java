package com.domina.erp.ui.modulos.ventas.ticket;

import com.domina.erp.configuracion.entity.TipoMedioPago;
import com.domina.erp.terceros.entity.TipoDocumento;
import com.domina.erp.ventas.dto.TicketResponse;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;

/**
 * Convierte el {@link TicketResponse} del backend en el {@link TicketUi} que dibujan
 * {@link VistaTicket} y {@link GeneradorTicketPdf}. Clase pura (sin JavaFX).
 *
 * <ul>
 *   <li>{@code numeroVenta} = {@code idVenta} (la UI le pone los 6 dígitos).</li>
 *   <li>Tipo de documento: {@code DNI}/{@code RUC} tal cual; {@code OTRO} → {@code null}
 *       (la vista muestra "Doc.").</li>
 *   <li>Un pago se dibuja como efectivo (recibido y vuelto) cuando trae {@code montoRecibido};
 *       si el medio es EFECTIVO y no lo trae, se usa el monto como recibido.</li>
 *   <li>Ancho distinto de 58 → 80 mm (el valor por defecto).</li>
 *   <li>Las leyendas legales del backend coinciden con {@link LogicaTicket#LEYENDAS}; la UI usa
 *       las suyas para que la pantalla y el PDF digan siempre lo mismo.</li>
 * </ul>
 */
public final class MapeoTicket {

    private MapeoTicket() {
    }

    public static TicketUi desde(TicketResponse r) {
        Objects.requireNonNull(r, "ticket");
        TicketResponse.Negocio n = r.negocio();
        TicketUi.Negocio negocio = n == null ? new TicketUi.Negocio(null, null, null, null, null)
                : new TicketUi.Negocio(n.nombre(), n.ruc(), n.direccion(), n.telefono(), n.mensajePie());
        List<TicketUi.Linea> lineas = r.lineas() == null ? List.of() : r.lineas().stream().map(MapeoTicket::linea).toList();
        List<TicketUi.Pago> pagos = r.pagos() == null ? List.of() : r.pagos().stream().map(MapeoTicket::pago).toList();
        return new TicketUi(negocio, r.idVenta() == null ? 0 : r.idVenta(), r.fecha(), r.caja(), r.cajero(),
                cliente(r.cliente()), lineas, r.total() == null ? BigDecimal.ZERO : r.total(), pagos,
                r.vueltoTotal(), anchoMm(r.anchoMm()));
    }

    /** 58 se respeta; cualquier otro valor da 80 mm. */
    static int anchoMm(int mm) {
        return mm == TicketUi.ANCHO_58 ? TicketUi.ANCHO_58 : TicketUi.ANCHO_80;
    }

    static String tipoDocumento(TipoDocumento tipo) {
        return tipo == null || tipo == TipoDocumento.OTRO ? null : tipo.name();
    }

    private static TicketUi.Cliente cliente(TicketResponse.Cliente c) {
        if (c == null) {
            return null;
        }
        return new TicketUi.Cliente(c.nombre(), tipoDocumento(c.tipoDocumento()), c.numeroDocumento());
    }

    private static TicketUi.Linea linea(TicketResponse.Linea l) {
        return new TicketUi.Linea(l.descripcion(), BigDecimal.valueOf(l.cantidad()), l.precioUnitario(), l.subtotal());
    }

    private static TicketUi.Pago pago(TicketResponse.Pago p) {
        BigDecimal recibido = p.montoRecibido();
        if (recibido == null && p.tipo() == TipoMedioPago.EFECTIVO) {
            recibido = p.monto();
        }
        return new TicketUi.Pago(p.medio(), p.monto(), recibido, p.vuelto(), p.referencia());
    }
}
