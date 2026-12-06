package com.domina.erp.reportes.service;

import com.domina.erp.caja.entity.EstadoSesionCaja;
import com.domina.erp.caja.entity.SesionCaja;
import com.domina.erp.caja.service.CajaService;
import com.domina.erp.compras.entity.EstadoCompra;
import com.domina.erp.inventario.entity.Insumo;
import com.domina.erp.inventario.entity.TipoMovimiento;
import com.domina.erp.reportes.dto.FiltroReporte;
import com.domina.erp.reportes.dto.InicioAdminResponse;
import com.domina.erp.reportes.dto.ReporteComprasResponse;
import com.domina.erp.reportes.dto.ReporteInventarioResponse;
import com.domina.erp.reportes.dto.ReporteInventarioResponse.EstadoStock;
import com.domina.erp.reportes.dto.ReporteVentasResponse;
import com.domina.erp.reportes.repository.ConsultasReporte;
import com.domina.erp.reportes.repository.ConsultasReporte.FilaCompra;
import com.domina.erp.reportes.repository.ConsultasReporte.FilaConsumo;
import com.domina.erp.reportes.repository.ConsultasReporte.FilaGrupo;
import com.domina.erp.reportes.repository.ConsultasReporte.FilaLinea;
import com.domina.erp.reportes.repository.ConsultasReporte.FilaMovimiento;
import com.domina.erp.reportes.repository.ConsultasReporte.FilaReceta;
import com.domina.erp.reportes.repository.ConsultasReporte.FilaVenta;
import com.domina.erp.seguridad.Roles;
import com.domina.erp.seguridad.entity.Usuario;
import com.domina.erp.shared.exception.ValidacionException;
import com.domina.erp.shared.session.SesionUsuario;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Reportes de solo lectura (CU-17/CU-18, doc 7 §22). Solo ventas y compras CONFIRMADAS; fechas por
 * día inclusivas en la zona del sistema; montos escala 2 HALF_UP.
 * <ul>
 *   <li>Permisos: ventas e Inicio → ADMINISTRADOR; inventario → ADMINISTRADOR o ALMACEN;
 *       compras → ADMINISTRADOR o COMPRAS. Otro rol → {@code SIN_PERMISO}.</li>
 *   <li>Costo de venta = Σ cantidad descontada (SALIDA_VENTA) × costo unitario guardado.
 *       Sin costo guardado (movimientos sin costo guardado) se usa el costo promedio actual y se marca
 *       {@code estimada}.</li>
 *   <li>Por día y por hora se agrupa aquí (zona del sistema): ver {@link ConsultasReporte}.</li>
 * </ul>
 */
@Service
public class ReporteService {

    private static final Logger log = LoggerFactory.getLogger(ReporteService.class);

    private static final int ESCALA_MONTO = 2;
    private static final int ESCALA_CALCULO = 10;
    private static final RoundingMode REDONDEO = RoundingMode.HALF_UP;
    private static final BigDecimal CERO = BigDecimal.ZERO.setScale(ESCALA_MONTO);
    private static final BigDecimal CIEN = new BigDecimal("100");
    private static final int TOP_INICIO = 5;
    private static final long MAX_DIAS = 3660;

    private final ConsultasReporte consultas;
    private final CajaService cajaService;
    private final SesionUsuario sesionUsuario;

    public ReporteService(ConsultasReporte consultas, CajaService cajaService, SesionUsuario sesionUsuario) {
        this.consultas = consultas;
        this.cajaService = cajaService;
        this.sesionUsuario = sesionUsuario;
    }

    // ------------------------------------------------------------------ ventas

