package com.domina.erp.demo;

import com.domina.erp.seguridad.dto.UsuarioSesionResponse;
import com.domina.erp.shared.exception.ReglaNegocioException;
import com.domina.erp.ventas.dto.CotizacionResponse;
import com.domina.erp.ventas.dto.LineaVentaRequest;
import com.domina.erp.ventas.dto.PagoRequest;
import com.domina.erp.ventas.dto.RegistrarVentaRequest;
import com.domina.erp.ventas.dto.VentaResponse;
import com.domina.erp.ventas.service.VentaService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/**
 * Ventas con el flujo normal del POS ({@link VentaService#registrar}): precio vigente, descuento de
 * stock por receta y costo unitario (V4) guardado en cada SALIDA_VENTA. Carrito de 1–3 productos
 * según su popularidad; pago en efectivo (con vuelto), Yape, Plin, tarjeta (con n.º de operación)
 * o mixto; a veces con cliente.
 */
@Component
@ConditionalOnProperty(name = ModoDemo.PROPIEDAD)
class EscenarioVentas {

    private static final Logger log = LoggerFactory.getLogger(EscenarioVentas.class);
    private static final int INTENTOS = 3;

    private final VentaService ventaService;
    private final FechasDemo fechas;
    private final Actuar actuar;

    private int registradas;
    private int omitidas;
    private BigDecimal total = BigDecimal.ZERO;

    EscenarioVentas(VentaService ventaService, FechasDemo fechas, Actuar actuar) {
        this.ventaService = ventaService;
        this.fechas = fechas;
        this.actuar = actuar;
    }

    /** Registra una venta en la caja indicada; si falta stock prueba otro carrito (hasta 3 veces). */
    void vender(ContextoDemo ctx, UsuarioSesionResponse cajero, Long idCaja, OffsetDateTime hora) {
        Random azar = ctx.azar;
        Long idCliente = azar.nextDouble() < 0.18 ? ctx.clientes.get(azar.nextInt(ctx.clientes.size())) : null;
        for (int intento = 0; intento < INTENTOS; intento++) {
            List<LineaVentaRequest> lineas = carrito(ctx);
            try {
                VentaResponse venta = actuar.enCaja(cajero, idCaja, () -> {
                    CotizacionResponse cotizacion = ventaService.cotizar(lineas);
                    if (!cotizacion.noDisponibles().isEmpty()) {
                        throw new ReglaNegocioException("VARIANTE_NO_VENDIBLE", "Carrito con productos no vendibles");
                    }
                    return ventaService.registrar(new RegistrarVentaRequest(idCliente, lineas,
                            pagos(ctx, cotizacion.total())));
                });
                fechas.venta(venta.id(), hora);
                registradas++;
                total = total.add(venta.total());
                return;
            } catch (ReglaNegocioException ex) {
                log.debug("Carrito descartado ({}): {}", ex.getCodigo(), ex.getMessage());
            }
        }
        omitidas++;
    }

    int registradas() {
        return registradas;
    }

    int omitidas() {
        return omitidas;
    }

    BigDecimal total() {
        return total;
    }

    // ------------------------------------------------------------------ carrito y pagos

    private List<LineaVentaRequest> carrito(ContextoDemo ctx) {
        Random azar = ctx.azar;
        double r = azar.nextDouble();
        int productos = r < 0.6 ? 1 : r < 0.9 ? 2 : 3;
        Set<Long> elegidas = new LinkedHashSet<>();
        for (int i = 0; i < productos; i++) {
            ContextoDemo.ProductoVendible p = elegirProducto(ctx);
            elegidas.add(p.variantes().get(azar.nextInt(p.variantes().size())));
        }
        List<LineaVentaRequest> lineas = new ArrayList<>();
        for (Long id : elegidas) {
            lineas.add(new LineaVentaRequest(id, azar.nextDouble() < 0.12 ? 2 : 1));
        }
        return lineas;
    }

    private ContextoDemo.ProductoVendible elegirProducto(ContextoDemo ctx) {
        int suma = ctx.vendibles.stream().mapToInt(ContextoDemo.ProductoVendible::peso).sum();
        int x = ctx.azar.nextInt(suma);
        for (ContextoDemo.ProductoVendible p : ctx.vendibles) {
            x -= p.peso();
            if (x < 0) {
                return p;
            }
        }
        return ctx.vendibles.get(0);
    }

    /** Efectivo 45 %, Yape 25 %, Plin 10 %, tarjeta 12 % y mixto (efectivo + Yape) 8 %. */
    private List<PagoRequest> pagos(ContextoDemo ctx, BigDecimal total) {
        double r = ctx.azar.nextDouble();
        if (r < 0.45) {
            return List.of(efectivo(ctx, total));
        }
        if (r < 0.70) {
            return List.of(new PagoRequest(ctx.yape, total, null, operacion(ctx, 8)));
        }
        if (r < 0.80) {
            return List.of(new PagoRequest(ctx.plin, total, null, operacion(ctx, 8)));
        }
        if (r < 0.92 || total.compareTo(BigDecimal.valueOf(4)) < 0) {
            return List.of(new PagoRequest(ctx.tarjeta, total, null, operacion(ctx, 6)));
        }
        BigDecimal enEfectivo = total.divide(BigDecimal.valueOf(2), 0, RoundingMode.DOWN).setScale(2);
        return List.of(efectivo(ctx, enEfectivo),
                new PagoRequest(ctx.yape, total.subtract(enEfectivo), null, operacion(ctx, 8)));
    }

    /** 30 % exacto; si no, con un billete o monto redondo mayor (el Service calcula el vuelto). */
    private PagoRequest efectivo(ContextoDemo ctx, BigDecimal monto) {
        BigDecimal recibido = null;
        if (ctx.azar.nextDouble() >= 0.3) {
            List<BigDecimal> opciones = new ArrayList<>();
            for (int billete : new int[]{5, 10, 20, 50, 100}) {
                BigDecimal b = BigDecimal.valueOf(billete);
                BigDecimal redondo = monto.divide(b, 0, RoundingMode.CEILING).multiply(b);
                if (redondo.compareTo(monto) > 0 && !opciones.contains(redondo)) {
                    opciones.add(redondo);
                }
            }
            if (!opciones.isEmpty()) {
                recibido = opciones.get(ctx.azar.nextInt(Math.min(3, opciones.size()))).setScale(2);
            }
        }
        return new PagoRequest(ctx.efectivo, monto, recibido, null);
    }

    private static String operacion(ContextoDemo ctx, int digitos) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < digitos; i++) {
            sb.append(ctx.azar.nextInt(10));
        }
        return sb.toString();
    }
}
