package com.domina.erp.ui.modulos.ventas;

import com.domina.erp.configuracion.entity.TipoMedioPago;
import com.domina.erp.terceros.entity.TipoDocumento;
import com.domina.erp.ui.infra.Formato;
import com.domina.erp.ventas.dto.ClienteVentaResponse;
import com.domina.erp.ventas.dto.DetalleVentaResponse;
import com.domina.erp.ventas.dto.PagoResponse;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Objects;

/**
 * Textos y cálculos del {@link ModalDetalleVenta}, sin JavaFX: título, fecha completa, sesión,
 * cliente, pagos (resumen y celdas), insumos descontados y la navegación anterior/siguiente
 * dentro de la página actual del historial.
 */
public final class LogicaDetalleVenta {

    public static final String CLIENTE_OCASIONAL = "Cliente ocasional";
    public static final String SIN_DATO = "—";

    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm");

    private LogicaDetalleVenta() {
    }

    /** "Venta N.º 000003" (6 dígitos; más si el id es mayor). */
    public static String titulo(long idVenta) {
        return "Venta N.º " + String.format("%06d", idVenta);
    }

    /** "Sábado 22 de noviembre de 2026 · 14:35". */
    public static String fechaCompleta(LocalDateTime fecha) {
        if (fecha == null) {
            return "";
        }
        return Formato.fechaLarga(fecha.toLocalDate()) + " · " + HORA.format(fecha);
    }

    /** "N.º 12 · abierta el 22/11/2026 a las 08:00" (sin apertura: "N.º 12"). */
    public static String textoSesion(Long idSesion, LocalDateTime apertura) {
        if (idSesion == null) {
            return SIN_DATO;
        }
        String base = "N.º " + idSesion;
        if (apertura == null) {
            return base;
        }
        return base + " · abierta el " + Formato.fecha(apertura) + " a las " + HORA.format(apertura);
    }

    /** Nombre del cliente o "Cliente ocasional". */
    public static String nombreCliente(ClienteVentaResponse cliente) {
        if (cliente == null || vacio(cliente.nombre())) {
            return CLIENTE_OCASIONAL;
        }
        return cliente.nombre().trim();
    }

    /** "DNI 12345678", "RUC 20…", "Doc. X-1"; {@code null} si es ocasional o no tiene documento. */
    public static String documentoCliente(ClienteVentaResponse cliente) {
        if (cliente == null || vacio(cliente.numeroDocumento())) {
            return null;
        }
        TipoDocumento tipo = cliente.tipoDocumento();
        String prefijo = tipo == null || tipo == TipoDocumento.OTRO ? "Doc." : tipo.name();
        return prefijo + " " + cliente.numeroDocumento().trim();
    }

    /** "3 productos · 4 unidades" (singular cuando corresponde). */
    public static String resumenProductos(List<DetalleVentaResponse> detalles) {
        int lineas = detalles == null ? 0 : detalles.size();
        int unidades = detalles == null ? 0 : detalles.stream().mapToInt(DetalleVentaResponse::cantidad).sum();
        return lineas + (lineas == 1 ? " producto" : " productos") + " · "
                + unidades + (unidades == 1 ? " unidad" : " unidades");
    }

    /** Variante o "—" si no tiene nombre. */
    public static String textoOGuion(String texto) {
        return vacio(texto) ? SIN_DATO : texto.trim();
    }

    /** Monto "S/ 4.00" o "—" si es {@code null} (recibido y vuelto solo existen en efectivo). */
    public static String montoOGuion(BigDecimal monto) {
        return monto == null ? SIN_DATO : Formato.moneda(monto);
    }

    /** Recibido del pago: el del backend o, en EFECTIVO sin dato, el monto. Otros medios: "—". */
    public static String textoRecibido(PagoResponse p) {
        if (p.montoRecibido() != null) {
            return Formato.moneda(p.montoRecibido());
        }
        return p.tipo() == TipoMedioPago.EFECTIVO ? Formato.moneda(p.monto()) : SIN_DATO;
    }

    /** Vuelto del pago (solo efectivo); "—" en los demás medios. */
    public static String textoVuelto(PagoResponse p) {
        if (p.vuelto() != null) {
            return Formato.moneda(p.vuelto());
        }
        return p.tipo() == TipoMedioPago.EFECTIVO ? Formato.moneda(BigDecimal.ZERO) : SIN_DATO;
    }

