package com.domina.erp.demo;

import com.domina.erp.caja.dto.AperturaCajaRequest;
import com.domina.erp.caja.dto.CierreCajaRequest;
import com.domina.erp.caja.dto.MovimientoCajaRequest;
import com.domina.erp.caja.dto.MovimientoCajaResponse;
import com.domina.erp.caja.dto.SesionCajaResponse;
import com.domina.erp.caja.entity.TipoMovimientoCaja;
import com.domina.erp.caja.service.CajaService;
import com.domina.erp.seguridad.dto.UsuarioSesionResponse;
import com.domina.erp.shared.exception.ReglaNegocioException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

/**
 * Sesiones de caja con {@link CajaService}: abrir con monto inicial, ingresos/egresos manuales y
 * cierre con el efectivo contado (diferencias pequeñas con observación cuando no cuadra).
 */
@Component
@ConditionalOnProperty(name = ModoDemo.PROPIEDAD)
class EscenarioCaja {

    private static final Logger log = LoggerFactory.getLogger(EscenarioCaja.class);

    private static final List<String> DIFERENCIAS = List.of("-2.00", "-1.00", "-0.50", "0.50", "1.00", "-5.00");

    private final CajaService cajaService;
    private final FechasDemo fechas;
    private final Actuar actuar;

    private int sesiones;
    private int movimientos;
    private int conDiferencia;

    EscenarioCaja(CajaService cajaService, FechasDemo fechas, Actuar actuar) {
        this.cajaService = cajaService;
        this.fechas = fechas;
        this.actuar = actuar;
    }

    Long abrir(UsuarioSesionResponse usuario, Long idCaja, BigDecimal montoInicial, OffsetDateTime hora) {
        SesionCajaResponse sesion = actuar.enCaja(usuario, idCaja,
                () -> cajaService.abrir(new AperturaCajaRequest(montoInicial)));
        fechas.aperturaSesion(sesion.id(), hora);
        sesiones++;
        return sesion.id();
    }

    /** Ingreso o egreso manual; un egreso que dejaría el efectivo en negativo se omite. */
    void movimiento(UsuarioSesionResponse usuario, Long idCaja, TipoMovimientoCaja tipo, BigDecimal monto,
                    String motivo, OffsetDateTime hora) {
        try {
            MovimientoCajaResponse m = actuar.enCaja(usuario, idCaja,
                    () -> cajaService.registrarMovimiento(new MovimientoCajaRequest(tipo, monto, motivo)));
            fechas.movimientoCaja(m.id(), hora);
            movimientos++;
        } catch (ReglaNegocioException ex) {
            log.debug("Movimiento de caja omitido: {}", ex.getMessage());
        }
    }

    /** Cierra la sesión: 70 % cuadra exacto; el resto con una diferencia pequeña y su explicación. */
    void cerrar(ContextoDemo ctx, UsuarioSesionResponse usuario, Long idCaja, Long idSesion, OffsetDateTime hora) {
        actuar.enCaja(usuario, idCaja, () -> {
            BigDecimal esperado = cajaService.sesionActual().orElseThrow().montoEsperado();
            BigDecimal diferencia = BigDecimal.ZERO;
            String observacion = null;
            if (ctx.azar.nextDouble() >= 0.7) {
                diferencia = new BigDecimal(DIFERENCIAS.get(ctx.azar.nextInt(DIFERENCIAS.size())));
                if (esperado.add(diferencia).signum() < 0) {
                    diferencia = BigDecimal.ZERO;
                } else {
                    observacion = diferencia.signum() < 0
                            ? "Faltante de S/ " + diferencia.negate() + " al cierre: posible error al dar vuelto"
                            : "Sobrante de S/ " + diferencia + ": un cliente no esperó su vuelto";
                    conDiferencia++;
                }
            }
            cajaService.cerrar(new CierreCajaRequest(esperado.add(diferencia), observacion));
            return null;
        });
        fechas.cierreSesion(idSesion, hora);
    }

    int sesiones() {
        return sesiones;
    }

    int movimientos() {
        return movimientos;
    }

    int conDiferencia() {
        return conDiferencia;
    }
}