    @Transactional(readOnly = true)
    public ReporteVentasResponse reporteVentas(FiltroReporte filtro) {
        sesionUsuario.requerirRol(Roles.ADMINISTRADOR);
        validar(filtro);
        OffsetDateTime desde = inicioDelDia(filtro.desde());
        OffsetDateTime hasta = inicioDelDia(filtro.hasta().plusDays(1));
        Long idCaja = filtro.idCaja();

        Analisis a = analizar(desde, hasta, idCaja);

        List<ReporteVentasResponse.MedioPago> medios = consultas.porMedioPago(desde, hasta, idCaja).stream()
                .map(m -> new ReporteVentasResponse.MedioPago(m.medio(), m.tipo(), monto(m.total()), m.cantidad()))
                .sorted(Comparator.comparing(ReporteVentasResponse.MedioPago::total).reversed()
                        .thenComparing(ReporteVentasResponse.MedioPago::medio))
                .toList();
        List<ReporteVentasResponse.Cajero> cajeros = consultas.porCajero(desde, hasta, idCaja).stream()
                .map(g -> new ReporteVentasResponse.Cajero(g.id(), g.nombre(), monto(g.total()), g.cantidad(),
                        promedio(g.total(), g.cantidad())))
                .sorted(Comparator.comparing(ReporteVentasResponse.Cajero::total).reversed()
                        .thenComparing(ReporteVentasResponse.Cajero::cajero))
                .toList();
        List<ReporteVentasResponse.Caja> cajas = consultas.porCaja(desde, hasta, idCaja).stream()
                .map(g -> new ReporteVentasResponse.Caja(g.id(), g.nombre(), monto(g.total()), g.cantidad()))
                .sorted(Comparator.comparing(ReporteVentasResponse.Caja::total).reversed()
                        .thenComparing(ReporteVentasResponse.Caja::caja))
                .toList();
        List<ReporteVentasResponse.Sesion> sesiones = consultas.sesiones(desde, hasta, idCaja).stream()
                .map(this::toSesion)
                .toList();

        log.info("Reporte de ventas {}..{} caja={}: {} ventas, total={}, ganancia={}{}", filtro.desde(),
                filtro.hasta(), idCaja, a.kpis.cantidadVentas(), a.kpis.total(), a.kpis.ganancia(),
                a.kpis.gananciaEstimada() ? " (estimada)" : "");
        return new ReporteVentasResponse(filtro.desde(), filtro.hasta(), a.kpis,
                porDia(a.ventas, filtro.desde(), filtro.hasta()),
                medios,
                a.productos,
                porCategoria(a.productos),
                cajeros,
                cajas,
                porHora(a.ventas),
                sesiones);
    }

    /** Ventas del rango con KPIs y productos (costo repartido por línea). */
    private Analisis analizar(OffsetDateTime desde, OffsetDateTime hasta, Long idCaja) {
        List<FilaVenta> ventas = consultas.ventas(desde, hasta, idCaja);
        List<FilaLinea> lineas = consultas.lineas(desde, hasta, idCaja);
        List<FilaConsumo> consumos = ventas.isEmpty() ? List.of() : consultas.consumos(desde, hasta, idCaja);

        Map<Long, List<FilaLinea>> lineasPorVenta = new HashMap<>();
        Map<Long, Acumulado> porVariante = new LinkedHashMap<>();
        BigDecimal unidades = BigDecimal.ZERO;
        for (FilaLinea l : lineas) {
            lineasPorVenta.computeIfAbsent(l.idVenta(), k -> new ArrayList<>()).add(l);
            Acumulado acc = porVariante.computeIfAbsent(l.idVariante(), k -> new Acumulado(l));
            acc.unidades = acc.unidades.add(l.cantidad());
            acc.importe = acc.importe.add(l.subtotal());
            unidades = unidades.add(l.cantidad());
        }

        Map<Long, Map<Long, BigDecimal>> teorico = new HashMap<>();
        if (!porVariante.isEmpty()) {
            for (FilaReceta r : consultas.consumoTeorico(porVariante.keySet())) {
                teorico.computeIfAbsent(r.idVariante(), k -> new HashMap<>()).merge(r.idInsumo(), r.cantidad(), BigDecimal::add);
            }
        }

        BigDecimal costoTotal = BigDecimal.ZERO;
        boolean estimada = false;
        for (FilaConsumo c : consumos) {
            boolean sinCosto = c.costoUnitario() == null;
            BigDecimal unitario = sinCosto ? nulo(c.costoPromedio()) : c.costoUnitario();
            BigDecimal costo = c.cantidad().multiply(unitario);
            costoTotal = costoTotal.add(costo);
            estimada |= sinCosto;
            repartir(costo, sinCosto, c.idInsumo(), lineasPorVenta.getOrDefault(c.idVenta(), List.of()), teorico,
                    porVariante);
        }

        BigDecimal total = BigDecimal.ZERO;
        for (FilaVenta v : ventas) {
            total = total.add(v.total());
        }
        BigDecimal totalMonto = monto(total);
        BigDecimal costo = monto(costoTotal);
        BigDecimal ganancia = totalMonto.subtract(costo);
        ReporteVentasResponse.Kpis kpis = new ReporteVentasResponse.Kpis(totalMonto, ventas.size(),
                promedio(total, ventas.size()), legible(unidades), costo, ganancia, porcentaje(ganancia, totalMonto), estimada);

        List<ReporteVentasResponse.Producto> productos = porVariante.entrySet().stream()
                .map(e -> e.getValue().toProducto(e.getKey()))
                .sorted(Comparator.comparing(ReporteVentasResponse.Producto::unidades).reversed()
                        .thenComparing(Comparator.comparing(ReporteVentasResponse.Producto::importe).reversed())
                        .thenComparing(ReporteVentasResponse.Producto::producto)
                        .thenComparing(ReporteVentasResponse.Producto::variante))
                .toList();
        return new Analisis(ventas, kpis, productos);
    }

