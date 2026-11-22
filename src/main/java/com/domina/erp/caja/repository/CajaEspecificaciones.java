package com.domina.erp.caja.repository;

import com.domina.erp.caja.entity.EstadoSesionCaja;
import com.domina.erp.caja.entity.MovimientoCaja;
import com.domina.erp.caja.entity.SesionCaja;
import com.domina.erp.caja.entity.TipoMovimientoCaja;
import com.domina.erp.ventas.entity.EstadoVenta;
import com.domina.erp.ventas.entity.Pago;
import com.domina.erp.ventas.entity.Venta;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import org.springframework.data.jpa.domain.Specification;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Filtros de sesiones y movimientos de caja con Criteria (portable H2/PostgreSQL; evita
 * {@code :p is null} con fechas). {@code hasta} es exclusivo. En la consulta de datos (no en la
 * de conteo) trae las relaciones con fetch para evitar N+1.
 */
public final class CajaEspecificaciones {

    private CajaEspecificaciones() {
    }

    public static Specification<SesionCaja> sesiones(Long idCaja, OffsetDateTime desde, OffsetDateTime hasta,
                                                     EstadoSesionCaja estado) {
        return (root, query, cb) -> {
            if (!esConteo(query)) {
                root.fetch("caja", JoinType.INNER);
                root.fetch("usuarioApertura", JoinType.INNER);
                root.fetch("usuarioCierre", JoinType.LEFT);
            }
            List<Predicate> condiciones = new ArrayList<>();
            if (idCaja != null) {
                condiciones.add(cb.equal(root.get("caja").get("id"), idCaja));
            }
            rango(root, cb, "fechaApertura", desde, hasta, condiciones);
            if (estado != null) {
                condiciones.add(cb.equal(root.get("estado"), estado));
            }
            return cb.and(condiciones.toArray(Predicate[]::new));
        };
    }

    public static Specification<MovimientoCaja> movimientos(Long idSesion, OffsetDateTime desde, OffsetDateTime hasta,
                                                            TipoMovimientoCaja tipo) {
        return (root, query, cb) -> {
            if (!esConteo(query)) {
                root.fetch("usuario", JoinType.INNER);
                root.fetch("sesionCaja", JoinType.INNER).fetch("caja", JoinType.INNER);
            }
            List<Predicate> condiciones = new ArrayList<>();
            if (idSesion != null) {
                condiciones.add(cb.equal(root.get("sesionCaja").get("id"), idSesion));
            }
            rango(root, cb, "fecha", desde, hasta, condiciones);
            if (tipo != null) {
                condiciones.add(cb.equal(root.get("tipo"), tipo));
            }
            return cb.and(condiciones.toArray(Predicate[]::new));
        };
    }

    /**
     * Pagos de ventas en {@code estado} (CONFIRMADA) para la lista unificada de movimientos.
     * El rango de fechas es sobre {@code pago.fecha}. En la consulta de datos trae medio, venta,
     * usuario, sesión y caja con fetch (todas relaciones a uno: la paginación sigue en la BD).
     */
    @SuppressWarnings("unchecked")
    public static Specification<Pago> pagosDeVentas(Long idSesion, OffsetDateTime desde, OffsetDateTime hasta,
                                                    EstadoVenta estado) {
        return (root, query, cb) -> {
            Join<Pago, Venta> venta;
            if (esConteo(query)) {
                venta = root.join("venta", JoinType.INNER);
            } else {
                root.fetch("medioPago", JoinType.INNER);
                venta = (Join<Pago, Venta>) root.<Pago, Venta>fetch("venta", JoinType.INNER);
                venta.fetch("usuario", JoinType.INNER);
                venta.fetch("sesionCaja", JoinType.INNER).fetch("caja", JoinType.INNER);
            }
            List<Predicate> condiciones = new ArrayList<>();
            condiciones.add(cb.equal(venta.get("estado"), estado));
            if (idSesion != null) {
                condiciones.add(cb.equal(venta.get("sesionCaja").get("id"), idSesion));
            }
            rango(root, cb, "fecha", desde, hasta, condiciones);
            return cb.and(condiciones.toArray(Predicate[]::new));
        };
    }

    private static boolean esConteo(CriteriaQuery<?> query) {
        return query != null && (Long.class == query.getResultType() || long.class == query.getResultType());
    }

    private static void rango(Root<?> root, jakarta.persistence.criteria.CriteriaBuilder cb, String campo,
                              OffsetDateTime desde, OffsetDateTime hasta, List<Predicate> condiciones) {
        if (desde != null) {
            condiciones.add(cb.greaterThanOrEqualTo(root.get(campo), desde));
        }
        if (hasta != null) {
            condiciones.add(cb.lessThan(root.get(campo), hasta));
        }
    }
}
