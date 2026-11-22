package com.domina.erp.caja.service;

import com.domina.erp.caja.dto.MovimientoUnificadoFiltro;
import com.domina.erp.caja.dto.MovimientoUnificadoResponse;
import com.domina.erp.caja.dto.OrigenMovimientoCaja;
import com.domina.erp.caja.dto.TipoMovimientoVista;
import com.domina.erp.caja.entity.MovimientoCaja;
import com.domina.erp.caja.entity.TipoMovimientoCaja;
import com.domina.erp.caja.repository.CajaEspecificaciones;
import com.domina.erp.caja.repository.MovimientoCajaRepository;
import com.domina.erp.configuracion.entity.MedioPago;
import com.domina.erp.configuracion.entity.TipoMedioPago;
import com.domina.erp.seguridad.Roles;
import com.domina.erp.seguridad.entity.Usuario;
import com.domina.erp.shared.session.SesionUsuario;
import com.domina.erp.ventas.entity.EstadoVenta;
import com.domina.erp.ventas.entity.Pago;
import com.domina.erp.ventas.entity.Venta;
import com.domina.erp.ventas.repository.PagoRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Lista UNIFICADA de movimientos de caja (solo lectura): ingresos/egresos manuales de
 * {@code movimiento_caja} más cada pago de una venta CONFIRMADA (una fila por pago; un pago
 * mixto da varias filas). No escribe nada ni toca el cálculo del esperado ({@link CajaService}):
 * los pagos se leen de {@code pago}, nunca se copian a {@code movimiento_caja} (doc 7 §17).
 *
 * <p>Paginación portable (sin UNION ni SQL nativo): dos consultas Criteria con los mismos filtros,
 * cada una ordenada por fecha e id y limitada a {@code offset + size} filas; se mezclan en memoria
 * con el mismo orden total y se corta la página. Como cualquier fila de la página global está entre
 * las primeras {@code offset + size} de su lado, el resultado es exacto. Total = suma de los dos
 * conteos. Orden total: fecha, luego origen (MANUAL antes que VENTA a igual fecha), luego id; la
 * dirección la da el {@code Sort} por "fecha" del {@code Pageable} (DESC si no se indica). Otros
 * criterios de orden se ignoran.</p>
 *
 * <p>Roles: ADMINISTRADOR y CAJERO.</p>
 */
@Service
public class MovimientosCajaService {

    private static final String FECHA = "fecha";

    private final MovimientoCajaRepository movimientoCajaRepository;
    private final PagoRepository pagoRepository;
    private final SesionUsuario sesionUsuario;

    public MovimientosCajaService(MovimientoCajaRepository movimientoCajaRepository,
                                  PagoRepository pagoRepository,
                                  SesionUsuario sesionUsuario) {
        this.movimientoCajaRepository = movimientoCajaRepository;
        this.pagoRepository = pagoRepository;
        this.sesionUsuario = sesionUsuario;
    }

    @Transactional(readOnly = true)
    public Page<MovimientoUnificadoResponse> listar(MovimientoUnificadoFiltro filtro, Pageable pageable) {
        sesionUsuario.requerirRol(Roles.ADMINISTRADOR, Roles.CAJERO);
        Pageable pagina = pageable == null ? PageRequest.of(0, 20) : pageable;
        Long idSesion = filtro == null ? null : filtro.idSesion();
        OffsetDateTime desde = filtro == null ? null : inicioDelDia(filtro.desde());
        OffsetDateTime hasta = filtro == null || filtro.hasta() == null ? null : inicioDelDia(filtro.hasta().plusDays(1));
        TipoMovimientoVista tipo = filtro == null ? null : filtro.tipo();

        Sort.Direction direccion = direccion(pagina);
        Sort orden = Sort.by(new Sort.Order(direccion, FECHA), new Sort.Order(direccion, "id"));

        List<MovimientoUnificadoResponse> manuales = List.of();
        long totalManuales = 0;
        if (tipo != TipoMovimientoVista.VENTA) {
            TipoMovimientoCaja tipoManual = tipo == null ? null : TipoMovimientoCaja.valueOf(tipo.name());
            var spec = CajaEspecificaciones.movimientos(idSesion, desde, hasta, tipoManual);
            if (pagina.isPaged()) {
                Page<MovimientoCaja> p = movimientoCajaRepository.findAll(spec, primeras(pagina, orden));
                manuales = p.map(MovimientosCajaService::deManual).getContent();
                totalManuales = p.getTotalElements();
            } else {
                manuales = movimientoCajaRepository.findAll(spec, orden).stream().map(MovimientosCajaService::deManual).toList();
                totalManuales = manuales.size();
            }
        }

        List<MovimientoUnificadoResponse> pagos = List.of();
        long totalPagos = 0;
        if (tipo == null || tipo == TipoMovimientoVista.VENTA) {
            var spec = CajaEspecificaciones.pagosDeVentas(idSesion, desde, hasta, EstadoVenta.CONFIRMADA);
            if (pagina.isPaged()) {
                Page<Pago> p = pagoRepository.findAll(spec, primeras(pagina, orden));
                pagos = p.map(MovimientosCajaService::dePago).getContent();
                totalPagos = p.getTotalElements();
            } else {
                pagos = pagoRepository.findAll(spec, orden).stream().map(MovimientosCajaService::dePago).toList();
                totalPagos = pagos.size();
            }
        }

        Comparator<MovimientoUnificadoResponse> comparador = comparador(direccion);
        if (pagina.isUnpaged()) {
            return new PageImpl<>(mezclar(manuales, pagos, comparador, 0, Integer.MAX_VALUE), pagina,
                    totalManuales + totalPagos);
        }
        List<MovimientoUnificadoResponse> contenido =
                mezclar(manuales, pagos, comparador, pagina.getOffset(), pagina.getPageSize());
        return new PageImpl<>(contenido, pagina, totalManuales + totalPagos);
    }

