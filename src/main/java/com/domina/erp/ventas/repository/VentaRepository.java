package com.domina.erp.ventas.repository;

import com.domina.erp.inventario.entity.TipoMovimiento;
import com.domina.erp.ventas.dto.InsumoDescontadoResponse;
import com.domina.erp.ventas.entity.EstadoVenta;
import com.domina.erp.ventas.entity.Venta;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

/** Filtros con {@link VentaEspecificaciones} (portable H2/PostgreSQL). */
public interface VentaRepository extends JpaRepository<Venta, Long>, JpaSpecificationExecutor<Venta> {

    /** Venta con usuario, cliente, sesión y caja (las líneas y pagos se cargan al recorrerlos). */
    @Query("""
            select v from Venta v
            join fetch v.usuario
            left join fetch v.cliente
            join fetch v.sesionCaja s
            join fetch s.caja
            where v.id = :id
            """)
    Optional<Venta> buscarConRelaciones(@Param("id") Long id);

    /**
     * Insumos descontados por una venta: movimientos del tipo indicado ({@code SALIDA_VENTA}) con
     * ese {@code idVenta}, agrupados por insumo y ordenados por nombre. JPQL portable.
     */
    @Query("""
            select new com.domina.erp.ventas.dto.InsumoDescontadoResponse(i.id, i.nombre, sum(m.cantidad), u.simbolo)
            from MovimientoInventario m
            join m.insumo i
            join i.unidadBase u
            where m.idVenta = :idVenta and m.tipoMovimiento = :tipo
            group by i.id, i.nombre, u.simbolo
            order by i.nombre, i.id
            """)
    List<InsumoDescontadoResponse> insumosDescontados(@Param("idVenta") Long idVenta,
                                                      @Param("tipo") TipoMovimiento tipo);

    /** Usuarios con al menos una venta, por nombre. */
    @Query("""
            select u from Usuario u
            where exists (select 1 from Venta v where v.usuario = u)
            order by u.nombres, u.apellidos, u.id
            """)
    java.util.List<com.domina.erp.seguridad.entity.Usuario> usuariosConVentas();

    /** Cantidad y suma del total de ventas en un estado y rango [desde, hasta). total null si no hay. */
    @Query("""
            select new com.domina.erp.ventas.repository.TotalesVentas(count(v), sum(v.total))
            from Venta v
            where v.estado = :estado and v.fecha >= :desde and v.fecha < :hasta
            """)
    TotalesVentas totales(@Param("estado") EstadoVenta estado,
                          @Param("desde") OffsetDateTime desde,
                          @Param("hasta") OffsetDateTime hasta);

    /** Igual que {@link #totales} pero solo las del usuario indicado. */
    @Query("""
            select new com.domina.erp.ventas.repository.TotalesVentas(count(v), sum(v.total))
            from Venta v
            where v.estado = :estado and v.fecha >= :desde and v.fecha < :hasta and v.usuario.id = :idUsuario
            """)
    TotalesVentas totalesDeUsuario(@Param("estado") EstadoVenta estado,
                                   @Param("desde") OffsetDateTime desde,
                                   @Param("hasta") OffsetDateTime hasta,
                                   @Param("idUsuario") Long idUsuario);

    /** Cantidad y suma del total de ventas de una sesión de caja en un estado. */
    @Query("""
            select new com.domina.erp.ventas.repository.TotalesVentas(count(v), sum(v.total))
            from Venta v
            where v.estado = :estado and v.sesionCaja.id = :idSesion
            """)
    TotalesVentas totalesDeSesion(@Param("estado") EstadoVenta estado, @Param("idSesion") Long idSesion);
}
