package com.domina.erp.seguridad.service;

import com.domina.erp.seguridad.Roles;
import com.domina.erp.seguridad.dto.CambioPasswordRequest;
import com.domina.erp.seguridad.dto.RolResumenResponse;
import com.domina.erp.seguridad.dto.UsuarioCreateRequest;
import com.domina.erp.seguridad.dto.UsuarioFiltro;
import com.domina.erp.seguridad.dto.UsuarioResponse;
import com.domina.erp.seguridad.dto.UsuarioUpdateRequest;
import com.domina.erp.seguridad.entity.Rol;
import com.domina.erp.seguridad.entity.Usuario;
import com.domina.erp.seguridad.repository.RolRepository;
import com.domina.erp.seguridad.repository.UsuarioRepository;
import com.domina.erp.shared.dto.EstadoRequest;
import com.domina.erp.shared.enums.Estado;
import com.domina.erp.shared.exception.ConflictoException;
import com.domina.erp.shared.exception.NoEncontradoException;
import com.domina.erp.shared.exception.ReglaNegocioException;
import com.domina.erp.shared.session.SesionUsuario;
import com.domina.erp.shared.validation.Validador;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final RolRepository rolRepository;
    private final PasswordEncoder passwordEncoder;
    private final Validador validador;
    private final SesionUsuario sesionUsuario;

    public UsuarioService(UsuarioRepository usuarioRepository,
                          RolRepository rolRepository,
                          PasswordEncoder passwordEncoder,
                          Validador validador,
                          SesionUsuario sesionUsuario) {
        this.usuarioRepository = usuarioRepository;
        this.rolRepository = rolRepository;
        this.passwordEncoder = passwordEncoder;
        this.validador = validador;
        this.sesionUsuario = sesionUsuario;
    }

    @Transactional(readOnly = true)
    public Page<UsuarioResponse> listar(UsuarioFiltro filtro, Pageable pageable) {
        sesionUsuario.requerirRol(Roles.ADMINISTRADOR);

        String buscar = filtro == null ? null : filtro.buscar();
        Estado estado = filtro == null ? null : filtro.estado();
        boolean sinBuscar = buscar == null || buscar.isBlank();

        if (sinBuscar && estado == null) {
            return usuarioRepository.findAll(pageable).map(this::toResponse);
        }
        return usuarioRepository.buscar(sinBuscar ? null : buscar.trim(), estado, pageable)
                .map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public UsuarioResponse obtener(Long id) {
        sesionUsuario.requerirRol(Roles.ADMINISTRADOR);
        return toResponse(buscar(id));
    }

    @Transactional
    public UsuarioResponse crear(UsuarioCreateRequest request) {
        sesionUsuario.requerirRol(Roles.ADMINISTRADOR);
        validador.validar(request);

        String username = request.username().trim();
        if (usuarioRepository.existsByUsername(username)) {
            throw new ConflictoException("USERNAME_DUPLICADO", "El nombre de usuario ya está en uso");
        }

        Usuario usuario = new Usuario();
        usuario.setRol(buscarRolActivo(request.idRol()));
        usuario.setNombres(request.nombres().trim());
        usuario.setApellidos(request.apellidos().trim());
        usuario.setUsername(username);
        usuario.setPasswordHash(passwordEncoder.encode(request.password()));
        usuario.setEstado(Estado.ACTIVO);
        return toResponse(usuarioRepository.save(usuario));
    }

    @Transactional
    public UsuarioResponse actualizar(Long id, UsuarioUpdateRequest request) {
        sesionUsuario.requerirRol(Roles.ADMINISTRADOR);
        validador.validar(request);

        Usuario usuario = buscar(id);
        usuario.setRol(buscarRolActivo(request.idRol()));
        usuario.setNombres(request.nombres().trim());
        usuario.setApellidos(request.apellidos().trim());
        return toResponse(usuario);
    }

    @Transactional
    public UsuarioResponse cambiarEstado(Long id, EstadoRequest request) {
        sesionUsuario.requerirRol(Roles.ADMINISTRADOR);
        validador.validar(request);

        Usuario usuario = buscar(id);
        boolean esUsuarioActual = usuario.getId().equals(sesionUsuario.getUsuario().id());
        if (request.estado() == Estado.INACTIVO && esUsuarioActual) {
            throw new ReglaNegocioException("No puede desactivar su propio usuario");
        }

        usuario.setEstado(request.estado());
        return toResponse(usuario);
    }

    @Transactional
    public void cambiarPassword(Long id, CambioPasswordRequest request) {
        sesionUsuario.requerirRol(Roles.ADMINISTRADOR);
        validador.validar(request);

        Usuario usuario = buscar(id);
        usuario.setPasswordHash(passwordEncoder.encode(request.passwordNueva()));
    }

    private Usuario buscar(Long id) {
        return usuarioRepository.findById(id)
                .orElseThrow(() -> new NoEncontradoException("Usuario", id));
    }

    private Rol buscarRolActivo(Long idRol) {
        Rol rol = rolRepository.findById(idRol)
                .orElseThrow(() -> new NoEncontradoException("Rol", idRol));
        if (rol.getEstado() != Estado.ACTIVO) {
            throw new ReglaNegocioException("El rol seleccionado no está activo");
        }
        return rol;
    }

    private UsuarioResponse toResponse(Usuario usuario) {
        Rol rol = usuario.getRol();
        RolResumenResponse rolResumen = rol == null
                ? null
                : new RolResumenResponse(rol.getId(), rol.getNombre());
        return new UsuarioResponse(
                usuario.getId(),
                rolResumen,
                usuario.getNombres(),
                usuario.getApellidos(),
                usuario.getUsername(),
                usuario.getEstado());
    }
}
