package com.domina.erp.ventas.repository;

import com.domina.erp.caja.dto.TotalMedioPago;
import com.domina.erp.ventas.entity.EstadoVenta;
import com.domina.erp.ventas.entity.Pago;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface PagoRepository extends JpaRepository<Pago, Long>, JpaSpecificationExecutor<Pago> {

    /**
     * Totales de pagos por medio de pago en una sesión de caja (JPQL portable). Solo ventas en
     * {@code estado} (CONFIRMADA: las EN_PROCESO no cobraron nada). Suma {@code monto} (lo
     * aplicado a la venta), nunca {@code monto_recibido}: el vuelto ya salió de la caja.
     */
    @Query("""
            select new com.domina.erp.caja.dto.TotalMedioPago(m.nombre, m.tipo, sum(p.monto), count(p))
            from Pago p
            join p.medioPago m
            join p.venta v
            where v.sesionCaja.id = :idSesion and v.estado = :estado
            group by m.id, m.nombre, m.tipo
            order by m.nombre
            """)
    List<TotalMedioPago> totalesPorMedio(@Param("idSesion") Long idSesion, @Param("estado") EstadoVenta estado);

    /** Pagos (con su medio) de varias ventas a la vez: evita N+1 al listar. */
    @Query("""
            select p from Pago p
            join fetch p.medioPago
            where p.venta.id in :idsVenta
            order by p.id
            """)
    List<Pago> buscarPorVentas(@Param("idsVenta") Collection<Long> idsVenta);
}
