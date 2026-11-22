package com.domina.erp.inventario.service;

import com.domina.erp.inventario.dto.AjusteInventarioRequest;
import com.domina.erp.inventario.dto.MermaRequest;
import com.domina.erp.inventario.dto.MovimientoFiltro;
import com.domina.erp.inventario.dto.MovimientoInventarioResponse;
import com.domina.erp.inventario.entity.Insumo;
import com.domina.erp.inventario.entity.MovimientoInventario;
import com.domina.erp.inventario.entity.TipoMovimiento;
import com.domina.erp.inventario.repository.InsumoRepository;
import com.domina.erp.inventario.repository.MovimientoInventarioRepository;
import com.domina.erp.seguridad.Roles;
import com.domina.erp.seguridad.entity.Usuario;
import com.domina.erp.seguridad.repository.UsuarioRepository;
import com.domina.erp.shared.exception.NoEncontradoException;
import com.domina.erp.shared.exception.ReglaNegocioException;
import com.domina.erp.shared.exception.ValidacionException;
import com.domina.erp.shared.session.SesionUsuario;
import com.domina.erp.shared.validation.Validador;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.PersistenceContext;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;

@Service
public class InventarioService {

    private final MovimientoInventarioRepository movimientoRepository;
    private final InsumoRepository insumoRepository;
    private final UsuarioRepository usuarioRepository;
    private final Validador validador;
    private final SesionUsuario sesionUsuario;

    @PersistenceContext
    private EntityManager entityManager;

    public InventarioService(MovimientoInventarioRepository movimientoRepository,
                             InsumoRepository insumoRepository,
                             UsuarioRepository usuarioRepository,
                             Validador validador,
                             SesionUsuario sesionUsuario) {
        this.movimientoRepository = movimientoRepository;
        this.insumoRepository = insumoRepository;
        this.usuarioRepository = usuarioRepository;
        this.validador = validador;
        this.sesionUsuario = sesionUsuario;
    }

    @Transactional
    public MovimientoInventarioResponse registrarMerma(Long idInsumo, MermaRequest request) {
        sesionUsuario.requerirRol(Roles.ADMINISTRADOR, Roles.ALMACEN);
        validador.validar(request);
        Insumo insumo = buscarInsumo(idInsumo);
        MovimientoInventario movimiento = registrarMovimiento(
                insumo, TipoMovimiento.MERMA, request.cantidad(), request.motivo(), null, null);
        return toResponse(movimiento);
    }

    @Transactional
    public MovimientoInventarioResponse registrarAjuste(Long idInsumo, AjusteInventarioRequest request) {
        sesionUsuario.requerirRol(Roles.ADMINISTRADOR, Roles.ALMACEN);
        validador.validar(request);

        TipoMovimiento tipo = request.tipo();
        if (tipo != TipoMovimiento.AJUSTE_ENTRADA && tipo != TipoMovimiento.AJUSTE_SALIDA) {
            throw new ValidacionException("El tipo de ajuste debe ser AJUSTE_ENTRADA o AJUSTE_SALIDA");
        }

        Insumo insumo = buscarInsumo(idInsumo);
        MovimientoInventario movimiento = registrarMovimiento(
                insumo, tipo, request.cantidad(), request.motivo(), null, null);
        return toResponse(movimiento);
    }

    @Transactional(readOnly = true)
    public Page<MovimientoInventarioResponse> listarMovimientos(Long idInsumo,
                                                                MovimientoFiltro filtro,
                                                                Pageable pageable) {
        sesionUsuario.requerirRol(Roles.ADMINISTRADOR, Roles.ALMACEN);

        TipoMovimiento tipo = filtro == null ? null : filtro.tipo();
        OffsetDateTime desde = inicioDelDia(filtro == null ? null : filtro.desde());
        OffsetDateTime hasta = inicioDelDiaSiguiente(filtro == null ? null : filtro.hasta());

        return movimientoRepository.buscar(idInsumo, tipo, desde, hasta, pageable).map(this::toResponse);
    }

    /**
     * Mueve el stock y registra el movimiento. Bloquea la fila del insumo
     * ({@code PESSIMISTIC_WRITE}) si quien llama no lo hizo ya con
     * {@link InsumoRepository#buscarParaActualizar(Long)}; en ese caso relee su estado desde la BD.
     * Lo ideal es que quien llama obtenga el insumo ya bloqueado antes de leer su stock.
     * No cambia el costo promedio (eso es solo de la confirmación de compras).
     * Guarda como costo unitario el costo promedio vigente del insumo (ver la sobrecarga).
     */
    @Transactional
    public MovimientoInventario registrarMovimiento(Insumo insumo,
                                                    TipoMovimiento tipo,
                                                    BigDecimal cantidad,
                                                    String motivo,
                                                    Long idCompra,
                                                    Long idVenta) {
        return registrarMovimiento(insumo, tipo, cantidad, motivo, idCompra, idVenta, null);
    }