    /**
     * Reparte el costo de un insumo de la venta entre sus líneas según el consumo teórico (receta o
     * reventa vigente). Si ninguna línea lo consume (la receta cambió), por importe; si todo es 0,
     * en partes iguales. Así Σ costo por producto = costo de la venta.
     */
    private static void repartir(BigDecimal costo, boolean sinCosto, Long idInsumo, List<FilaLinea> lineas,
                                 Map<Long, Map<Long, BigDecimal>> teorico, Map<Long, Acumulado> porVariante) {
        if (lineas.isEmpty()) {
            return;
        }
        List<BigDecimal> pesos = new ArrayList<>();
        BigDecimal suma = BigDecimal.ZERO;
        for (FilaLinea l : lineas) {
            BigDecimal porUnidad = teorico.getOrDefault(l.idVariante(), Map.of()).getOrDefault(idInsumo, BigDecimal.ZERO);
            BigDecimal peso = l.cantidad().multiply(porUnidad);
            pesos.add(peso);
            suma = suma.add(peso);
        }
        if (suma.signum() == 0) {
            pesos.clear();
            for (FilaLinea l : lineas) {
                pesos.add(l.subtotal());
                suma = suma.add(l.subtotal());
            }
        }
        if (suma.signum() == 0) {
            pesos.replaceAll(p -> BigDecimal.ONE);
            suma = BigDecimal.valueOf(lineas.size());
        }
        for (int i = 0; i < lineas.size(); i++) {
            if (pesos.get(i).signum() == 0) {
                continue;
            }
            Acumulado acc = porVariante.get(lineas.get(i).idVariante());
            acc.costo = acc.costo.add(costo.multiply(pesos.get(i)).divide(suma, ESCALA_CALCULO, REDONDEO));
            acc.estimada |= sinCosto;
        }
    }

    private static List<ReporteVentasResponse.Categoria> porCategoria(List<ReporteVentasResponse.Producto> productos) {
        Map<String, BigDecimal[]> montos = new TreeMap<>();
        Map<String, Boolean> estimadas = new HashMap<>();
        for (ReporteVentasResponse.Producto p : productos) {
            BigDecimal[] m = montos.computeIfAbsent(p.categoria(), k -> new BigDecimal[]{BigDecimal.ZERO, CERO, CERO});
            m[0] = m[0].add(p.unidades());
            m[1] = m[1].add(p.importe());
            m[2] = m[2].add(p.ganancia());
            estimadas.merge(p.categoria(), p.estimada(), Boolean::logicalOr);
        }
        return montos.entrySet().stream()
                .map(e -> new ReporteVentasResponse.Categoria(e.getKey(), e.getValue()[0], e.getValue()[1],
                        e.getValue()[2], estimadas.get(e.getKey())))
                .sorted(Comparator.comparing(ReporteVentasResponse.Categoria::importe).reversed()
                        .thenComparing(ReporteVentasResponse.Categoria::categoria))
                .toList();
    }

