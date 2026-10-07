package com.domina.erp.configuracion.service;

import com.domina.erp.configuracion.dto.MedioPagoRequest;
import com.domina.erp.configuracion.dto.MedioPagoResponse;
import com.domina.erp.configuracion.entity.MedioPago;
import com.domina.erp.configuracion.repository.MedioPagoRepository;
import com.domina.erp.seguridad.Roles;
import com.domina.erp.shared.dto.EstadoRequest;
import com.domina.erp.shared.enums.Estado;
import com.domina.erp.shared.exception.ConflictoException;
import com.domina.erp.shared.exception.NoEncontradoException;
import com.domina.erp.shared.session.SesionUsuario;
import com.domina.erp.shared.validation.Validador;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class MedioPagoService {

    private final MedioPagoRepository medioPagoRepository;
    private final Validador validador;
    private final SesionUsuario sesionUsuario;

    public MedioPagoService(MedioPagoRepository medioPagoRepository,
                            Validador validador,
                            SesionUsuario sesionUsuario) {
        this.medioPagoRepository = medioPagoRepository;
        this.validador = validador;
        this.sesionUsuario = sesionUsuario;
    }

    @Transactional(readOnly = true)
    public List<MedioPagoResponse> listar() {
        requerirLectura();
        return medioPagoRepository.findAll(Sort.by(Sort.Direction.ASC, "nombre"))
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public MedioPagoResponse obtener(Long id) {
        requerirLectura();
        return toResponse(buscar(id));
    }

    @Transactional
    public MedioPagoResponse crear(MedioPagoRequest request) {
        sesionUsuario.requerirRol(Roles.ADMINISTRADOR);
        validador.validar(request);

        String nombre = request.nombre().trim();
        if (medioPagoRepository.existsByNombre(nombre)) {
            throw new ConflictoException("El nombre del medio de pago ya existe");
        }

        MedioPago medioPago = new MedioPago();
        medioPago.setNombre(nombre);
        medioPago.setTipo(request.tipo());
        medioPago.setEstado(Estado.ACTIVO);
        return toResponse(medioPagoRepository.save(medioPago));
    }

    @Transactional
    public MedioPagoResponse actualizar(Long id, MedioPagoRequest request) {
        sesionUsuario.requerirRol(Roles.ADMINISTRADOR);
        validador.validar(request);

        MedioPago medioPago = buscar(id);
        String nombre = request.nombre().trim();
        if (!nombre.equals(medioPago.getNombre()) && medioPagoRepository.existsByNombre(nombre)) {
            throw new ConflictoException("El nombre del medio de pago ya existe");
        }

        medioPago.setNombre(nombre);
        medioPago.setTipo(request.tipo());
        return toResponse(medioPago);
    }

    @Transactional
    public MedioPagoResponse cambiarEstado(Long id, EstadoRequest request) {
        sesionUsuario.requerirRol(Roles.ADMINISTRADOR);
        validador.validar(request);

        MedioPago medioPago = buscar(id);
        medioPago.setEstado(request.estado());
        return toResponse(medioPago);
    }

    private void requerirLectura() {
        sesionUsuario.requerirRol(Roles.ADMINISTRADOR, Roles.CAJERO);
    }

    private MedioPago buscar(Long id) {
        return medioPagoRepository.findById(id)
                .orElseThrow(() -> new NoEncontradoException("Medio de pago", id));
    }

    private MedioPagoResponse toResponse(MedioPago medioPago) {
        return new MedioPagoResponse(
                medioPago.getId(),
                medioPago.getNombre(),
                medioPago.getTipo(),
                medioPago.getEstado());
    }
}
