package com.domina.erp.inventario.repository;

import com.domina.erp.inventario.entity.MovimientoInventario;
import com.domina.erp.inventario.entity.TipoMovimiento;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.OffsetDateTime;

public interface MovimientoInventarioRepository extends JpaRepository<MovimientoInventario, Long> {

    @Query("""
            select m from MovimientoInventario m
            where (:idInsumo is null or m.insumo.id = :idInsumo)
              and (:tipo is null or m.tipoMovimiento = :tipo)
              and (:desde is null or m.fecha >= :desde)
              and (:hasta is null or m.fecha < :hasta)
            """)
    Page<MovimientoInventario> buscar(@Param("idInsumo") Long idInsumo,
                                      @Param("tipo") TipoMovimiento tipo,
                                      @Param("desde") OffsetDateTime desde,
                                      @Param("hasta") OffsetDateTime hasta,
                                      Pageable pageable);
}
