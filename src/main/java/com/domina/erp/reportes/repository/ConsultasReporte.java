package com.domina.erp.reportes.repository;

import com.domina.erp.caja.entity.EstadoSesionCaja;
import com.domina.erp.caja.entity.SesionCaja;
import com.domina.erp.compras.entity.EstadoCompra;
import com.domina.erp.compras.entity.TipoComprobante;
import com.domina.erp.configuracion.entity.TipoMedioPago;
import com.domina.erp.inventario.entity.Insumo;
import com.domina.erp.inventario.entity.TipoMovimiento;
import com.domina.erp.shared.enums.Estado;
import com.domina.erp.ventas.entity.EstadoVenta;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.TypedQuery;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * Consultas de solo lectura de los reportes, en JPQL portable (H2/PostgreSQL): sin
 * {@code nativeQuery}, agregaciones estándar ({@code sum}, {@code count}, {@code group by}) y los
 * filtros opcionales se agregan al texto de la consulta (no {@code :p is null}). Rango de fechas
 * {@code [desde, hasta)}. Agrupar por día y hora se hace en el Service (en la zona del sistema),
 * porque {@code extract}/{@code cast} sobre {@code TIMESTAMP WITH TIME ZONE} dan la hora de la zona
 * guardada (H2) o la de la sesión (PostgreSQL) y no serían iguales en ambos motores.
 */
@Repository
public class ConsultasReporte {

    /** Partes de un IN por consulta (límite prudente de parámetros). */
    private static final int LOTE_IN = 500;

    @PersistenceContext
    private EntityManager em;

    // ------------------------------------------------------------------ filas

    public record FilaVenta(Long id, OffsetDateTime fecha, BigDecimal total) {
    }

    public record FilaMedio(String medio, TipoMedioPago tipo, BigDecimal total, long cantidad) {
    }

    public record FilaGrupo(Long id, String nombre, BigDecimal total, long cantidad) {
    }

    public record FilaLinea(Long idVenta, Long idVariante, String producto, String variante, String categoria,
                            BigDecimal cantidad, BigDecimal subtotal) {
    }

    /** Movimiento con el costo guardado (null antes de V4) y el costo promedio actual del insumo. */
    public record FilaConsumo(Long idVenta, Long idInsumo, BigDecimal cantidad, BigDecimal costoUnitario,
                              BigDecimal costoPromedio) {
    }

    /** Consumo teórico por unidad vendida: receta o insumo de reventa (cantidad 1). */
    public record FilaReceta(Long idVariante, Long idInsumo, BigDecimal cantidad) {
    }

    public record FilaMovimiento(OffsetDateTime fecha, Long idInsumo, String insumo, TipoMovimiento tipo,
                                 BigDecimal cantidad, String unidad, BigDecimal costoUnitario,
                                 BigDecimal costoPromedio, String motivo, String usuario) {
    }

    public record FilaCompra(Long id, OffsetDateTime fecha, Long idProveedor, String proveedor,
                             TipoComprobante tipo, String numero, BigDecimal total) {
    }

    public record FilaInsumoComprado(Long idInsumo, String insumo, String unidad, BigDecimal cantidad,
                                     BigDecimal importe) {
    }

    // ------------------------------------------------------------------ ventas

    private static final String DONDE_VENTA =
            " v.estado = :estado and v.fecha >= :desde and v.fecha < :hasta";

    private static String dondeVenta(Long idCaja) {
        return DONDE_VENTA + (idCaja == null ? "" : " and v.sesionCaja.caja.id = :idCaja");
    }

    private static <T> TypedQuery<T> conRango(TypedQuery<T> q, OffsetDateTime desde, OffsetDateTime hasta, Long idCaja) {
        q.setParameter("estado", EstadoVenta.CONFIRMADA);
        q.setParameter("desde", desde);
        q.setParameter("hasta", hasta);
        if (idCaja != null) {
            q.setParameter("idCaja", idCaja);
        }
        return q;
    }

    public List<FilaVenta> ventas(OffsetDateTime desde, OffsetDateTime hasta, Long idCaja) {
        String jpql = "select v.id, v.fecha, v.total from Venta v where" + dondeVenta(idCaja) + " order by v.fecha, v.id";
        return conRango(em.createQuery(jpql, Object[].class), desde, hasta, idCaja).getResultList().stream()
                .map(r -> new FilaVenta((Long) r[0], (OffsetDateTime) r[1], (BigDecimal) r[2]))
                .toList();
    }

    /** Por medio: Σ montos cobrados y n.º de ventas distintas en que se usó. */
    public List<FilaMedio> porMedioPago(OffsetDateTime desde, OffsetDateTime hasta, Long idCaja) {
        String jpql = "select m.nombre, m.tipo, sum(p.monto), count(distinct v.id) from Pago p join p.medioPago m"
                + " join p.venta v where" + dondeVenta(idCaja) + " group by m.id, m.nombre, m.tipo";
        return conRango(em.createQuery(jpql, Object[].class), desde, hasta, idCaja).getResultList().stream()
                .map(r -> new FilaMedio((String) r[0], (TipoMedioPago) r[1], (BigDecimal) r[2], (Long) r[3]))
                .toList();
    }

