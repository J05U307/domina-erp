package com.domina.erp.ventas.repository;

import com.domina.erp.ventas.entity.EstadoVenta;
import com.domina.erp.ventas.entity.Venta;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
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
                                               Long idSesionCaja) {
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
            return cb.and(condiciones.toArray(Predicate[]::new));
        };
    }

    private static boolean esConteo(CriteriaQuery<?> query) {
        return query != null && (Long.class == query.getResultType() || long.class == query.getResultType());
    }
}
