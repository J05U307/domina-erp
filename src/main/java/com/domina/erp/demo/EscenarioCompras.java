package com.domina.erp.demo;

import com.domina.erp.compras.dto.CompraRequest;
import com.domina.erp.compras.dto.CompraResponse;
import com.domina.erp.compras.dto.LineaCompraRequest;
import com.domina.erp.compras.entity.TipoComprobante;
import com.domina.erp.compras.service.CompraService;
import com.domina.erp.demo.DatosCafeteria.InsumoDemo;
import com.domina.erp.demo.DatosCafeteria.ProveedorDemo;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;

/**
 * Compras de Luis (rol COMPRAS) creadas y CONFIRMADAS con {@link CompraService}: así suben el stock y
 * el costo promedio ponderado real. Precios con leve alza en el periodo y ruido de ±4 %.
 *
 * <p>Reposición: cada proveedor visita cada {@code cadaDias}; se repone hasta un objetivo que se
 * ajusta al consumo observado desde la visita anterior (×1.8 + mínimo), si el stock bajó del 75 %
 * del objetivo.
 */
@Component
@ConditionalOnProperty(name = ModoDemo.PROPIEDAD)
class EscenarioCompras {

    private final CompraService compraService;
    private final ConsultasDemo consultas;
    private final FechasDemo fechas;
    private final Actuar actuar;

    /** Stock tras la última visita de su proveedor (para estimar el consumo del intervalo). */
    private final Map<String, BigDecimal> stockTrasVisita = new HashMap<>();
    private final Map<String, Integer> correlativos = new HashMap<>();
    private int confirmadas;
    private int borradores;

    EscenarioCompras(CompraService compraService, ConsultasDemo consultas, FechasDemo fechas, Actuar actuar) {
        this.compraService = compraService;
        this.consultas = consultas;
        this.fechas = fechas;
        this.actuar = actuar;
    }

    /** Compras del día (antes de abrir la caja): la inicial de cada proveedor y luego sus visitas. */
    void delDia(ContextoDemo ctx, LocalDate dia, OffsetDateTime limite) {
        int indice = (int) ChronoUnit.DAYS.between(ctx.primerDiaCompras(), dia);
        List<ProveedorDemo> proveedores = DatosCafeteria.PROVEEDORES;
        for (int i = 0; i < proveedores.size(); i++) {
            ProveedorDemo p = proveedores.get(i);
            OffsetDateTime hora = ctx.momento(dia, 6, 40 + i * 3);
            if (limite != null && !hora.isBefore(limite)) {
                continue;
            }
            if (indice == i) {
                comprar(ctx, p, dia, hora, insumo -> true, true);
            } else if (indice >= proveedores.size() && indice % p.cadaDias() == i % p.cadaDias()) {
                comprar(ctx, p, dia, hora, insumo -> true, false);
            }
        }
    }

    /** Hoy, antes de dejar las alertas: repone lo que quedó en el mínimo o debajo (salvo {@code excluir}). */
    void reponerBajos(ContextoDemo ctx, OffsetDateTime hora, Set<String> excluir) {
        for (ProveedorDemo p : DatosCafeteria.PROVEEDORES) {
            comprar(ctx, p, ctx.hoy, hora, i -> !excluir.contains(i.clave())
                    && stock(ctx, i).compareTo(i.minimo().multiply(new BigDecimal("1.2"))) <= 0, false);
        }
    }

    /** Dos compras en borrador (EN_PROCESO): una de ayer y otra de hoy, sin confirmar. */
    void borradores(ContextoDemo ctx, OffsetDateTime hoyHora) {
        borrador(ctx, "DISTRIB", ctx.hoy.minusDays(1), ctx.momento(ctx.hoy.minusDays(1), 16, 30),
                List.of("JAR_AVE", "MATCHA", "LECHE_ALM"));
        borrador(ctx, "ENVASES", ctx.hoy, hoyHora, List.of("VASO_FRIO", "TAPA"));
    }

    int confirmadas() {
        return confirmadas;
    }

    int borradores() {
        return borradores;
    }

    // ------------------------------------------------------------------ interno

