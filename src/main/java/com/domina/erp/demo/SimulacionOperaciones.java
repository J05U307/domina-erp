package com.domina.erp.demo;

import com.domina.erp.caja.entity.TipoMovimientoCaja;
import com.domina.erp.seguridad.dto.UsuarioSesionResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/**
 * Recorre los días en orden (para que stock y costo promedio evolucionen como en la realidad):
 * <ol>
 *   <li>06:40 compras del día (iniciales los primeros días; luego visitas de reposición).</li>
 *   <li>07:30 abre "Caja principal" (Josue) y 08:00 "Barra" (Alison, administradora).</li>
 *   <li>Ventas e ingresos/egresos de caja en orden de hora, más en 8–10 h y 13–15 h.</li>
 *   <li>20:30 mermas/ajustes; 21:00 cierre de cada caja.</li>
 * </ol>
 * Hoy solo se registra hasta unos minutos antes de la hora real; "Caja principal" queda ABIERTA y
 * "Barra" no se abre. Al final se reponen los insumos que quedaron bajos, se dejan las alertas y
 * dos compras en borrador.
 */
@Component
@ConditionalOnProperty(name = ModoDemo.PROPIEDAD)
class SimulacionOperaciones {

    private static final Logger log = LoggerFactory.getLogger(SimulacionOperaciones.class);

    /** Peso de cada hora de 7 a 20 (picos de 8–10 y 13–15 h). */
    private static final int[] PESO_HORA = {1, 6, 6, 4, 2, 3, 6, 5, 3, 3, 3, 3, 2, 1};

    private final EscenarioCompras compras;
    private final EscenarioCaja caja;
    private final EscenarioVentas ventas;
    private final EscenarioInventario inventario;

    SimulacionOperaciones(EscenarioCompras compras, EscenarioCaja caja, EscenarioVentas ventas,
                          EscenarioInventario inventario) {
        this.compras = compras;
        this.caja = caja;
        this.ventas = ventas;
        this.inventario = inventario;
    }

    private record Evento(OffsetDateTime hora, Runnable accion) {
    }

    void simular(ContextoDemo ctx) {
        UsuarioSesionResponse josue = ctx.usuario(DatosCafeteria.CAJERO);
        UsuarioSesionResponse admin = ctx.usuario(DatosCafeteria.ADMIN_DEMO);
        OffsetDateTime limite = ctx.limiteHoy();

        for (LocalDate dia = ctx.primerDiaCompras(); !dia.isAfter(ctx.hoy); dia = dia.plusDays(1)) {
            boolean hoy = ctx.esHoy(dia);
            compras.delDia(ctx, dia, hoy ? limite : null);
            if (dia.isBefore(ctx.primerDiaVentas())) {
                continue;
            }
            OffsetDateTime aperturaPrincipal = ctx.momento(dia, 7, 30);
            if (hoy && !aperturaPrincipal.isBefore(limite)) {
                aperturaPrincipal = limite.minusMinutes(1);
            }
            Long sesionPrincipal = caja.abrir(josue, ctx.cajaPrincipal, montoInicial(ctx, 200), aperturaPrincipal);
            Long sesionBarra = hoy ? null : caja.abrir(admin, ctx.cajaBarra, montoInicial(ctx, 100),
                    ctx.momento(dia, 8, 0));

            List<Evento> eventos = new ArrayList<>();
            planificarVentas(ctx, dia, aperturaPrincipal, hoy ? limite : null, sesionBarra != null, josue, admin,
                    eventos);
            planificarCaja(ctx, dia, josue, ctx.cajaPrincipal, eventos);
            if (sesionBarra != null) {
                planificarCaja(ctx, dia, admin, ctx.cajaBarra, eventos);
            }
            eventos.stream()
                    .filter(e -> !hoy || e.hora().isBefore(limite))
                    .sorted(Comparator.comparing(Evento::hora))
                    .forEach(e -> e.accion().run());

            if (hoy) {
                break;
            }
            inventario.delDia(ctx, dia);
            caja.cerrar(ctx, josue, ctx.cajaPrincipal, sesionPrincipal, ctx.momento(dia, 21, ctx.azar.nextInt(10)));
            caja.cerrar(ctx, admin, ctx.cajaBarra, sesionBarra, ctx.momento(dia, 21, 5 + ctx.azar.nextInt(10)));
            if (dia.getDayOfMonth() == 1 || dia.equals(ctx.primerDiaVentas())) {
                log.info("Simulando {}… ({} ventas hasta ahora)", dia, ventas.registradas());
            }
        }

        OffsetDateTime fin = ctx.ahora.toOffsetDateTime();
        Set<String> alertas = new HashSet<>(DatosCafeteria.BAJO_STOCK);
        alertas.add(DatosCafeteria.SIN_STOCK);
        compras.reponerBajos(ctx, fin.minusMinutes(4), alertas);
        inventario.dejarAlertas(ctx, DatosCafeteria.SIN_STOCK, DatosCafeteria.BAJO_STOCK, fin.minusMinutes(3));
        compras.borradores(ctx, fin.minusMinutes(2));
    }