    /**
     * Igual que {@link #registrarMovimiento(Insumo, TipoMovimiento, BigDecimal, String, Long, Long)}
     * pero con el costo por unidad base que se guarda en el movimiento (V4, para valorizar en
     * reportes). {@code costoUnitario} null → costo promedio vigente del insumo (leído tras el
     * bloqueo). Compras pasa el costo de esa compra por unidad base.
     */
    @Transactional
    public MovimientoInventario registrarMovimiento(Insumo insumo,
                                                    TipoMovimiento tipo,
                                                    BigDecimal cantidad,
                                                    String motivo,
                                                    Long idCompra,
                                                    Long idVenta,
                                                    BigDecimal costoUnitario) {
        if (tipo == null) {
            throw new ValidacionException("El tipo de movimiento es obligatorio");
        }
        if (cantidad == null || cantidad.signum() <= 0) {
            throw new ValidacionException("La cantidad debe ser mayor que cero");
        }

        asegurarBloqueo(insumo);

        BigDecimal delta = tipo.esEntrada() ? cantidad : cantidad.negate();
        BigDecimal nuevoStock = insumo.getStockActual().add(delta);
        if (nuevoStock.signum() < 0) {
            throw new ReglaNegocioException("STOCK_INSUFICIENTE",
                    "El movimiento dejaría el stock de \"" + insumo.getNombre() + "\" en negativo");
        }
        insumo.setStockActual(nuevoStock);

        MovimientoInventario movimiento = new MovimientoInventario();
        movimiento.setInsumo(insumo);
        movimiento.setUsuario(usuarioActual());
        movimiento.setIdCompra(idCompra);
        movimiento.setIdVenta(idVenta);
        movimiento.setTipoMovimiento(tipo);
        movimiento.setCantidad(cantidad);
        movimiento.setFecha(OffsetDateTime.now());
        movimiento.setMotivo(motivo);
        movimiento.setCostoUnitario(costoUnitario != null ? costoUnitario
                : insumo.getCostoPromedio() == null ? BigDecimal.ZERO : insumo.getCostoPromedio());
        return movimientoRepository.save(movimiento);
    }

    private void asegurarBloqueo(Insumo insumo) {
        if (insumo.getId() == null) {
            return;
        }
        if (!entityManager.contains(insumo)) {
            throw new IllegalStateException("El insumo debe estar asociado a la transacción actual");
        }
        if (entityManager.getLockMode(insumo) != LockModeType.PESSIMISTIC_WRITE) {
            entityManager.refresh(insumo, LockModeType.PESSIMISTIC_WRITE);
        }
    }

    private Usuario usuarioActual() {
        if (!sesionUsuario.haySesion()) {
            return null;
        }
        return usuarioRepository.findById(sesionUsuario.getUsuario().id()).orElse(null);
    }

    /** Merma y ajuste: lee el insumo ya bloqueado para que el stock no cambie entre leer y escribir. */
    private Insumo buscarInsumo(Long id) {
        return insumoRepository.buscarParaActualizar(id)
                .orElseThrow(() -> new NoEncontradoException("Insumo", id));
    }

    private OffsetDateTime inicioDelDia(LocalDate fecha) {
        return fecha == null ? null : fecha.atStartOfDay(ZoneId.systemDefault()).toOffsetDateTime();
    }

    private OffsetDateTime inicioDelDiaSiguiente(LocalDate fecha) {
        return fecha == null ? null : fecha.plusDays(1).atStartOfDay(ZoneId.systemDefault()).toOffsetDateTime();
    }

    private MovimientoInventarioResponse toResponse(MovimientoInventario movimiento) {
        Insumo insumo = movimiento.getInsumo();
        Usuario usuario = movimiento.getUsuario();
        return new MovimientoInventarioResponse(
                movimiento.getId(),
                insumo.getId(),
                insumo.getNombre(),
                insumo.getUnidadBase().getSimbolo(),
                movimiento.getTipoMovimiento(),
                movimiento.getCantidad(),
                movimiento.getFecha().toLocalDateTime(),
                movimiento.getMotivo(),
                usuario == null ? null : usuario.getNombres() + " " + usuario.getApellidos(),
                movimiento.getCostoUnitario());
    }
}
