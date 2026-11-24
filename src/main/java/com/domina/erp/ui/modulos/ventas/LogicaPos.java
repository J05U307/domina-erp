package com.domina.erp.ui.modulos.ventas;

import com.domina.erp.caja.dto.EstadoCajaResponse;
import com.domina.erp.caja.service.CajaService;
import com.domina.erp.configuracion.dto.MedioPagoResponse;
import com.domina.erp.shared.enums.Estado;
import com.domina.erp.shared.exception.NegocioException;
import com.domina.erp.terceros.dto.ClienteResponse;
import com.domina.erp.terceros.dto.ClienteResumenResponse;
import com.domina.erp.ui.infra.Errores;
import com.domina.erp.ui.infra.Formato;
import com.domina.erp.ui.infra.Tareas;
import com.domina.erp.ui.modulos.ventas.pos.ErrorCobro;
import com.domina.erp.ui.modulos.ventas.pos.LineaCarrito;
import com.domina.erp.ui.modulos.ventas.pos.MedioPagoPos;
import com.domina.erp.ui.modulos.ventas.pos.PagoUi;
import com.domina.erp.ui.modulos.ventas.pos.ProductoPos;
import com.domina.erp.ui.modulos.ventas.pos.VariantePos;
import com.domina.erp.ventas.dto.CotizacionResponse;
import com.domina.erp.ventas.dto.LineaCotizadaResponse;
import com.domina.erp.ventas.dto.LineaNoDisponibleResponse;
import com.domina.erp.ventas.dto.LineaVentaRequest;
import com.domina.erp.ventas.dto.PagoRequest;
import com.domina.erp.ventas.dto.ProductoVentaResponse;
import com.domina.erp.ventas.dto.RegistrarVentaRequest;
import com.domina.erp.ventas.dto.VarianteVentaResponse;
import com.domina.erp.ventas.dto.VentaResponse;
import com.domina.erp.ventas.service.StockInsuficienteException;
import com.domina.erp.ventas.service.VentaService;

import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Lógica pura de {@link PantallaPOS} (sin JavaFX): convierte el catálogo y los
 * medios del backend a los records del POS, arma las peticiones de cotizar y
 * registrar, interpreta la cotización (precios vigentes y líneas no
 * disponibles), traduce los errores del cobro a {@link ErrorCobro} y decide el
 * aviso de caja.
 */
public final class LogicaPos {

    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm");

    private LogicaPos() {
    }

    // ================================================================ catálogo

    /** Catálogo del backend → tarjetas del POS (se omiten productos sin variantes vendibles). */
    public static List<ProductoPos> productos(List<ProductoVentaResponse> catalogo) {
        if (catalogo == null) {
            return List.of();
        }
        List<ProductoPos> r = new ArrayList<>(catalogo.size());
        for (ProductoVentaResponse p : catalogo) {
            if (p == null || p.idProducto() == null || p.variantes() == null) {
                continue;
            }
            List<VariantePos> variantes = new ArrayList<>(p.variantes().size());
            for (VarianteVentaResponse v : p.variantes()) {
                if (v != null && v.idVariante() != null && v.precio() != null) {
                    variantes.add(new VariantePos(v.idVariante(), p.producto(), v.nombre(), v.precio()));
                }
            }
            if (!variantes.isEmpty()) {
                String categoria = p.categoria() == null ? null : p.categoria().nombre();
                r.add(new ProductoPos(p.idProducto(), p.producto(), categoria, variantes));
            }
        }
        return r;
    }

    /** Medios de pago ACTIVOS en el orden recibido. */
    public static List<MedioPagoPos> mediosActivos(List<MedioPagoResponse> medios) {
        if (medios == null) {
            return List.of();
        }
        return medios.stream()
                .filter(m -> m != null && m.id() != null && m.estado() == Estado.ACTIVO)
                .map(m -> new MedioPagoPos(m.id(), m.nombre(), m.tipo()))
                .toList();
    }