    // ------------------------------------------------------------------ mezcla (pura)

    /**
     * Mezcla dos listas ya ordenadas por {@code comparador} y devuelve {@code size} filas desde
     * {@code offset}. Ninguna fila se pierde ni se repite entre páginas consecutivas.
     */
    static <T> List<T> mezclar(List<T> a, List<T> b, Comparator<? super T> comparador, long offset, int size) {
        List<T> salida = new ArrayList<>(Math.min(size, a.size() + b.size()));
        int i = 0;
        int j = 0;
        long posicion = 0;
        while ((i < a.size() || j < b.size()) && salida.size() < size) {
            T siguiente;
            if (j >= b.size() || (i < a.size() && comparador.compare(a.get(i), b.get(j)) <= 0)) {
                siguiente = a.get(i++);
            } else {
                siguiente = b.get(j++);
            }
            if (posicion++ >= offset) {
                salida.add(siguiente);
            }
        }
        return salida;
    }

    /** Orden total coherente con el de cada consulta (fecha, id) y que desempata entre orígenes. */
    static Comparator<MovimientoUnificadoResponse> comparador(Sort.Direction direccion) {
        Comparator<MovimientoUnificadoResponse> c = Comparator
                .comparing(MovimientoUnificadoResponse::fecha)
                .thenComparing(MovimientoUnificadoResponse::origen)
                .thenComparing(MovimientoUnificadoResponse::id);
        return direccion == Sort.Direction.ASC ? c : c.reversed();
    }

    // ------------------------------------------------------------------ apoyo

    private static Sort.Direction direccion(Pageable pageable) {
        Sort.Order orden = pageable.getSort().getOrderFor(FECHA);
        return orden == null ? Sort.Direction.DESC : orden.getDirection();
    }

    /** Primera página con las {@code offset + size} filas necesarias para cortar la página pedida. */
    private static Pageable primeras(Pageable pagina, Sort orden) {
        long n = pagina.getOffset() + pagina.getPageSize();
        return PageRequest.of(0, (int) Math.min(n, Integer.MAX_VALUE), orden);
    }

    private static MovimientoUnificadoResponse deManual(MovimientoCaja m) {
        boolean egreso = m.getTipo() == TipoMovimientoCaja.EGRESO;
        return new MovimientoUnificadoResponse(
                "M-" + m.getId(),
                m.getId(),
                OrigenMovimientoCaja.MANUAL,
                egreso ? TipoMovimientoVista.EGRESO : TipoMovimientoVista.INGRESO,
                local(m.getFecha()),
                m.getMotivo(),
                egreso ? m.getMonto().negate() : m.getMonto(),
                null,
                null,
                true,
                nombre(m.getUsuario()),
                m.getSesionCaja().getCaja().getNombre(),
                m.getSesionCaja().getId(),
                null);
    }

    private static MovimientoUnificadoResponse dePago(Pago p) {
        Venta v = p.getVenta();
        MedioPago medio = p.getMedioPago();
        return new MovimientoUnificadoResponse(
                "P-" + p.getId(),
                p.getId(),
                OrigenMovimientoCaja.VENTA,
                TipoMovimientoVista.VENTA,
                local(p.getFecha()),
                "Venta N.º " + v.getId() + " · " + medio.getNombre(),
                p.getMonto(),
                medio.getNombre(),
                medio.getTipo(),
                medio.getTipo() == TipoMedioPago.EFECTIVO,
                nombre(v.getUsuario()),
                v.getSesionCaja().getCaja().getNombre(),
                v.getSesionCaja().getId(),
                v.getId());
    }

    private static OffsetDateTime inicioDelDia(LocalDate fecha) {
        return fecha == null ? null : fecha.atStartOfDay(ZoneId.systemDefault()).toOffsetDateTime();
    }

    private static LocalDateTime local(OffsetDateTime fecha) {
        return fecha == null ? null : fecha.atZoneSameInstant(ZoneId.systemDefault()).toLocalDateTime();
    }

    private static String nombre(Usuario u) {
        return u == null ? null : u.getNombres() + " " + u.getApellidos();
    }
}