    // ------------------------------------------------------------------ planificación de un día

    private void planificarVentas(ContextoDemo ctx, LocalDate dia, OffsetDateTime aperturaPrincipal,
                                  OffsetDateTime limite, boolean barraAbierta, UsuarioSesionResponse josue,
                                  UsuarioSesionResponse admin, List<Evento> eventos) {
        Random azar = ctx.azar;
        boolean finDeSemana = dia.getDayOfWeek() == DayOfWeek.SATURDAY || dia.getDayOfWeek() == DayOfWeek.SUNDAY
                || dia.getDayOfWeek() == DayOfWeek.FRIDAY;
        int cantidad = 15 + azar.nextInt(16) + (finDeSemana ? 6 + azar.nextInt(5) : 0);
        OffsetDateTime aperturaBarra = ctx.momento(dia, 8, 0);
        for (int i = 0; i < cantidad; i++) {
            OffsetDateTime hora = horaDeVenta(ctx, dia);
            if (hora.isBefore(aperturaPrincipal)) {
                hora = aperturaPrincipal.plusMinutes(1 + azar.nextInt(20));
            }
            if (limite != null && !hora.isBefore(limite)) {
                continue; // hoy: solo lo que ya "pasó" según la hora real
            }
            boolean enBarra = barraAbierta && !hora.isBefore(aperturaBarra) && azar.nextDouble() < 0.35;
            Long idCaja = enBarra ? ctx.cajaBarra : ctx.cajaPrincipal;
            UsuarioSesionResponse titular = enBarra ? admin : josue;
            UsuarioSesionResponse apoyo = enBarra ? josue : admin;
            UsuarioSesionResponse cajero = azar.nextDouble() < 0.85 ? titular : apoyo;
            OffsetDateTime h = hora;
            eventos.add(new Evento(h, () -> ventas.vender(ctx, cajero, idCaja, h)));
        }
    }

    /** A veces un ingreso de sencillo (10–11 h) y/o un egreso menor (11–18 h). */
    private void planificarCaja(ContextoDemo ctx, LocalDate dia, UsuarioSesionResponse usuario, Long idCaja,
                                List<Evento> eventos) {
        Random azar = ctx.azar;
        if (azar.nextDouble() < 0.2) {
            OffsetDateTime h = ctx.momento(dia, 10, azar.nextInt(60));
            BigDecimal monto = BigDecimal.valueOf(azar.nextBoolean() ? 50 : 100);
            eventos.add(new Evento(h, () -> caja.movimiento(usuario, idCaja, TipoMovimientoCaja.INGRESO, monto,
                    "Sencillo para cambio", h)));
        }
        if (azar.nextDouble() < 0.45) {
            OffsetDateTime h = ctx.momento(dia, 11 + azar.nextInt(7), azar.nextInt(60));
            BigDecimal monto = BigDecimal.valueOf(8 + azar.nextInt(23));
            String motivo = DatosCafeteria.MOTIVOS_EGRESO.get(azar.nextInt(DatosCafeteria.MOTIVOS_EGRESO.size()));
            eventos.add(new Evento(h, () -> caja.movimiento(usuario, idCaja, TipoMovimientoCaja.EGRESO, monto,
                    motivo, h)));
        }
    }

    private static OffsetDateTime horaDeVenta(ContextoDemo ctx, LocalDate dia) {
        int suma = 0;
        for (int p : PESO_HORA) {
            suma += p;
        }
        int x = ctx.azar.nextInt(suma);
        int hora = 7;
        for (int i = 0; i < PESO_HORA.length; i++) {
            x -= PESO_HORA[i];
            if (x < 0) {
                hora = 7 + i;
                break;
            }
        }
        int minuto = hora == 7 ? 31 + ctx.azar.nextInt(29) : ctx.azar.nextInt(60);
        return ctx.momento(dia, hora, minuto).plusSeconds(ctx.azar.nextInt(60));
    }

    private static BigDecimal montoInicial(ContextoDemo ctx, int base) {
        int[] variantes = {base, base, base + 50, base - 50};
        return BigDecimal.valueOf(variantes[ctx.azar.nextInt(variantes.length)]).setScale(2);
    }

    int ventasRegistradas() {
        return ventas.registradas();
    }
}
