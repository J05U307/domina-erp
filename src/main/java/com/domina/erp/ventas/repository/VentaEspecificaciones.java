package com.domina.erp.ventas.repository;

import com.domina.erp.ventas.entity.EstadoVenta;
import com.domina.erp.ventas.entity.Pago;
import com.domina.erp.ventas.entity.Venta;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import org.springframework.data.jpa.domain.Specification;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Filtro de ventas con Criteria (portable H2/PostgreSQL; evita {@code :p is null} con fechas).
 * {@code hasta} es exclusivo. En la consulta de datos (no en la de conteo) trae usuario, cliente,
 * sesión y caja con fetch para evitar N+1.
 */
public final class VentaEspecificaciones {

    private VentaEspecificaciones() {
    }

    public static Specification<Venta> filtrar(OffsetDateTime desde,
                                               OffsetDateTime hasta,
                                               Long idCliente,
                                               Long idUsuario,
                                               EstadoVenta estado,
                                               Long idSesionCaja,
                                               Long idCaja,
                                               Long idMedioPago,
                                               Long numero) {
        return (root, query, cb) -> {
            if (!esConteo(query)) {
                root.fetch("usuario", JoinType.INNER);
                root.fetch("cliente", JoinType.LEFT);
                root.fetch("sesionCaja", JoinType.INNER).fetch("caja", JoinType.INNER);
            }
            List<Predicate> condiciones = new ArrayList<>();
            if (desde != null) {
                condiciones.add(cb.greaterThanOrEqualTo(root.get("fecha"), desde));
            }
            if (hasta != null) {
                condiciones.add(cb.lessThan(root.get("fecha"), hasta));
            }
            if (idCliente != null) {
                condiciones.add(cb.equal(root.get("cliente").get("id"), idCliente));
            }
            if (idUsuario != null) {
                condiciones.add(cb.equal(root.get("usuario").get("id"), idUsuario));
            }
            if (estado != null) {
                condiciones.add(cb.equal(root.get("estado"), estado));
            }
            if (idSesionCaja != null) {
                condiciones.add(cb.equal(root.get("sesionCaja").get("id"), idSesionCaja));
            }
            if (idCaja != null) {
                condiciones.add(cb.equal(root.get("sesionCaja").get("caja").get("id"), idCaja));
            }
            if (numero != null) {
                condiciones.add(cb.equal(root.get("id"), numero));
            }
            if (idMedioPago != null) {
                Subquery<Long> pagos = query.subquery(Long.class);
                Root<Pago> pago = pagos.from(Pago.class);
                pagos.select(pago.get("id")).where(
                        cb.equal(pago.get("venta"), root),
                        cb.equal(pago.get("medioPago").get("id"), idMedioPago));
                condiciones.add(cb.exists(pagos));
            }
            return cb.and(condiciones.toArray(Predicate[]::new));
        };
    }

    /** Conteo o agregación (p. ej. la suma del total del historial): sin fetch. */
    private static boolean esConteo(CriteriaQuery<?> query) {
        return query != null && Venta.class != query.getResultType();
    }
}
