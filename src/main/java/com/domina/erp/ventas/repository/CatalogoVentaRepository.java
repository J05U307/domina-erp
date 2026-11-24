package com.domina.erp.ventas.repository;

import com.domina.erp.catalogo.entity.DetalleReceta;
import com.domina.erp.catalogo.entity.VarianteProducto;
import com.domina.erp.shared.enums.Estado;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

/**
 * Lecturas del catálogo que necesita el POS (solo lectura, JPQL portable). No reemplaza a los
 * repositorios de {@code catalogo}: solo agrupa consultas por lotes para no hacer N+1.
 */
public interface CatalogoVentaRepository extends Repository<VarianteProducto, Long> {

    /**
     * Variantes en {@code estado} de productos en {@code estado}, con producto y categoría. El
     * insumo de reventa queda perezoso (solo se usa su id) para leerlo después ya bloqueado.
     */
    @Query("""
            select v from VarianteProducto v
            join fetch v.producto p
            join fetch p.categoria
            where v.estado = :estado and p.estado = :estado
            """)
    List<VarianteProducto> variantesActivas(@Param("estado") Estado estado);

    /** Variantes con su producto y categoría por id. */
    @Query("""
            select v from VarianteProducto v
            join fetch v.producto p
            join fetch p.categoria
            where v.id in :ids
            """)
    List<VarianteProducto> variantesPorId(@Param("ids") Collection<Long> ids);

    /** Ids de las variantes (entre {@code ids}) con receta en {@code estado} y al menos un insumo. */
    @Query("""
            select distinct r.variante.id from Receta r
            where r.estado = :estado and r.variante.id in :ids
              and exists (select d.id from DetalleReceta d where d.receta = r)
            """)
    List<Long> variantesConReceta(@Param("ids") Collection<Long> ids, @Param("estado") Estado estado);

    /**
     * Líneas de las recetas en {@code estado} de esas variantes. NO trae los insumos: deben leerse
     * recién bloqueados ({@code InsumoRepository.buscarParaActualizar}) para no usar un stock viejo.
     */
    @Query("""
            select d from DetalleReceta d
            join fetch d.receta r
            where r.variante.id in :ids and r.estado = :estado
            """)
    List<DetalleReceta> detallesReceta(@Param("ids") Collection<Long> ids, @Param("estado") Estado estado);
}