    // ================================================================ peticiones

    public static List<LineaVentaRequest> lineas(List<LineaCarrito> carrito) {
        return carrito.stream().map(l -> new LineaVentaRequest(l.variante().id(), l.cantidad())).toList();
    }

    /**
     * Pagos de la UI → backend. En efectivo se informa lo recibido (para el
     * vuelto; {@code null} = exacto); en los demás medios, solo monto y referencia.
     */
    public static List<PagoRequest> pagos(List<PagoUi> pagos) {
        return pagos.stream()
                .map(p -> new PagoRequest(p.medio().id(), p.monto(), p.esEfectivo() ? p.recibido() : null,
                        p.referencia()))
                .toList();
    }

    public static RegistrarVentaRequest registro(ClienteResumenResponse cliente, List<LineaCarrito> carrito,
                                                 List<PagoUi> pagos) {
        return new RegistrarVentaRequest(cliente == null ? null : cliente.id(), lineas(carrito), pagos(pagos));
    }

    // ================================================================ cotización

    /** Precio vigente por variante según la cotización. */
    public static Map<Long, BigDecimal> preciosVigentes(CotizacionResponse c) {
        Map<Long, BigDecimal> r = new LinkedHashMap<>();
        if (c != null && c.lineas() != null) {
            for (LineaCotizadaResponse l : c.lineas()) {
                if (l.idVariante() != null && l.precioUnitario() != null) {
                    r.put(l.idVariante(), l.precioUnitario());
                }
            }
        }
        return r;
    }

    /** Ids de variantes que ya no se pueden vender. */
    public static Set<Long> noDisponibles(CotizacionResponse c) {
        Set<Long> r = new HashSet<>();
        if (c != null && c.noDisponibles() != null) {
            c.noDisponibles().forEach(n -> r.add(n.idVariante()));
        }
        return r;
    }

    /**
     * Aviso por cada línea quitada: "Se quitó Latte Grande: la variante está inactiva".
     * Usa el nombre del carrito si el backend no manda descripción.
     */
    public static List<String> avisosNoDisponibles(CotizacionResponse c, List<LineaCarrito> carrito) {
        List<String> r = new ArrayList<>();
        if (c == null || c.noDisponibles() == null) {
            return r;
        }
        for (LineaNoDisponibleResponse n : c.noDisponibles()) {
            String nombre = carrito.stream().filter(l -> n.idVariante() != null && l.variante().id() == n.idVariante())
                    .map(l -> l.variante().nombreCompleto()).findFirst()
                    .orElse(n.descripcion() == null || n.descripcion().isBlank() ? "un producto" : n.descripcion());
            String motivo = n.motivo() == null || n.motivo().isBlank() ? "ya no está a la venta"
                    : minusculaInicial(n.motivo().strip());
            r.add("Se quitó " + nombre + " del carrito: " + motivo);
        }
        return r;
    }

    // ================================================================ errores

    /** Error del registro → lo que muestra {@code ModalCobro}. */
    public static ErrorCobro errorCobro(Throwable error) {
        Throwable real = Tareas.desenvolver(error);
        if (real instanceof StockInsuficienteException s) {
            return ErrorCobro.stockInsuficiente(s.getFaltantes().stream()
                    .map(f -> new ErrorCobro.Faltante(f.insumo(), f.requerido(), f.disponible(), f.unidad()))
                    .toList());
        }
        if (real instanceof NegocioException n) {
            String codigo = n.getCodigo() == null ? "" : n.getCodigo();
            return switch (codigo) {
                case CajaService.CAJA_CERRADA -> ErrorCobro.cajaCerrada(
                        "La caja de esta PC está cerrada. Ábrela para registrar la venta.");
                case CajaService.CAJA_NO_CONFIGURADA -> ErrorCobro.cajaCerrada(
                        "Esta PC aún no tiene una caja asignada. Elígela en Caja para vender.");
                // Un precio o producto cambió entre la cotización y el registro: volver a cotizar.
                case VentaService.PAGOS_NO_CUADRAN, VentaService.VARIANTE_NO_VENDIBLE -> ErrorCobro.otro(mensaje(n)
                        + "\nCancela y pulsa Cobrar otra vez para ver el carrito y el total vigentes.");
                default -> ErrorCobro.otro(mensaje(n));
            };
        }
        return ErrorCobro.otro("No se pudo registrar la venta. Revisa la conexión e inténtalo de nuevo.");
    }

