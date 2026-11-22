package com.domina.erp.compras.repository;

import com.domina.erp.compras.entity.Compra;
import com.domina.erp.compras.entity.EstadoCompra;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

/** Filtros con {@link CompraEspecificaciones} (portable H2/PostgreSQL). */
public interface CompraRepository extends JpaRepository<Compra, Long>, JpaSpecificationExecutor<Compra> {

    /** Bloquea la fila de la compra (evita que dos PCs editen/confirmen la misma a la vez). */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Compra c where c.id = :id")
    Optional<Compra> buscarParaActualizar(@Param("id") Long id);

    long countByEstado(EstadoCompra estado);
}
