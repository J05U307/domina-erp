package com.domina.erp.seguridad.service;

import com.domina.erp.seguridad.Roles;
import com.domina.erp.seguridad.dto.RolRequest;
import com.domina.erp.seguridad.dto.RolResponse;
import com.domina.erp.seguridad.entity.Rol;
import com.domina.erp.seguridad.repository.RolRepository;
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
public class RolService {

    private final RolRepository rolRepository;
    private final Validador validador;
    private final SesionUsuario sesionUsuario;

    public RolService(RolRepository rolRepository, Validador validador, SesionUsuario sesionUsuario) {
        this.rolRepository = rolRepository;
        this.validador = validador;
        this.sesionUsuario = sesionUsuario;
    }

    @Transactional(readOnly = true)
    public List<RolResponse> listar() {
        sesionUsuario.requerirRol(Roles.ADMINISTRADOR);
        return rolRepository.findAll(Sort.by(Sort.Direction.ASC, "nombre"))
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public RolResponse obtener(Long id) {
        sesionUsuario.requerirRol(Roles.ADMINISTRADOR);
        return toResponse(buscar(id));
    }

    @Transactional
    public RolResponse crear(RolRequest request) {
        sesionUsuario.requerirRol(Roles.ADMINISTRADOR);
        validador.validar(request);

        String nombre = request.nombre().trim();
        if (rolRepository.existsByNombre(nombre)) {
            throw new ConflictoException("El nombre del rol ya existe");
        }

        Rol rol = new Rol();
        rol.setNombre(nombre);
        rol.setDescripcion(request.descripcion());
        rol.setEstado(Estado.ACTIVO);
        return toResponse(rolRepository.save(rol));
    }

    @Transactional
    public RolResponse actualizar(Long id, RolRequest request) {
        sesionUsuario.requerirRol(Roles.ADMINISTRADOR);
        validador.validar(request);

        Rol rol = buscar(id);
        String nombre = request.nombre().trim();
        if (!nombre.equals(rol.getNombre()) && rolRepository.existsByNombre(nombre)) {
            throw new ConflictoException("El nombre del rol ya existe");
        }

        rol.setNombre(nombre);
        rol.setDescripcion(request.descripcion());
        return toResponse(rol);
    }

    @Transactional
    public RolResponse cambiarEstado(Long id, EstadoRequest request) {
        sesionUsuario.requerirRol(Roles.ADMINISTRADOR);
        validador.validar(request);

        Rol rol = buscar(id);
        rol.setEstado(request.estado());
        return toResponse(rol);
    }

    private Rol buscar(Long id) {
        return rolRepository.findById(id)
                .orElseThrow(() -> new NoEncontradoException("Rol", id));
    }

    private RolResponse toResponse(Rol rol) {
        return new RolResponse(rol.getId(), rol.getNombre(), rol.getDescripcion(), rol.getEstado());
    }
}
