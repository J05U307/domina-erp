package com.domina.erp.seguridad.service;

import com.domina.erp.seguridad.dto.LoginRequest;
import com.domina.erp.seguridad.dto.UsuarioSesionResponse;
import com.domina.erp.seguridad.entity.Usuario;
import com.domina.erp.seguridad.repository.UsuarioRepository;
import com.domina.erp.shared.enums.Estado;
import com.domina.erp.shared.exception.ReglaNegocioException;
import com.domina.erp.shared.session.SesionUsuario;
import com.domina.erp.shared.validation.Validador;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final Validador validador;
    private final SesionUsuario sesionUsuario;

    public AuthService(UsuarioRepository usuarioRepository,
                       PasswordEncoder passwordEncoder,
                       Validador validador,
                       SesionUsuario sesionUsuario) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.validador = validador;
        this.sesionUsuario = sesionUsuario;
    }

    @Transactional(readOnly = true)
    public UsuarioSesionResponse iniciarSesion(LoginRequest request) {
        validador.validar(request);

        Usuario usuario = usuarioRepository.findByUsername(request.username().trim())
                .orElseThrow(this::credencialesInvalidas);

        if (usuario.getEstado() != Estado.ACTIVO) {
            throw new ReglaNegocioException("USUARIO_INACTIVO", "El usuario está inactivo");
        }
        if (!passwordEncoder.matches(request.password(), usuario.getPasswordHash())) {
            throw credencialesInvalidas();
        }

        UsuarioSesionResponse sesion = toSesion(usuario);
        sesionUsuario.iniciar(sesion);
        return sesion;
    }

    public void cerrarSesion() {
        sesionUsuario.cerrar();
    }

    @Transactional(readOnly = true)
    public UsuarioSesionResponse usuarioActual() {
        sesionUsuario.requerirSesion();
        return sesionUsuario.getUsuario();
    }

    private ReglaNegocioException credencialesInvalidas() {
        return new ReglaNegocioException("CREDENCIALES_INVALIDAS", "Usuario o contraseña incorrectos");
    }

    private UsuarioSesionResponse toSesion(Usuario usuario) {
        return new UsuarioSesionResponse(
                usuario.getId(),
                usuario.getUsername(),
                usuario.getNombres(),
                usuario.getApellidos(),
                usuario.getRol().getNombre());
    }
}
