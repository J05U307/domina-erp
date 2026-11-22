package com.domina.erp.seguridad.service;

import com.domina.erp.seguridad.Roles;
import com.domina.erp.seguridad.dto.RolRequest;
import com.domina.erp.seguridad.dto.RolResponse;
import com.domina.erp.seguridad.entity.Rol;
import com.domina.erp.seguridad.repository.RolRepository;
import com.domina.erp.seguridad.repository.UsuarioRepository;
import com.domina.erp.shared.dto.EstadoRequest;
import com.domina.erp.shared.enums.Estado;
import com.domina.erp.shared.exception.NoEncontradoException;
import com.domina.erp.shared.exception.ReglaNegocioException;
import com.domina.erp.shared.session.SesionUsuario;
import com.domina.erp.shared.validation.Validador;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class RolService {

    public static final String ROLES_FIJOS = "ROLES_FIJOS";

    private final RolRepository rolRepository;
    private final UsuarioRepository usuarioRepository;
    private final Validador validador;
    private final SesionUsuario sesionUsuario;

    public RolService(RolRepository rolRepository, UsuarioRepository usuarioRepository,
                      Validador validador, SesionUsuario sesionUsuario) {
        this.rolRepository = rolRepository;
        this.usuarioRepository = usuarioRepository;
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

    /** Los roles son fijos: los permisos están programados por nombre de rol. */
    @Transactional
    public RolResponse crear(RolRequest request) {
        sesionUsuario.requerirRol(Roles.ADMINISTRADOR);
        throw rolesFijos("No se pueden crear roles: los cuatro roles del sistema son fijos");
    }

    /** Solo la descripción es editable; el nombre debe quedar igual. */
    @Transactional
    public RolResponse actualizar(Long id, RolRequest request) {
        sesionUsuario.requerirRol(Roles.ADMINISTRADOR);
        validador.validar(request);

        Rol rol = buscar(id);
        if (!rol.getNombre().equals(request.nombre().trim())) {
            throw rolesFijos("El nombre del rol no se puede cambiar: los roles son fijos");
        }
        rol.setDescripcion(request.descripcion());
        return toResponse(rol);
    }

    @Transactional
    public RolResponse cambiarEstado(Long id, EstadoRequest request) {
        sesionUsuario.requerirRol(Roles.ADMINISTRADOR);
        throw rolesFijos("Los roles son fijos: no se pueden activar ni desactivar");
    }

    /** Usuarios ACTIVOS con ese rol (para el panel de permisos). */
    @Transactional(readOnly = true)
    public long usuariosActivos(Long id) {
        sesionUsuario.requerirRol(Roles.ADMINISTRADOR);
        return usuarioRepository.countByRolIdAndEstado(buscar(id).getId(), Estado.ACTIVO);
    }

    private static ReglaNegocioException rolesFijos(String mensaje) {
        return new ReglaNegocioException(ROLES_FIJOS, mensaje);
    }

    private Rol buscar(Long id) {
        return rolRepository.findById(id)
                .orElseThrow(() -> new NoEncontradoException("Rol", id));
    }

    private RolResponse toResponse(Rol rol) {
        return new RolResponse(rol.getId(), rol.getNombre(), rol.getDescripcion(), rol.getEstado());
    }
}
