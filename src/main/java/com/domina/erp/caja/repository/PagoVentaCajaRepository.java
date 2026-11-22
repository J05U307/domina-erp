package com.domina.erp.caja.repository;

import com.domina.erp.caja.dto.TotalMedioPago;
import com.domina.erp.caja.entity.PagoVentaCajaLectura;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

/**
 * Totales de pagos por medio de pago en una sesión (JPQL portable). Solo ventas en
 * {@code estadoVenta} (hoy {@code CONFIRMADA}; las EN_PROCESO no cobraron nada).
 * ETAPA 10: filtrar por el enum de estado de la venta real (CONFIRMADA) y, si se añade
 * anulación, excluir ANULADA; mover a ventas/repository junto a la entidad {@code Pago}.
 */
public interface PagoVentaCajaRepository extends JpaRepository<PagoVentaCajaLectura, Long> {

    @Query("""
            select new com.domina.erp.caja.dto.TotalMedioPago(m.nombre, m.tipo, sum(p.monto), count(p))
            from PagoVentaCajaLectura p
            join p.medioPago m
            join p.venta v
            where v.idSesionCaja = :idSesion and v.estado = :estadoVenta
            group by m.id, m.nombre, m.tipo
            order by m.nombre
            """)
    List<TotalMedioPago> totalesPorMedio(@Param("idSesion") Long idSesion, @Param("estadoVenta") String estadoVenta);
}