    private List<ReporteVentasResponse.Dia> porDia(List<FilaVenta> ventas, LocalDate desde, LocalDate hasta) {
        Map<LocalDate, BigDecimal> totales = new HashMap<>();
        Map<LocalDate, Long> cantidades = new HashMap<>();
        for (FilaVenta v : ventas) {
            LocalDate dia = local(v.fecha()).toLocalDate();
            totales.merge(dia, v.total(), BigDecimal::add);
            cantidades.merge(dia, 1L, Long::sum);
        }
        List<ReporteVentasResponse.Dia> dias = new ArrayList<>();
        for (LocalDate d = desde; !d.isAfter(hasta); d = d.plusDays(1)) {
            dias.add(new ReporteVentasResponse.Dia(d, monto(totales.get(d)), cantidades.getOrDefault(d, 0L)));
        }
        return dias;
    }

    private List<ReporteVentasResponse.Hora> porHora(List<FilaVenta> ventas) {
        BigDecimal[] totales = new BigDecimal[24];
        long[] cantidades = new long[24];
        for (FilaVenta v : ventas) {
            int hora = local(v.fecha()).getHour();
            totales[hora] = totales[hora] == null ? v.total() : totales[hora].add(v.total());
            cantidades[hora]++;
        }
        List<ReporteVentasResponse.Hora> horas = new ArrayList<>();
        for (int h = 0; h < 24; h++) {
            horas.add(new ReporteVentasResponse.Hora(h, monto(totales[h]), cantidades[h]));
        }
        return horas;
    }

    private ReporteVentasResponse.Sesion toSesion(SesionCaja s) {
        boolean abierta = s.getEstado() == EstadoSesionCaja.ABIERTA;
        return new ReporteVentasResponse.Sesion(
                s.getId(),
                s.getCaja().getNombre(),
                local(s.getFechaApertura()),
                local(s.getFechaCierre()),
                nombre(s.getUsuarioApertura()),
                nombre(s.getUsuarioCierre()),
                monto(s.getMontoInicial()),
                cajaService.esperadoDe(s),
                abierta || s.getMontoContado() == null ? null : monto(s.getMontoContado()),
                abierta || s.getDiferencia() == null ? null : monto(s.getDiferencia()),
                s.getEstado());
    }

    // ------------------------------------------------------------------ inventario

