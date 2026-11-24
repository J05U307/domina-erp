package com.domina.erp.caja.repository;

import com.domina.erp.caja.entity.MovimientoCaja;
import com.domina.erp.caja.entity.TipoMovimientoCaja;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;

public interface MovimientoCajaRepository extends JpaRepository<MovimientoCaja, Long>, JpaSpecificationExecutor<MovimientoCaja> {

    /** Suma de los movimientos de un tipo en la sesión (null si no hay). */
    @Query("""
            select sum(m.monto) from MovimientoCaja m
            where m.sesionCaja.id = :idSesion and m.tipo = :tipo
            """)
    BigDecimal sumarPorTipo(@Param("idSesion") Long idSesion, @Param("tipo") TipoMovimientoCaja tipo);
}
