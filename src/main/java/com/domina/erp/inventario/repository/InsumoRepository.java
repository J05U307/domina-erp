package com.domina.erp.inventario.repository;

import com.domina.erp.inventario.entity.Insumo;
import com.domina.erp.shared.enums.Estado;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface InsumoRepository extends JpaRepository<Insumo, Long> {

    @Query("""
            select i from Insumo i
            where (:estado is null or i.estado = :estado)
              and (cast(:buscar as string) is null or lower(i.nombre) like lower(concat('%', cast(:buscar as string), '%')))
            """)
    Page<Insumo> buscar(@Param("buscar") String buscar,
                        @Param("estado") Estado estado,
                        Pageable pageable);

    @Query("""
            select i from Insumo i
            where (:estado is null or i.estado = :estado)
              and (cast(:buscar as string) is null or lower(i.nombre) like lower(concat('%', cast(:buscar as string), '%')))
              and i.stockActual <= i.stockMinimo
            """)
    Page<Insumo> buscarBajoStock(@Param("buscar") String buscar,
                                 @Param("estado") Estado estado,
                                 Pageable pageable);

    /**
     * Lee el insumo bloqueando su fila ({@code SELECT ... FOR UPDATE}, portable H2/PostgreSQL)
     * hasta el fin de la transacción. Usar antes de leer o mover stock para que dos cajas no
     * pisen el stock ni el costo promedio.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select i from Insumo i where i.id = :id")
    Optional<Insumo> buscarParaActualizar(@Param("id") Long id);
}
