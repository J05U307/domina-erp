package com.domina.erp.seguridad.config;

import com.domina.erp.seguridad.Roles;
import com.domina.erp.seguridad.entity.Rol;
import com.domina.erp.seguridad.entity.Usuario;
import com.domina.erp.seguridad.repository.RolRepository;
import com.domina.erp.seguridad.repository.UsuarioRepository;
import com.domina.erp.shared.enums.Estado;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class AdministradorInicial implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdministradorInicial.class);
    private static final String USERNAME = "admin";
    private static final String PASSWORD = "admin123";

    private final UsuarioRepository usuarioRepository;
    private final RolRepository rolRepository;
    private final PasswordEncoder passwordEncoder;

    public AdministradorInicial(UsuarioRepository usuarioRepository,
                                RolRepository rolRepository,
                                PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.rolRepository = rolRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (usuarioRepository.count() > 0) {
            return;
        }

        Rol rol = rolRepository.findByNombre(Roles.ADMINISTRADOR)
                .orElseThrow(() -> new IllegalStateException(
                        "No existe el rol " + Roles.ADMINISTRADOR + " en la base de datos"));

        Usuario admin = new Usuario();
        admin.setRol(rol);
        admin.setNombres("Administrador");
        admin.setApellidos("Sistema");
        admin.setUsername(USERNAME);
        admin.setPasswordHash(passwordEncoder.encode(PASSWORD));
        admin.setEstado(Estado.ACTIVO);
        usuarioRepository.save(admin);

        log.info("Usuario administrador inicial creado: {}", USERNAME);
    }
}
