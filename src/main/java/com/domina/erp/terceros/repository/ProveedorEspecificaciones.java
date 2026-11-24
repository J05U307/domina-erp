package com.domina.erp.terceros.repository;

import com.domina.erp.shared.enums.Estado;
import com.domina.erp.terceros.entity.Proveedor;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;

/**
 * Filtro de proveedores con Criteria (portable H2/PostgreSQL).
 * {@code patron} llega en minúsculas y con comodines ({@code %texto%}).
 */
public final class ProveedorEspecificaciones {

    private ProveedorEspecificaciones() {
    }

    public static Specification<Proveedor> filtrar(String patron, Estado estado) {
        return (root, query, cb) -> {
            List<Predicate> condiciones = new ArrayList<>();
            if (estado != null) {
                condiciones.add(cb.equal(root.get("estado"), estado));
            }
            if (patron != null) {
                condiciones.add(cb.or(
                        cb.like(cb.lower(root.get("nombreRazonSocial")), patron),
                        cb.like(cb.lower(root.get("numeroDocumento")), patron)));
            }
            return cb.and(condiciones.toArray(Predicate[]::new));
        };
    }
}