    @Transactional(readOnly = true)
    public ReporteInventarioResponse reporteInventario(FiltroReporte filtro, boolean soloBajoStock) {
        sesionUsuario.requerirRol(Roles.ADMINISTRADOR, Roles.ALMACEN);
        validar(filtro);
        OffsetDateTime desde = inicioDelDia(filtro.desde());
        OffsetDateTime hasta = inicioDelDia(filtro.hasta().plusDays(1));

        List<ReporteInventarioResponse.Insumo> todos = consultas.insumosActivos().stream().map(ReporteService::toInsumo).toList();
        long bajo = todos.stream().filter(i -> i.estado() == EstadoStock.BAJO).count();
        long sin = todos.stream().filter(i -> i.estado() == EstadoStock.SIN_STOCK).count();
        BigDecimal valor = todos.stream().map(ReporteInventarioResponse.Insumo::valor).reduce(CERO, BigDecimal::add);
        List<ReporteInventarioResponse.Insumo> tabla = soloBajoStock
                ? todos.stream().filter(i -> i.estado() != EstadoStock.OK).toList()
                : todos;

        BigDecimal mermas = CERO;
        BigDecimal entradas = CERO;
        BigDecimal salidas = CERO;
        List<ReporteInventarioResponse.Movimiento> movimientos = new ArrayList<>();
        for (FilaMovimiento m : consultas.mermasYAjustes(desde, hasta)) {
            boolean estimado = m.costoUnitario() == null;
            BigDecimal valorMov = monto(m.cantidad().multiply(estimado ? nulo(m.costoPromedio()) : m.costoUnitario()));
            movimientos.add(new ReporteInventarioResponse.Movimiento(local(m.fecha()), m.idInsumo(), m.insumo(),
                    m.tipo(), m.cantidad(), m.unidad(), valorMov, estimado, m.motivo(), m.usuario()));
            if (m.tipo() == TipoMovimiento.MERMA) {
                mermas = mermas.add(valorMov);
            } else if (m.tipo() == TipoMovimiento.AJUSTE_ENTRADA) {
                entradas = entradas.add(valorMov);
            } else {
                salidas = salidas.add(valorMov);
            }
        }
        log.info("Reporte de inventario {}..{}: {} activos, valor={}, {} mermas/ajustes", filtro.desde(),
                filtro.hasta(), todos.size(), valor, movimientos.size());
        return new ReporteInventarioResponse(filtro.desde(), filtro.hasta(),
                new ReporteInventarioResponse.Kpis(todos.size(), bajo, sin, valor),
                tabla,
                List.copyOf(movimientos),
                new ReporteInventarioResponse.TotalesMovimientos(mermas, entradas, salidas, movimientos.size()));
    }

    private static ReporteInventarioResponse.Insumo toInsumo(Insumo i) {
        BigDecimal stock = nulo(i.getStockActual());
        BigDecimal minimo = nulo(i.getStockMinimo());
        BigDecimal costo = nulo(i.getCostoPromedio());
        EstadoStock estado = stock.signum() <= 0 ? EstadoStock.SIN_STOCK
                : stock.compareTo(minimo) <= 0 ? EstadoStock.BAJO : EstadoStock.OK;
        return new ReporteInventarioResponse.Insumo(i.getId(), i.getNombre(), i.getUnidadBase().getSimbolo(),
                stock, minimo, costo, monto(stock.multiply(costo)), estado);
    }

    // ------------------------------------------------------------------ compras

    @Transactional(readOnly = true)
    public ReporteComprasResponse reporteCompras(FiltroReporte filtro) {
        sesionUsuario.requerirRol(Roles.ADMINISTRADOR, Roles.COMPRAS);
        validar(filtro);
        OffsetDateTime desde = inicioDelDia(filtro.desde());
        OffsetDateTime hasta = inicioDelDia(filtro.hasta().plusDays(1));

        List<FilaCompra> compras = consultas.compras(desde, hasta);
        BigDecimal total = CERO;
        Map<LocalDate, BigDecimal> totalesDia = new HashMap<>();
        Map<LocalDate, Long> cantidadesDia = new HashMap<>();
        List<ReporteComprasResponse.Compra> filas = new ArrayList<>();
        for (FilaCompra c : compras) {
            LocalDate dia = local(c.fecha()).toLocalDate();
            BigDecimal t = monto(c.total());
            total = total.add(t);
            totalesDia.merge(dia, t, BigDecimal::add);
            cantidadesDia.merge(dia, 1L, Long::sum);
            filas.add(new ReporteComprasResponse.Compra(c.id(), dia, c.proveedor(), c.tipo(), c.numero(), t));
        }
        List<ReporteComprasResponse.Dia> dias = new ArrayList<>();
        for (LocalDate d = filtro.desde(); !d.isAfter(filtro.hasta()); d = d.plusDays(1)) {
            dias.add(new ReporteComprasResponse.Dia(d, monto(totalesDia.get(d)), cantidadesDia.getOrDefault(d, 0L)));
        }
        List<FilaGrupo> grupos = consultas.comprasPorProveedor(desde, hasta);
        List<ReporteComprasResponse.Proveedor> proveedores = grupos.stream()
                .map(g -> new ReporteComprasResponse.Proveedor(g.id(), g.nombre(), monto(g.total()), g.cantidad()))
                .sorted(Comparator.comparing(ReporteComprasResponse.Proveedor::total).reversed()
                        .thenComparing(ReporteComprasResponse.Proveedor::proveedor))
                .toList();
        List<ReporteComprasResponse.InsumoComprado> insumos = consultas.insumosComprados(desde, hasta).stream()
                .map(i -> new ReporteComprasResponse.InsumoComprado(i.idInsumo(), i.insumo(), i.cantidad(), i.unidad(),
                        monto(i.importe())))
                .sorted(Comparator.comparing(ReporteComprasResponse.InsumoComprado::importe).reversed()
                        .thenComparing(ReporteComprasResponse.InsumoComprado::insumo))
                .toList();
        log.info("Reporte de compras {}..{}: {} compras, total={}", filtro.desde(), filtro.hasta(), compras.size(), total);
        return new ReporteComprasResponse(filtro.desde(), filtro.hasta(),
                new ReporteComprasResponse.Kpis(total, compras.size(), grupos.size()),
                dias, proveedores, insumos, List.copyOf(filas));
    }

