package com.domina.erp.catalogo.repository;

import com.domina.erp.catalogo.entity.TipoProducto;
import com.domina.erp.catalogo.entity.VarianteProducto;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface VarianteProductoRepository extends JpaRepository<VarianteProducto, Long> {

    List<VarianteProducto> findByProductoIdOrderByNombreAsc(Long idProducto);

    boolean existsByProductoIdAndNombre(Long idProducto, String nombre);

    boolean existsByProductoIdAndNombreAndIdNot(Long idProducto, String nombre, Long idVariante);

    @Query("""
            select v from VarianteProducto v
            where v.producto.tipoProducto = :tipo
            order by v.producto.nombre asc, v.nombre asc
            """)
    List<VarianteProducto> listarPorTipoProducto(@Param("tipo") TipoProducto tipo);
}
