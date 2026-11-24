package com.domina.erp.compras.repository;

import com.domina.erp.compras.entity.Compra;
import com.domina.erp.compras.entity.EstadoCompra;
import com.domina.erp.terceros.entity.Proveedor;
import jakarta.persistence.criteria.Fetch;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Filtro de compras con Criteria (portable H2/PostgreSQL). {@code patron} llega en minúsculas
 * y con comodines ({@code %texto%}); busca en número de comprobante y nombre del proveedor.
 * {@code hasta} es exclusivo. En la consulta de datos (no en la de conteo) trae proveedor y
 * usuario con fetch para evitar N+1.
 */
public final class CompraEspecificaciones {

    private CompraEspecificaciones() {
    }

    public static Specification<Compra> filtrar(OffsetDateTime desde,
                                                OffsetDateTime hasta,
                                                Long idProveedor,
                                                EstadoCompra estado,
                                                String patron) {
        return (root, query, cb) -> {
            Join<Compra, Proveedor> proveedor;
            boolean esConteo = query != null && (Long.class == query.getResultType() || long.class == query.getResultType());
            if (esConteo) {
                proveedor = root.join("proveedor", JoinType.INNER);
            } else {
                Fetch<Compra, Proveedor> fetch = root.fetch("proveedor", JoinType.INNER);
                proveedor = (Join<Compra, Proveedor>) fetch;
                root.fetch("usuario", JoinType.INNER);
            }

            List<Predicate> condiciones = new ArrayList<>();
            if (desde != null) {
                condiciones.add(cb.greaterThanOrEqualTo(root.get("fecha"), desde));
            }
            if (hasta != null) {
                condiciones.add(cb.lessThan(root.get("fecha"), hasta));
            }
            if (idProveedor != null) {
                condiciones.add(cb.equal(proveedor.get("id"), idProveedor));
            }
            if (estado != null) {
                condiciones.add(cb.equal(root.get("estado"), estado));
            }
            if (patron != null) {
                condiciones.add(cb.or(
                        cb.like(cb.lower(root.get("numeroDocumento")), patron),
                        cb.like(cb.lower(proveedor.get("nombreRazonSocial")), patron)));
            }
            return cb.and(condiciones.toArray(Predicate[]::new));
        };
    }
}
