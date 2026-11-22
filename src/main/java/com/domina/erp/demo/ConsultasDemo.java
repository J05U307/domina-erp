package com.domina.erp.demo;

import com.domina.erp.configuracion.entity.TipoMedioPago;
import com.domina.erp.seguridad.Roles;
import com.domina.erp.seguridad.dto.UsuarioSesionResponse;
import com.domina.erp.shared.enums.Estado;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

/**
 * Lecturas del cargador (JPQL portable H2/PostgreSQL): buscar lo que ya existe para no duplicar,
 * contar para el resumen y leer stock. No escribe nada.
 */
@Component
@ConditionalOnProperty(name = ModoDemo.PROPIEDAD)
@Transactional(readOnly = true)
class ConsultasDemo {

    @PersistenceContext
    private EntityManager em;

    /** Primer administrador ACTIVO (el de la configuración inicial), como sesión. */
    Optional<UsuarioSesionResponse> administrador() {
        return usuarios("u.rol.nombre = :rol", Roles.ADMINISTRADOR).stream().findFirst();
    }

    Optional<UsuarioSesionResponse> usuario(String username) {
        return em.createQuery("""
                        select new com.domina.erp.seguridad.dto.UsuarioSesionResponse(
                            u.id, u.username, u.nombres, u.apellidos, u.rol.nombre)
                        from Usuario u where u.username = :v""", UsuarioSesionResponse.class)
                .setParameter("v", username)
                .getResultStream().findFirst();
    }

    private List<UsuarioSesionResponse> usuarios(String condicion, String rol) {
        return em.createQuery("""
                        select new com.domina.erp.seguridad.dto.UsuarioSesionResponse(
                            u.id, u.username, u.nombres, u.apellidos, u.rol.nombre)
                        from Usuario u where u.estado = :estado and %s order by u.id""".formatted(condicion),
                        UsuarioSesionResponse.class)
                .setParameter("estado", Estado.ACTIVO)
                .setParameter("rol", rol)
                .getResultList();
    }

    /** Id de la entidad cuyo {@code campo} es igual a {@code valor} (sin distinguir mayúsculas). */
    Optional<Long> id(String entidad, String campo, String valor) {
        return em.createQuery("select e.id from " + entidad + " e where lower(e." + campo + ") = lower(:v) order by e.id",
                        Long.class)
                .setParameter("v", valor)
                .setMaxResults(1)
                .getResultStream().findFirst();
    }

    Optional<Long> idVariante(Long idProducto, String nombre) {
        return em.createQuery("""
                        select v.id from VarianteProducto v
                        where v.producto.id = :p and lower(v.nombre) = lower(:n)""", Long.class)
                .setParameter("p", idProducto)
                .setParameter("n", nombre)
                .getResultStream().findFirst();
    }

    boolean tieneReceta(Long idVariante) {
        return em.createQuery("select count(r) from Receta r where r.variante.id = :v", Long.class)
                .setParameter("v", idVariante).getSingleResult() > 0;
    }

    /** Medio de pago ACTIVO por nombre (los de la V1) o, si lo renombraron, el primero de ese tipo. */
    Optional<Long> idMedioPago(String nombre, TipoMedioPago tipo) {
        Optional<Long> porNombre = em.createQuery("""
                        select m.id from MedioPago m where m.estado = :estado and lower(m.nombre) = lower(:n)""", Long.class)
                .setParameter("estado", Estado.ACTIVO)
                .setParameter("n", nombre)
                .getResultStream().findFirst();
        if (porNombre.isPresent()) {
            return porNombre;
        }
        return em.createQuery("select m.id from MedioPago m where m.estado = :estado and m.tipo = :t order by m.id",
                        Long.class)
                .setParameter("estado", Estado.ACTIVO)
                .setParameter("t", tipo)
                .setMaxResults(1)
                .getResultStream().findFirst();
    }

    BigDecimal stock(Long idInsumo) {
        return em.createQuery("select i.stockActual from Insumo i where i.id = :id", BigDecimal.class)
                .setParameter("id", idInsumo).getSingleResult();
    }

    long contar(String entidad) {
        return em.createQuery("select count(e) from " + entidad + " e", Long.class).getSingleResult();
    }

    long contar(String entidad, String condicion) {
        return em.createQuery("select count(e) from " + entidad + " e where " + condicion, Long.class)
                .getSingleResult();
    }

    BigDecimal sumar(String jpql) {
        BigDecimal total = em.createQuery(jpql, BigDecimal.class).getSingleResult();
        return total == null ? BigDecimal.ZERO : total;
    }

    /** true si la caja tiene una sesión ABIERTA. */
    boolean cajaAbierta(Long idCaja) {
        return em.createQuery("""
                        select count(s) from SesionCaja s
                        where s.caja.id = :c and s.estado = com.domina.erp.caja.entity.EstadoSesionCaja.ABIERTA""",
                        Long.class)
                .setParameter("c", idCaja).getSingleResult() > 0;
    }
}
