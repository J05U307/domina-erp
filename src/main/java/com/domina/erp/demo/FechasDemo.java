package com.domina.erp.demo;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;

/**
 * Lleva al pasado lo que los Services registraron "ahora". Cada operación se crea con su Service
 * (stock, costo promedio y costo unitario V4 salen del flujo normal) y luego se le pone la fecha
 * simulada con UPDATE JPQL portables. Todo lo de una misma operación recibe la misma fecha
 * (p. ej. la venta, sus pagos y sus SALIDA_VENTA).
 */
@Component
@ConditionalOnProperty(name = ModoDemo.PROPIEDAD)
@Transactional
class FechasDemo {

    @PersistenceContext
    private EntityManager em;

    void venta(Long idVenta, OffsetDateTime fecha) {
        actualizar("update Venta v set v.fecha = :f where v.id = :id", idVenta, fecha);
        actualizar("update Pago p set p.fecha = :f where p.venta.id = :id", idVenta, fecha);
        actualizar("update MovimientoInventario m set m.fecha = :f where m.idVenta = :id", idVenta, fecha);
    }

    void compra(Long idCompra, OffsetDateTime fecha) {
        actualizar("update Compra c set c.fecha = :f where c.id = :id", idCompra, fecha);
        actualizar("update MovimientoInventario m set m.fecha = :f where m.idCompra = :id", idCompra, fecha);
    }

    void movimientoInventario(Long id, OffsetDateTime fecha) {
        actualizar("update MovimientoInventario m set m.fecha = :f where m.id = :id", id, fecha);
    }

    void aperturaSesion(Long idSesion, OffsetDateTime fecha) {
        actualizar("update SesionCaja s set s.fechaApertura = :f where s.id = :id", idSesion, fecha);
    }

    void cierreSesion(Long idSesion, OffsetDateTime fecha) {
        actualizar("update SesionCaja s set s.fechaCierre = :f where s.id = :id", idSesion, fecha);
    }

    void movimientoCaja(Long id, OffsetDateTime fecha) {
        actualizar("update MovimientoCaja m set m.fecha = :f where m.id = :id", id, fecha);
    }

    private void actualizar(String jpql, Long id, OffsetDateTime fecha) {
        em.createQuery(jpql).setParameter("f", fecha).setParameter("id", id).executeUpdate();
    }
}