    /** ¿El error indica que el estado de la caja cambió (hay que volver a consultarlo)? */
    public static boolean esErrorDeCaja(ErrorCobro e) {
        return e != null && e.tipo() == ErrorCobro.Tipo.CAJA_CERRADA;
    }

    private static String mensaje(NegocioException n) {
        return n.getDetalles().isEmpty() && n.getMessage() != null ? n.getMessage() : Errores.construirMensaje(n);
    }

    // ================================================================ caja

    /**
     * Motivo para bloquear el cobro según la caja de esta PC, o {@code null}
     * si se puede cobrar. Estado desconocido ({@code null}) no bloquea: el
     * backend valida igual al registrar.
     */
    public static String motivoCaja(EstadoCajaResponse e) {
        if (e == null || e.abierta()) {
            return null;
        }
        return e.configurada() ? "Abre la caja para vender" : "Elige la caja de esta PC para vender";
    }

    /** Texto del banner cuando la caja no permite cobrar. */
    public static String textoBannerCaja(EstadoCajaResponse e) {
        if (e == null || e.abierta()) {
            return null;
        }
        if (!e.configurada()) {
            return "Abre la caja para vender: esta PC aún no tiene una caja asignada. Puedes armar el pedido; "
                    + "para cobrar, elige y abre la caja.";
        }
        String nombre = e.caja() == null || e.caja().nombre() == null ? "La caja" : e.caja().nombre();
        return "Abre la caja para vender: " + nombre + " está cerrada. Puedes armar el pedido; para cobrar, abre la caja.";
    }

    // ================================================================ textos

    /** "Venta N.º 123 · 10:42". */
    public static String detalleExito(VentaResponse v) {
        if (v == null || v.id() == null) {
            return null;
        }
        return "Venta N.º " + v.id() + (v.fecha() == null ? "" : " · " + HORA.format(v.fecha()));
    }

    /** "1 venta" / "3 ventas" / "Sin ventas aún". */
    public static String textoCantidadVentas(long cantidad) {
        if (cantidad <= 0) {
            return "Sin ventas aún";
        }
        return cantidad == 1 ? "1 venta" : cantidad + " ventas";
    }

    /** Resumen de la venta en curso: "3 ítems · S/ 47.00". */
    public static String resumenCarrito(List<LineaCarrito> lineas) {
        int unidades = lineas.stream().mapToInt(LineaCarrito::cantidad).sum();
        BigDecimal total = lineas.stream().map(LineaCarrito::subtotal).reduce(BigDecimal.ZERO, BigDecimal::add);
        return (unidades == 1 ? "1 ítem" : unidades + " ítems") + " · " + Formato.moneda(total);
    }

    /** Cliente recién creado → opción del combo. */
    public static ClienteResumenResponse resumen(ClienteResponse c) {
        return c == null ? null
                : new ClienteResumenResponse(c.id(), c.tipoCliente(), c.nombreMostrado(), c.tipoDocumento(),
                        c.numeroDocumento());
    }

    private static String minusculaInicial(String s) {
        if (s.isEmpty() || (s.length() > 1 && Character.isUpperCase(s.charAt(1)))) {
            return s;
        }
        return Character.toLowerCase(s.charAt(0)) + s.substring(1);
    }
}
