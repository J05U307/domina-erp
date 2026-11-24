package com.domina.erp.terceros.repository;

import com.domina.erp.shared.enums.Estado;
import com.domina.erp.terceros.entity.Cliente;
import com.domina.erp.terceros.entity.TipoCliente;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;

/**
 * Filtro de clientes con Criteria: cada condición solo se agrega si su valor
 * existe, así no viajan parámetros null (PostgreSQL no infiere su tipo).
 * {@code patron} llega en minúsculas y con comodines ({@code %texto%}).
 */
public final class ClienteEspecificaciones {

    private ClienteEspecificaciones() {
    }

    public static Specification<Cliente> filtrar(String patron, Estado estado, TipoCliente tipo) {
        return (root, query, cb) -> {
            List<Predicate> condiciones = new ArrayList<>();
            if (estado != null) {
                condiciones.add(cb.equal(root.get("estado"), estado));
            }
            if (tipo != null) {
                condiciones.add(cb.equal(root.get("tipoCliente"), tipo));
            }
            if (patron != null) {
                var nombres = cb.coalesce(root.<String>get("nombres"), "");
                var apellidos = cb.coalesce(root.<String>get("apellidos"), "");
                var nombreCompleto = cb.concat(cb.concat(nombres, " "), apellidos);
                condiciones.add(cb.or(
                        cb.like(cb.lower(root.get("nombres")), patron),
                        cb.like(cb.lower(root.get("apellidos")), patron),
                        cb.like(cb.lower(nombreCompleto), patron),
                        cb.like(cb.lower(root.get("razonSocial")), patron),
                        cb.like(cb.lower(root.get("numeroDocumento")), patron)));
            }
            return cb.and(condiciones.toArray(Predicate[]::new));
        };
    }
}
