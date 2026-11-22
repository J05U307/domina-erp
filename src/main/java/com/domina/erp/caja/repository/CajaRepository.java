package com.domina.erp.caja.repository;

import com.domina.erp.caja.entity.Caja;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface CajaRepository extends JpaRepository<Caja, Long> {

    /** Bloquea la fila de la caja: serializa abrir sesión y activar/desactivar entre varias PCs. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Caja c where c.id = :id")
    Optional<Caja> buscarParaActualizar(@Param("id") Long id);

    boolean existsByNombreIgnoreCase(String nombre);

    boolean existsByNombreIgnoreCaseAndIdNot(String nombre, Long id);
}