    // ------------------------------------------------------------------ inicio del administrador

    @Transactional(readOnly = true)
    public InicioAdminResponse resumenInicio() {
        sesionUsuario.requerirRol(Roles.ADMINISTRADOR);
        LocalDate hoy = LocalDate.now(ZoneId.systemDefault());
        LocalDate inicio7 = hoy.minusDays(6);

        Analisis deHoy = analizar(inicioDelDia(hoy), inicioDelDia(hoy.plusDays(1)), null);
        Analisis deSiete = analizar(inicioDelDia(inicio7), inicioDelDia(hoy.plusDays(1)), null);
        List<ReporteVentasResponse.Dia> dias = porDia(deSiete.ventas, inicio7, hoy);
        BigDecimal ayer = dias.get(dias.size() - 2).total();
        ReporteVentasResponse.Kpis k = deHoy.kpis;
        BigDecimal variacion = ayer.signum() == 0 ? null
                : k.total().subtract(ayer).multiply(CIEN).divide(ayer, ESCALA_MONTO, REDONDEO);

        boolean deSieteDias = deHoy.ventas.isEmpty();
        List<ReporteVentasResponse.Producto> top = (deSieteDias ? deSiete : deHoy).productos.stream()
                .limit(TOP_INICIO).toList();

        List<ReporteInventarioResponse.Insumo> bajos = consultas.insumosActivos().stream()
                .map(ReporteService::toInsumo)
                .filter(i -> i.estado() != EstadoStock.OK)
                .sorted(Comparator.comparing((ReporteInventarioResponse.Insumo i) -> i.estado() != EstadoStock.SIN_STOCK)
                        .thenComparing(i -> i.nombre().toLowerCase()))
                .toList();

        List<InicioAdminResponse.CajaAbierta> cajas = new ArrayList<>();
        List<InicioAdminResponse.Alerta> alertas = new ArrayList<>();
        for (SesionCaja s : consultas.sesionesAbiertas()) {
            LocalDateTime apertura = local(s.getFechaApertura());
            boolean deOtroDia = apertura.toLocalDate().isBefore(hoy);
            cajas.add(new InicioAdminResponse.CajaAbierta(s.getId(), s.getCaja().getId(), s.getCaja().getNombre(),
                    apertura, nombre(s.getUsuarioApertura()), cajaService.esperadoDe(s), deOtroDia));
            if (deOtroDia) {
                long diasAbierta = ChronoUnit.DAYS.between(apertura.toLocalDate(), hoy);
                alertas.add(new InicioAdminResponse.Alerta(InicioAdminResponse.TipoAlerta.CAJA_ABIERTA_OTRO_DIA,
                        "\"" + s.getCaja().getNombre() + "\" sigue abierta desde hace " + diasAbierta
                                + (diasAbierta == 1 ? " día" : " días")));
            }
        }
        long sinStock = bajos.stream().filter(i -> i.estado() == EstadoStock.SIN_STOCK).count();
        if (sinStock > 0) {
            alertas.add(new InicioAdminResponse.Alerta(InicioAdminResponse.TipoAlerta.SIN_STOCK, sinStock == 1
                    ? "\"" + bajos.get(0).nombre() + "\" está sin stock"
                    : sinStock + " insumos están sin stock"));
        }

        return new InicioAdminResponse(
                new InicioAdminResponse.Hoy(k.total(), k.cantidadVentas(), k.ticketPromedio(), k.ganancia(),
                        k.gananciaEstimada()),
                ayer,
                variacion,
                dias,
                top,
                deSieteDias,
                bajos.size(),
                bajos.stream().limit(TOP_INICIO).toList(),
                consultas.comprasEnEstado(EstadoCompra.EN_PROCESO),
                List.copyOf(cajas),
                List.copyOf(alertas));
    }