    /** Nombre del cajero = nombres + " " + apellidos. */
    public List<FilaGrupo> porCajero(OffsetDateTime desde, OffsetDateTime hasta, Long idCaja) {
        String jpql = "select u.id, u.nombres, u.apellidos, sum(v.total), count(v) from Venta v join v.usuario u"
                + " where" + dondeVenta(idCaja) + " group by u.id, u.nombres, u.apellidos";
        return conRango(em.createQuery(jpql, Object[].class), desde, hasta, idCaja).getResultList().stream()
                .map(r -> new FilaGrupo((Long) r[0], r[1] + " " + r[2], (BigDecimal) r[3], (Long) r[4]))
                .toList();
    }

    public List<FilaGrupo> porCaja(OffsetDateTime desde, OffsetDateTime hasta, Long idCaja) {
        String jpql = "select c.id, c.nombre, sum(v.total), count(v) from Venta v join v.sesionCaja s join s.caja c"
                + " where" + dondeVenta(idCaja) + " group by c.id, c.nombre";
        return conRango(em.createQuery(jpql, Object[].class), desde, hasta, idCaja).getResultList().stream()
                .map(r -> new FilaGrupo((Long) r[0], (String) r[1], (BigDecimal) r[2], (Long) r[3]))
                .toList();
    }

    public List<FilaLinea> lineas(OffsetDateTime desde, OffsetDateTime hasta, Long idCaja) {
        String jpql = "select v.id, va.id, p.nombre, va.nombre, c.nombre, d.cantidad, d.subtotal"
                + " from DetalleVenta d join d.venta v join d.variante va join va.producto p join p.categoria c"
                + " where" + dondeVenta(idCaja) + " order by v.id, d.id";
        return conRango(em.createQuery(jpql, Object[].class), desde, hasta, idCaja).getResultList().stream()
                .map(r -> new FilaLinea((Long) r[0], (Long) r[1], (String) r[2], (String) r[3], (String) r[4],
                        (BigDecimal) r[5], (BigDecimal) r[6]))
                .toList();
    }

    /** Movimientos SALIDA_VENTA de las ventas del rango (subconsulta, sin listas IN grandes). */
    public List<FilaConsumo> consumos(OffsetDateTime desde, OffsetDateTime hasta, Long idCaja) {
        String jpql = "select m.idVenta, i.id, m.cantidad, m.costoUnitario, i.costoPromedio"
                + " from MovimientoInventario m join m.insumo i"
                + " where m.tipoMovimiento = :salida and m.idVenta in (select v.id from Venta v where"
                + dondeVenta(idCaja) + ")";
        TypedQuery<Object[]> q = conRango(em.createQuery(jpql, Object[].class), desde, hasta, idCaja);
        q.setParameter("salida", TipoMovimiento.SALIDA_VENTA);
        return q.getResultList().stream()
                .map(r -> new FilaConsumo((Long) r[0], (Long) r[1], (BigDecimal) r[2], (BigDecimal) r[3],
                        (BigDecimal) r[4]))
                .toList();
    }

    /** Recetas vigentes y reventa de las variantes indicadas. */
    public List<FilaReceta> consumoTeorico(Collection<Long> idsVariante) {
        List<FilaReceta> filas = new ArrayList<>();
        List<Long> ids = List.copyOf(idsVariante);
        for (int i = 0; i < ids.size(); i += LOTE_IN) {
            List<Long> lote = ids.subList(i, Math.min(ids.size(), i + LOTE_IN));
            em.createQuery("select r.variante.id, d.insumo.id, d.cantidad from DetalleReceta d join d.receta r"
                            + " where r.variante.id in :ids", Object[].class)
                    .setParameter("ids", lote).getResultList()
                    .forEach(r -> filas.add(new FilaReceta((Long) r[0], (Long) r[1], (BigDecimal) r[2])));
            em.createQuery("select va.id, va.insumoReventa.id from VarianteProducto va"
                            + " where va.id in :ids and va.insumoReventa is not null", Object[].class)
                    .setParameter("ids", lote).getResultList()
                    .forEach(r -> filas.add(new FilaReceta((Long) r[0], (Long) r[1], BigDecimal.ONE)));
        }
        return filas;
    }

    /** Sesiones abiertas en el rango (o la caja indicada), con caja y usuarios; más recientes primero. */
    public List<SesionCaja> sesiones(OffsetDateTime desde, OffsetDateTime hasta, Long idCaja) {
        String jpql = "select s from SesionCaja s join fetch s.caja join fetch s.usuarioApertura"
                + " left join fetch s.usuarioCierre where s.fechaApertura >= :desde and s.fechaApertura < :hasta"
                + (idCaja == null ? "" : " and s.caja.id = :idCaja") + " order by s.fechaApertura desc, s.id desc";
        TypedQuery<SesionCaja> q = em.createQuery(jpql, SesionCaja.class)
                .setParameter("desde", desde).setParameter("hasta", hasta);
        if (idCaja != null) {
            q.setParameter("idCaja", idCaja);
        }
        return q.getResultList();
    }

