package com.domina.erp.inventario.service;

import com.domina.erp.inventario.dto.InsumoCreateRequest;
import com.domina.erp.inventario.dto.InsumoFiltro;
import com.domina.erp.inventario.dto.InsumoResponse;
import com.domina.erp.inventario.dto.InsumoUpdateRequest;
import com.domina.erp.inventario.dto.UnidadMedidaResumenResponse;
import com.domina.erp.inventario.entity.Insumo;
import com.domina.erp.inventario.entity.UnidadMedida;
import com.domina.erp.inventario.repository.InsumoRepository;
import com.domina.erp.inventario.repository.UnidadMedidaRepository;
import com.domina.erp.seguridad.Roles;
import com.domina.erp.shared.dto.EstadoRequest;
import com.domina.erp.shared.enums.Estado;
import com.domina.erp.shared.exception.NoEncontradoException;
import com.domina.erp.shared.exception.ReglaNegocioException;
import com.domina.erp.shared.session.SesionUsuario;
import com.domina.erp.shared.validation.Validador;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Service
public class InsumoService {

    private final InsumoRepository insumoRepository;
    private final UnidadMedidaRepository unidadMedidaRepository;
    private final Validador validador;
    private final SesionUsuario sesionUsuario;

    public InsumoService(InsumoRepository insumoRepository,
                         UnidadMedidaRepository unidadMedidaRepository,
                         Validador validador,
                         SesionUsuario sesionUsuario) {
        this.insumoRepository = insumoRepository;
        this.unidadMedidaRepository = unidadMedidaRepository;
        this.validador = validador;
        this.sesionUsuario = sesionUsuario;
    }

    @Transactional(readOnly = true)
    public Page<InsumoResponse> listar(InsumoFiltro filtro, Pageable pageable) {
        requerirLectura();

        String buscar = filtro == null ? null : filtro.buscar();
        Estado estado = filtro == null ? null : filtro.estado();
        boolean bajoStock = filtro != null && Boolean.TRUE.equals(filtro.bajoStock());
        String buscarNormalizado = (buscar == null || buscar.isBlank()) ? null : buscar.trim();

        Page<Insumo> pagina = bajoStock
                ? insumoRepository.buscarBajoStock(buscarNormalizado, estado, pageable)
                : insumoRepository.buscar(buscarNormalizado, estado, pageable);
        return pagina.map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public InsumoResponse obtener(Long id) {
        requerirLectura();
        return toResponse(buscar(id));
    }

    @Transactional
    public InsumoResponse crear(InsumoCreateRequest request) {
        sesionUsuario.requerirRol(Roles.ADMINISTRADOR);
        validador.validar(request);

        Insumo insumo = new Insumo();
        insumo.setUnidadBase(buscarUnidadActiva(request.idUnidadBase()));
        insumo.setNombre(request.nombre().trim());
        insumo.setDescripcion(request.descripcion());
        insumo.setStockActual(BigDecimal.ZERO);
        insumo.setStockMinimo(request.stockMinimo());
        insumo.setEstado(Estado.ACTIVO);
        return toResponse(insumoRepository.save(insumo));
    }

    @Transactional
    public InsumoResponse actualizar(Long id, InsumoUpdateRequest request) {
        sesionUsuario.requerirRol(Roles.ADMINISTRADOR);
        validador.validar(request);

        Insumo insumo = buscar(id);
        insumo.setUnidadBase(buscarUnidadActiva(request.idUnidadBase()));
        insumo.setNombre(request.nombre().trim());
        insumo.setDescripcion(request.descripcion());
        insumo.setStockMinimo(request.stockMinimo());
        return toResponse(insumo);
    }

    @Transactional
    public InsumoResponse cambiarEstado(Long id, EstadoRequest request) {
        sesionUsuario.requerirRol(Roles.ADMINISTRADOR);
        validador.validar(request);

        Insumo insumo = buscar(id);
        insumo.setEstado(request.estado());
        return toResponse(insumo);
    }

    private void requerirLectura() {
        sesionUsuario.requerirRol(Roles.ADMINISTRADOR, Roles.COMPRAS, Roles.ALMACEN);
    }

    private Insumo buscar(Long id) {
        return insumoRepository.findById(id)
                .orElseThrow(() -> new NoEncontradoException("Insumo", id));
    }

    private UnidadMedida buscarUnidadActiva(Long idUnidad) {
        UnidadMedida unidad = unidadMedidaRepository.findById(idUnidad)
                .orElseThrow(() -> new NoEncontradoException("Unidad de medida", idUnidad));
        if (unidad.getEstado() != Estado.ACTIVO) {
            throw new ReglaNegocioException("La unidad de medida seleccionada no está activa");
        }
        return unidad;
    }

    private InsumoResponse toResponse(Insumo insumo) {
        UnidadMedida unidad = insumo.getUnidadBase();
        UnidadMedidaResumenResponse unidadResumen = unidad == null
                ? null
                : new UnidadMedidaResumenResponse(unidad.getId(), unidad.getNombre(), unidad.getSimbolo());
        return new InsumoResponse(
                insumo.getId(),
                unidadResumen,
                insumo.getNombre(),
                insumo.getDescripcion(),
                insumo.getStockActual(),
                insumo.getStockMinimo(),
                insumo.getEstado(),
                insumo.getCostoPromedio(),
                insumo.getUltimoCosto());
    }
}