    // ------------------------------------------------------------------ apoyo

    private record Analisis(List<FilaVenta> ventas,
                            ReporteVentasResponse.Kpis kpis,
                            List<ReporteVentasResponse.Producto> productos) {
    }

    /** Acumulado por variante (unidades, importe y costo repartido sin redondear). */
    private static final class Acumulado {
        private final FilaLinea muestra;
        private BigDecimal unidades = BigDecimal.ZERO;
        private BigDecimal importe = BigDecimal.ZERO;
        private BigDecimal costo = BigDecimal.ZERO;
        private boolean estimada;

        private Acumulado(FilaLinea muestra) {
            this.muestra = muestra;
        }

        private ReporteVentasResponse.Producto toProducto(Long idVariante) {
            BigDecimal importeMonto = monto(importe);
            BigDecimal costoMonto = monto(costo);
            return new ReporteVentasResponse.Producto(idVariante, muestra.producto(), muestra.variante(),
                    muestra.categoria(), legible(unidades), importeMonto, costoMonto,
                    importeMonto.subtract(costoMonto), estimada);
        }
    }

    private static void validar(FiltroReporte filtro) {
        if (filtro == null || filtro.desde() == null || filtro.hasta() == null) {
            throw new ValidacionException("Indique el periodo del reporte (desde y hasta)");
        }
        if (filtro.desde().isAfter(filtro.hasta())) {
            throw new ValidacionException("La fecha \"desde\" no puede ser posterior a \"hasta\"");
        }
        if (ChronoUnit.DAYS.between(filtro.desde(), filtro.hasta()) > MAX_DIAS) {
            throw new ValidacionException("El periodo del reporte no puede superar 10 años");
        }
    }

    private static BigDecimal monto(BigDecimal valor) {
        return valor == null ? CERO : valor.setScale(ESCALA_MONTO, REDONDEO);
    }

    /** 3.000 → 3; 2.500 → 2.5 (sin notación científica). */
    private static BigDecimal legible(BigDecimal valor) {
        BigDecimal limpio = valor.stripTrailingZeros();
        return limpio.scale() < 0 ? limpio.setScale(0) : limpio;
    }

    private static BigDecimal nulo(BigDecimal valor) {
        return valor == null ? BigDecimal.ZERO : valor;
    }

    private static BigDecimal promedio(BigDecimal total, long cantidad) {
        return cantidad == 0 || total == null ? CERO : total.divide(BigDecimal.valueOf(cantidad), ESCALA_MONTO, REDONDEO);
    }

    private static BigDecimal porcentaje(BigDecimal parte, BigDecimal total) {
        return total.signum() == 0 ? CERO : parte.multiply(CIEN).divide(total, ESCALA_MONTO, REDONDEO);
    }

    private static String nombre(Usuario usuario) {
        return usuario == null ? null : usuario.getNombres() + " " + usuario.getApellidos();
    }

    private static OffsetDateTime inicioDelDia(LocalDate fecha) {
        return fecha.atStartOfDay(ZoneId.systemDefault()).toOffsetDateTime();
    }

    private static LocalDateTime local(OffsetDateTime fecha) {
        return fecha == null ? null : fecha.atZoneSameInstant(ZoneId.systemDefault()).toLocalDateTime();
    }
}