    /** Sesiones ABIERTAS ahora (todas las cajas), más antiguas primero. */
    public List<SesionCaja> sesionesAbiertas() {
        return em.createQuery("select s from SesionCaja s join fetch s.caja join fetch s.usuarioApertura"
                        + " where s.estado = :estado order by s.fechaApertura, s.id", SesionCaja.class)
                .setParameter("estado", EstadoSesionCaja.ABIERTA).getResultList();
    }

    // ------------------------------------------------------------------ inventario

    public List<Insumo> insumosActivos() {
        return em.createQuery("select i from Insumo i join fetch i.unidadBase where i.estado = :estado"
                        + " order by lower(i.nombre), i.id", Insumo.class)
                .setParameter("estado", Estado.ACTIVO).getResultList();
    }

    public List<FilaMovimiento> mermasYAjustes(OffsetDateTime desde, OffsetDateTime hasta) {
        return em.createQuery("select m.fecha, i.id, i.nombre, m.tipoMovimiento, m.cantidad, u.simbolo,"
                        + " m.costoUnitario, i.costoPromedio, m.motivo, us.nombres, us.apellidos"
                        + " from MovimientoInventario m join m.insumo i join i.unidadBase u left join m.usuario us"
                        + " where m.tipoMovimiento in :tipos and m.fecha >= :desde and m.fecha < :hasta"
                        + " order by m.fecha desc, m.id desc", Object[].class)
                .setParameter("tipos", List.of(TipoMovimiento.MERMA, TipoMovimiento.AJUSTE_ENTRADA,
                        TipoMovimiento.AJUSTE_SALIDA))
                .setParameter("desde", desde).setParameter("hasta", hasta)
                .getResultList().stream()
                .map(r -> new FilaMovimiento((OffsetDateTime) r[0], (Long) r[1], (String) r[2], (TipoMovimiento) r[3],
                        (BigDecimal) r[4], (String) r[5], (BigDecimal) r[6], (BigDecimal) r[7], (String) r[8],
                        r[9] == null ? null : r[9] + " " + r[10]))
                .toList();
    }

    // ------------------------------------------------------------------ compras

    public List<FilaCompra> compras(OffsetDateTime desde, OffsetDateTime hasta) {
        return em.createQuery("select c.id, c.fecha, p.id, p.nombreRazonSocial, c.tipoDocumento, c.numeroDocumento,"
                        + " c.total from Compra c join c.proveedor p"
                        + " where c.estado = :estado and c.fecha >= :desde and c.fecha < :hasta"
                        + " order by c.fecha desc, c.id desc", Object[].class)
                .setParameter("estado", EstadoCompra.CONFIRMADA)
                .setParameter("desde", desde).setParameter("hasta", hasta)
                .getResultList().stream()
                .map(r -> new FilaCompra((Long) r[0], (OffsetDateTime) r[1], (Long) r[2], (String) r[3],
                        (TipoComprobante) r[4], (String) r[5], (BigDecimal) r[6]))
                .toList();
    }

    public List<FilaGrupo> comprasPorProveedor(OffsetDateTime desde, OffsetDateTime hasta) {
        return em.createQuery("select p.id, p.nombreRazonSocial, sum(c.total), count(c) from Compra c join c.proveedor p"
                        + " where c.estado = :estado and c.fecha >= :desde and c.fecha < :hasta"
                        + " group by p.id, p.nombreRazonSocial", Object[].class)
                .setParameter("estado", EstadoCompra.CONFIRMADA)
                .setParameter("desde", desde).setParameter("hasta", hasta)
                .getResultList().stream()
                .map(r -> new FilaGrupo((Long) r[0], (String) r[1], (BigDecimal) r[2], (Long) r[3]))
                .toList();
    }

    public List<FilaInsumoComprado> insumosComprados(OffsetDateTime desde, OffsetDateTime hasta) {
        return em.createQuery("select i.id, i.nombre, u.simbolo, sum(d.cantidadBase), sum(d.subtotal)"
                        + " from DetalleCompra d join d.compra c join d.insumo i join i.unidadBase u"
                        + " where c.estado = :estado and c.fecha >= :desde and c.fecha < :hasta"
                        + " group by i.id, i.nombre, u.simbolo", Object[].class)
                .setParameter("estado", EstadoCompra.CONFIRMADA)
                .setParameter("desde", desde).setParameter("hasta", hasta)
                .getResultList().stream()
                .map(r -> new FilaInsumoComprado((Long) r[0], (String) r[1], (String) r[2], (BigDecimal) r[3],
                        (BigDecimal) r[4]))
                .toList();
    }

    public long comprasEnEstado(EstadoCompra estado) {
        return em.createQuery("select count(c) from Compra c where c.estado = :estado", Long.class)
                .setParameter("estado", estado).getSingleResult();
    }
}