    private void comprar(ContextoDemo ctx, ProveedorDemo p, LocalDate dia, OffsetDateTime hora,
                         Predicate<InsumoDemo> filtro, boolean inicial) {
        List<LineaCompraRequest> lineas = new ArrayList<>();
        for (InsumoDemo i : DatosCafeteria.INSUMOS) {
            if (!i.proveedor().equals(p.clave()) || !filtro.test(i)) {
                continue;
            }
            BigDecimal actual = stock(ctx, i);
            BigDecimal objetivo = objetivo(i, actual);
            stockTrasVisita.put(i.clave(), actual);
            if (!inicial && actual.compareTo(objetivo.multiply(new BigDecimal("0.75"))) >= 0) {
                continue;
            }
            BigDecimal unidades = objetivo.subtract(actual).divide(i.factorCompra(), 0, RoundingMode.CEILING);
            if (unidades.signum() <= 0) {
                continue;
            }
            lineas.add(new LineaCompraRequest(ctx.insumos.get(i.clave()), ctx.unidades.get(i.unidadCompra()),
                    unidades, precio(ctx, i, dia)));
            stockTrasVisita.put(i.clave(), actual.add(unidades.multiply(i.factorCompra())));
        }
        if (lineas.isEmpty()) {
            return;
        }
        CompraResponse compra = actuar.como(ctx.usuario(DatosCafeteria.COMPRAS), () -> {
            CompraResponse creada = compraService.crear(request(ctx, p, dia, lineas));
            return compraService.confirmar(creada.id());
        });
        fechas.compra(compra.id(), hora);
        confirmadas++;
    }

    private void borrador(ContextoDemo ctx, String clave, LocalDate dia, OffsetDateTime hora, List<String> claves) {
        ProveedorDemo p = DatosCafeteria.PROVEEDORES.stream().filter(x -> x.clave().equals(clave)).findFirst()
                .orElseThrow();
        List<LineaCompraRequest> lineas = new ArrayList<>();
        for (InsumoDemo i : DatosCafeteria.INSUMOS) {
            if (claves.contains(i.clave())) {
                BigDecimal unidades = i.objetivo().divide(i.factorCompra(), 0, RoundingMode.CEILING);
                lineas.add(new LineaCompraRequest(ctx.insumos.get(i.clave()), ctx.unidades.get(i.unidadCompra()),
                        unidades, precio(ctx, i, dia)));
            }
        }
        CompraResponse compra = actuar.como(ctx.usuario(DatosCafeteria.COMPRAS),
                () -> compraService.crear(new CompraRequest(ctx.proveedores.get(clave), dia, null, null, lineas)));
        fechas.compra(compra.id(), hora);
        borradores++;
    }

    private CompraRequest request(ContextoDemo ctx, ProveedorDemo p, LocalDate dia, List<LineaCompraRequest> lineas) {
        int n = correlativos.merge(p.clave(), 1, Integer::sum);
        TipoComprobante tipo = p.boleta() ? TipoComprobante.BOLETA : TipoComprobante.FACTURA;
        String numero = (p.boleta() ? "B001-" : "F001-") + String.format("%06d", 1200 + n * 7 + p.cadaDias());
        return new CompraRequest(ctx.proveedores.get(p.clave()), dia, tipo, numero, lineas);
    }

    /** Objetivo de stock: el del catálogo o más si el consumo del último intervalo lo pide. */
    private BigDecimal objetivo(InsumoDemo i, BigDecimal actual) {
        BigDecimal anterior = stockTrasVisita.get(i.clave());
        if (anterior == null) {
            return i.objetivo();
        }
        BigDecimal consumo = anterior.subtract(actual).max(BigDecimal.ZERO);
        return i.objetivo().max(consumo.multiply(new BigDecimal("1.8")).add(i.minimo()));
    }

    /** Precio por unidad de compra: hasta +3 % a lo largo del periodo y ruido de ±4 %. */
    private BigDecimal precio(ContextoDemo ctx, InsumoDemo i, LocalDate dia) {
        double avance = (double) ChronoUnit.DAYS.between(ctx.primerDiaCompras(), dia) / ctx.diasCompras;
        double factor = 1 + 0.03 * avance + (ctx.azar.nextDouble() * 0.08 - 0.04);
        return i.costo().multiply(BigDecimal.valueOf(factor)).setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal stock(ContextoDemo ctx, InsumoDemo i) {
        return consultas.stock(ctx.insumos.get(i.clave()));
    }
}
