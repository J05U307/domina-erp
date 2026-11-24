package com.domina.erp.soporte;

import com.domina.erp.seguridad.Roles;
import com.domina.erp.seguridad.dto.LoginRequest;
import com.domina.erp.seguridad.dto.UsuarioSesionResponse;
import com.domina.erp.seguridad.entity.Usuario;
import com.domina.erp.seguridad.repository.RolRepository;
import com.domina.erp.seguridad.repository.UsuarioRepository;
import com.domina.erp.seguridad.service.AuthService;
import com.domina.erp.shared.enums.Estado;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Apoyo de tests: el ERP ya no trae usuario por defecto (V5), así que cada test que necesita
 * sesión crea (o reutiliza) su propio administrador de prueba.
 *
 * <p>Uso: {@code @Autowired UsuariosDePrueba usuariosPrueba;} y en el {@code @BeforeEach}
 * {@code usuariosPrueba.iniciarSesionAdministrador();}. En tests {@code @Transactional} el
 * usuario se revierte al terminar; en los que no lo son queda guardado y se reutiliza.
 */
@Component
public class UsuariosDePrueba {

    public static final String ADMIN = "prueba.admin";
    public static final String CLAVE = "clave123";

    private final UsuarioRepository usuarioRepository;
    private final RolRepository rolRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthService authService;

    public UsuariosDePrueba(UsuarioRepository usuarioRepository, RolRepository rolRepository,
                            PasswordEncoder passwordEncoder, AuthService authService) {
        this.usuarioRepository = usuarioRepository;
        this.rolRepository = rolRepository;
        this.passwordEncoder = passwordEncoder;
        this.authService = authService;
    }

    /** Devuelve el administrador de prueba, creándolo (o reactivándolo) si hace falta. */
    public Usuario administrador() {
        Usuario usuario = usuarioRepository.findByUsername(ADMIN).orElseGet(() -> {
            Usuario nuevo = new Usuario();
            nuevo.setRol(rolRepository.findByNombre(Roles.ADMINISTRADOR).orElseThrow());
            nuevo.setNombres("Admin");
            nuevo.setApellidos("Prueba");
            nuevo.setUsername(ADMIN);
            nuevo.setPasswordHash(passwordEncoder.encode(CLAVE));
            return nuevo;
        });
        usuario.setEstado(Estado.ACTIVO);
        return usuarioRepository.save(usuario);
    }

    /** Crea el administrador de prueba si falta e inicia sesión con él. */
    public UsuarioSesionResponse iniciarSesionAdministrador() {
        administrador();
        return authService.iniciarSesion(new LoginRequest(ADMIN, CLAVE));
    }
}
