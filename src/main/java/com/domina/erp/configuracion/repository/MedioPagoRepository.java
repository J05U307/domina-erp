package com.domina.erp.configuracion.repository;

import com.domina.erp.configuracion.entity.MedioPago;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface MedioPagoRepository extends JpaRepository<MedioPago, Long> {

    Optional<MedioPago> findByNombre(String nombre);

    boolean existsByNombre(String nombre);
}
