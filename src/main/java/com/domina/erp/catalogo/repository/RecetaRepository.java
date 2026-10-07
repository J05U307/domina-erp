package com.domina.erp.catalogo.repository;

import com.domina.erp.catalogo.entity.Receta;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface RecetaRepository extends JpaRepository<Receta, Long> {

    Optional<Receta> findByVarianteId(Long idVariante);

    boolean existsByVarianteId(Long idVariante);
}
