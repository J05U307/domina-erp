package com.domina.erp.catalogo.repository;

import com.domina.erp.catalogo.entity.CategoriaProducto;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface CategoriaRepository extends JpaRepository<CategoriaProducto, Long> {

    Optional<CategoriaProducto> findByNombre(String nombre);

    boolean existsByNombre(String nombre);
}
