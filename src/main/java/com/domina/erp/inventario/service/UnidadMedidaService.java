package com.domina.erp.inventario.service;

import com.domina.erp.inventario.dto.UnidadMedidaRequest;
import com.domina.erp.inventario.dto.UnidadMedidaResponse;
import com.domina.erp.inventario.entity.UnidadMedida;
import com.domina.erp.inventario.repository.UnidadMedidaRepository;
import com.domina.erp.seguridad.Roles;
import com.domina.erp.shared.dto.EstadoRequest;
import com.domina.erp.shared.enums.Estado;
import com.domina.erp.shared.exception.ConflictoException;
import com.domina.erp.shared.exception.NoEncontradoException;
import com.domina.erp.shared.exception.ValidacionException;
import com.domina.erp.shared.session.SesionUsuario;
import com.domina.erp.shared.validation.Validador;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
public class UnidadMedidaService {

    private final UnidadMedidaRepository unidadMedidaRepository;
    private final Validador validador;
    private final SesionUsuario sesionUsuario;

    public UnidadMedidaService(UnidadMedidaRepository unidadMedidaRepository,
                               Validador validador,
                               SesionUsuario sesionUsuario) {
        this.unidadMedidaRepository = unidadMedidaRepository;
        this.validador = validador;
        this.sesionUsuario = sesionUsuario;
    }

    @Transactional(readOnly = true)
    public List<UnidadMedidaResponse> listar() {
        requerirLectura();
        return unidadMedidaRepository.findAll(Sort.by(Sort.Direction.ASC, "nombre"))
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public UnidadMedidaResponse obtener(Long id) {
        requerirLectura();
        return toResponse(buscar(id));
    }

    @Transactional
    public UnidadMedidaResponse crear(UnidadMedidaRequest request) {
        sesionUsuario.requerirRol(Roles.ADMINISTRADOR);
        validador.validar(request);
        validarFactor(request.factorBase());

        String nombre = request.nombre().trim();
        if (unidadMedidaRepository.existsByNombre(nombre)) {
            throw new ConflictoException("El nombre de la unidad ya existe");
        }

        UnidadMedida unidad = new UnidadMedida();
        unidad.setNombre(nombre);
        unidad.setSimbolo(request.simbolo().trim());
        unidad.setMagnitud(request.magnitud());
        unidad.setFactorBase(request.factorBase());
        unidad.setEstado(Estado.ACTIVO);
        return toResponse(unidadMedidaRepository.save(unidad));
    }

    @Transactional
    public UnidadMedidaResponse actualizar(Long id, UnidadMedidaRequest request) {
        sesionUsuario.requerirRol(Roles.ADMINISTRADOR);
        validador.validar(request);
        validarFactor(request.factorBase());

        UnidadMedida unidad = buscar(id);
        String nombre = request.nombre().trim();
        if (!nombre.equals(unidad.getNombre()) && unidadMedidaRepository.existsByNombre(nombre)) {
            throw new ConflictoException("El nombre de la unidad ya existe");
        }

        unidad.setNombre(nombre);
        unidad.setSimbolo(request.simbolo().trim());
        unidad.setMagnitud(request.magnitud());
        unidad.setFactorBase(request.factorBase());
        return toResponse(unidad);
    }

    @Transactional
    public UnidadMedidaResponse cambiarEstado(Long id, EstadoRequest request) {
        sesionUsuario.requerirRol(Roles.ADMINISTRADOR);
        validador.validar(request);

        UnidadMedida unidad = buscar(id);
        unidad.setEstado(request.estado());
        return toResponse(unidad);
    }

    private void validarFactor(BigDecimal factorBase) {
        if (factorBase == null || factorBase.signum() <= 0) {
            throw new ValidacionException("El factor base debe ser mayor que cero");
        }
    }

    private void requerirLectura() {
        sesionUsuario.requerirRol(
                Roles.ADMINISTRADOR, Roles.CAJERO, Roles.COMPRAS, Roles.ALMACEN);
    }

    private UnidadMedida buscar(Long id) {
        return unidadMedidaRepository.findById(id)
                .orElseThrow(() -> new NoEncontradoException("Unidad de medida", id));
    }

    private UnidadMedidaResponse toResponse(UnidadMedida unidad) {
        return new UnidadMedidaResponse(
                unidad.getId(),
                unidad.getNombre(),
                unidad.getSimbolo(),
                unidad.getMagnitud(),
                unidad.getFactorBase(),
                unidad.getEstado());
    }
}
