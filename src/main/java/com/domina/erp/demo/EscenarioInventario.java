package com.domina.erp.demo;

import com.domina.erp.demo.DatosCafeteria.InsumoDemo;
import com.domina.erp.demo.DatosCafeteria.MermaDemo;
import com.domina.erp.inventario.dto.AjusteInventarioRequest;
import com.domina.erp.inventario.dto.MermaRequest;
import com.domina.erp.inventario.dto.MovimientoInventarioResponse;
import com.domina.erp.inventario.entity.TipoMovimiento;
import com.domina.erp.inventario.service.InventarioService;
import com.domina.erp.shared.exception.ReglaNegocioException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import java.util.function.Supplier;

/**
 * Mermas y ajustes de Alison (rol ALMACEN) con {@link InventarioService}, y al final las alertas:
 * un insumo sin stock y algunos por debajo del mínimo.
 */
@Component
@ConditionalOnProperty(name = ModoDemo.PROPIEDAD)
class EscenarioInventario {

    private static final Logger log = LoggerFactory.getLogger(EscenarioInventario.class);

    private final InventarioService inventarioService;
    private final ConsultasDemo consultas;
    private final FechasDemo fechas;
    private final Actuar actuar;

    private int mermas;
    private int ajustes;

    EscenarioInventario(InventarioService inventarioService, ConsultasDemo consultas, FechasDemo fechas,
                        Actuar actuar) {
        this.inventarioService = inventarioService;
        this.consultas = consultas;
        this.fechas = fechas;
        this.actuar = actuar;
    }

    /** Al cierre del día: a veces una merma; cada semana un ajuste de café y cada 10 días uno de azúcar. */
    void delDia(ContextoDemo ctx, LocalDate dia) {
        if (ctx.azar.nextDouble() < 0.35) {
            MermaDemo m = DatosCafeteria.MERMAS.get(ctx.azar.nextInt(DatosCafeteria.MERMAS.size()));
            merma(ctx, m.insumo(), BigDecimal.valueOf(m.cantidad()), m.motivo(), ctx.momento(dia, 20, 30));
        }
        long n = ChronoUnit.DAYS.between(ctx.primerDiaVentas(), dia);
        if (n % 7 == 6) {
            ajuste(ctx, "CAFE_CH", TipoMovimiento.AJUSTE_SALIDA, new BigDecimal("120"),
                    "Conteo semanal: diferencia por calibración del molino", ctx.momento(dia, 20, 40));
        }
        if (n % 10 == 9) {
            ajuste(ctx, "AZUCAR", TipoMovimiento.AJUSTE_ENTRADA, new BigDecimal("250"),
                    "Conteo físico: sobrante de azúcar", ctx.momento(dia, 20, 45));
        }
    }

    /** Deja {@code sinStock} en cero (merma) y los {@code bajos} a la mitad de su mínimo (ajuste de conteo). */
    void dejarAlertas(ContextoDemo ctx, String sinStock, Iterable<String> bajos, OffsetDateTime hora) {
        BigDecimal stock = consultas.stock(ctx.insumos.get(sinStock));
        if (stock.signum() > 0) {
            merma(ctx, sinStock, stock, "Lote vencido: se desechó todo el stock", hora);
        }
        for (String clave : bajos) {
            InsumoDemo i = DatosCafeteria.INSUMOS.stream().filter(x -> x.clave().equals(clave)).findFirst().orElseThrow();
            BigDecimal meta = i.minimo().divide(BigDecimal.valueOf(2), 0, RoundingMode.HALF_UP).max(BigDecimal.ONE);
            BigDecimal actual = consultas.stock(ctx.insumos.get(clave));
            int comparacion = actual.compareTo(meta);
            if (comparacion > 0) {
                ajuste(ctx, clave, TipoMovimiento.AJUSTE_SALIDA, actual.subtract(meta),
                        "Conteo físico: diferencia con el sistema", hora);
            } else if (actual.signum() == 0) {
                ajuste(ctx, clave, TipoMovimiento.AJUSTE_ENTRADA, meta, "Conteo físico: se encontró stock", hora);
            }
        }
    }

    int mermas() {
        return mermas;
    }

    int ajustes() {
        return ajustes;
    }

    private void merma(ContextoDemo ctx, String clave, BigDecimal cantidad, String motivo, OffsetDateTime hora) {
        if (registrar(ctx, hora, () -> inventarioService.registrarMerma(ctx.insumos.get(clave),
                new MermaRequest(cantidad, motivo)))) {
            mermas++;
        }
    }

    private void ajuste(ContextoDemo ctx, String clave, TipoMovimiento tipo, BigDecimal cantidad, String motivo,
                        OffsetDateTime hora) {
        if (registrar(ctx, hora, () -> inventarioService.registrarAjuste(ctx.insumos.get(clave),
                new AjusteInventarioRequest(tipo, cantidad, motivo)))) {
            ajustes++;
        }
    }

    private boolean registrar(ContextoDemo ctx, OffsetDateTime hora, Supplier<MovimientoInventarioResponse> accion) {
        try {
            MovimientoInventarioResponse m = actuar.como(ctx.usuario(DatosCafeteria.ALMACEN), accion);
            fechas.movimientoInventario(m.id(), hora);
            return true;
        } catch (ReglaNegocioException ex) {
            log.debug("Movimiento de inventario omitido: {}", ex.getMessage());
            return false;
        }
    }
}