    /** "− 18 g" (cantidad en unidad base, con signo menos tipográfico). */
    public static String cantidadDescontada(BigDecimal cantidad, String unidad) {
        if (cantidad == null) {
            return SIN_DATO;
        }
        return "− " + Formato.cantidad(cantidad.abs(), unidad);
    }

    /** "2 pagos · Efectivo + Yape" para el subtítulo de la sección. */
    public static String resumenMedios(List<PagoResponse> pagos) {
        if (pagos == null || pagos.isEmpty()) {
            return "Sin pagos registrados";
        }
        String medios = String.join(" + ", pagos.stream().map(PagoResponse::medio).distinct().toList());
        return pagos.size() + (pagos.size() == 1 ? " pago · " : " pagos · ") + medios;
    }

    /** Total de la venta, suma de los montos pagados y vuelto entregado (Σ vueltos). */
    public record ResumenPagos(BigDecimal total, BigDecimal totalPagado, BigDecimal vuelto) {

        public boolean hayVuelto() {
            return vuelto.signum() > 0;
        }

        /** Total pagado = total (las ventas confirmadas siempre cuadran). */
        public boolean cuadra() {
            return total.compareTo(totalPagado) == 0;
        }
    }

    /**
     * Resumen de pagos. Total pagado = Σ montos (lo que cubre el total, no lo recibido); vuelto =
     * Σ vueltos o, si el backend da el vuelto total, ese valor.
     */
    public static ResumenPagos resumenPagos(BigDecimal total, List<PagoResponse> pagos, BigDecimal vueltoTotal) {
        BigDecimal pagado = BigDecimal.ZERO;
        BigDecimal vuelto = BigDecimal.ZERO;
        for (PagoResponse p : pagos == null ? List.<PagoResponse>of() : pagos) {
            if (p.monto() != null) {
                pagado = pagado.add(p.monto());
            }
            if (p.vuelto() != null) {
                vuelto = vuelto.add(p.vuelto());
            }
        }
        if (vueltoTotal != null) {
            vuelto = vueltoTotal;
        }
        return new ResumenPagos(escala(total == null ? BigDecimal.ZERO : total), escala(pagado), escala(vuelto));
    }

    private static BigDecimal escala(BigDecimal v) {
        return v.setScale(2, RoundingMode.HALF_UP);
    }

    private static boolean vacio(String s) {
        return s == null || s.isBlank();
    }

    /**
     * Ventas por las que se puede pasar con ← / → sin cerrar el modal (la página actual del
     * historial, en su orden). {@code indice} −1 = la venta no está en la lista (sin navegación).
     */
    public record Navegacion(List<Long> ids, int indice) {

        public Navegacion {
            ids = ids == null ? List.of() : List.copyOf(ids);
            if (indice < -1 || indice >= ids.size()) {
                throw new IllegalArgumentException("Índice fuera de la lista: " + indice);
            }
        }

        /** Sin lista: solo la venta indicada, sin flechas. */
        public static Navegacion sola() {
            return new Navegacion(List.of(), -1);
        }

        /** Navegación sobre {@code ids} empezando en {@code idActual} (si no está: sin navegación). */
        public static Navegacion de(List<Long> ids, Long idActual) {
            if (ids == null || idActual == null) {
                return sola();
            }
            int i = ids.indexOf(idActual);
            return i < 0 ? sola() : new Navegacion(ids, i);
        }

        /** ¿Hay más de una venta para recorrer? (si no, no se muestran las flechas). */
        public boolean activa() {
            return indice >= 0 && ids.size() > 1;
        }

        public boolean hayAnterior() {
            return indice > 0;
        }

        public boolean haySiguiente() {
            return indice >= 0 && indice < ids.size() - 1;
        }

        /** La anterior, o esta misma si ya es la primera. */
        public Navegacion anterior() {
            return hayAnterior() ? new Navegacion(ids, indice - 1) : this;
        }

        /** La siguiente, o esta misma si ya es la última. */
        public Navegacion siguiente() {
            return haySiguiente() ? new Navegacion(ids, indice + 1) : this;
        }

        /** Id actual ({@code null} sin navegación). */
        public Long actual() {
            return indice < 0 ? null : ids.get(indice);
        }

        /** "3 de 20" ({@code ""} sin navegación). */
        public String posicion() {
            return indice < 0 ? "" : (indice + 1) + " de " + ids.size();
        }

        /** Navegación con otro id actual de la misma lista (o la misma si no está). */
        public Navegacion en(Long id) {
            int i = ids.indexOf(Objects.requireNonNull(id, "id"));
            return i < 0 ? this : new Navegacion(ids, i);
        }
    }
}
