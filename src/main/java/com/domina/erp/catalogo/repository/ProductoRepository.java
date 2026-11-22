package com.domina.erp.catalogo.repository;

import com.domina.erp.catalogo.entity.Producto;
import com.domina.erp.catalogo.entity.TipoProducto;
import com.domina.erp.shared.enums.Estado;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProductoRepository extends JpaRepository<Producto, Long> {

    @Query("""
            select p from Producto p
            where (:estado is null or p.estado = :estado)
              and (:idCategoria is null or p.categoria.id = :idCategoria)
              and (:tipoProducto is null or p.tipoProducto = :tipoProducto)
              and (cast(:buscar as string) is null or lower(p.nombre) like lower(concat('%', cast(:buscar as string), '%')))
            """)
    Page<Producto> buscar(@Param("buscar") String buscar,
                          @Param("estado") Estado estado,
                          @Param("idCategoria") Long idCategoria,
                          @Param("tipoProducto") TipoProducto tipoProducto,
                          Pageable pageable);
}
