package com.domina.erp.caja.repository;

import com.domina.erp.caja.entity.EstadoSesionCaja;
import com.domina.erp.caja.entity.SesionCaja;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

/** Filtros con {@link CajaEspecificaciones} (portable H2/PostgreSQL). */
public interface SesionCajaRepository extends JpaRepository<SesionCaja, Long>, JpaSpecificationExecutor<SesionCaja> {

    /** Id de la sesión ABIERTA de la caja (sin cargar la entidad; luego se bloquea por id). */
    @Query("select s.id from SesionCaja s where s.caja.id = :idCaja and s.estado = :estado")
    List<Long> idsPorCajaYEstado(@Param("idCaja") Long idCaja, @Param("estado") EstadoSesionCaja estado);

    /** Sesión ABIERTA de la caja con caja y usuario de apertura (para mostrar). */
    @Query("""
            select s from SesionCaja s
            join fetch s.caja
            join fetch s.usuarioApertura
            where s.caja.id = :idCaja and s.estado = :estado
            """)
    Optional<SesionCaja> buscarPorCajaYEstado(@Param("idCaja") Long idCaja, @Param("estado") EstadoSesionCaja estado);

    /** Bloquea la fila de la sesión: movimientos y cierre desde varias PCs no se pisan. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from SesionCaja s where s.id = :id")
    Optional<SesionCaja> buscarParaActualizar(@Param("id") Long id);

    boolean existsByCajaIdAndEstado(Long idCaja, EstadoSesionCaja estado);

    @Query("select s.caja.id from SesionCaja s where s.estado = :estado")
    List<Long> idsCajaConEstado(@Param("estado") EstadoSesionCaja estado);
}
