package com.domina.erp.demo;

import com.domina.erp.demo.DatosCafeteria.UsuarioDemo;
import com.domina.erp.seguridad.dto.UsuarioCreateRequest;
import com.domina.erp.seguridad.dto.UsuarioResponse;
import com.domina.erp.seguridad.dto.UsuarioSesionResponse;
import com.domina.erp.seguridad.repository.RolRepository;
import com.domina.erp.seguridad.service.UsuarioService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.Optional;

/** Usuarios de prueba (cajero, compras, una administradora y almacén), creados por el administrador. */
@Component
@ConditionalOnProperty(name = ModoDemo.PROPIEDAD)
class EscenarioUsuarios {

    private static final Logger log = LoggerFactory.getLogger(EscenarioUsuarios.class);

    private final UsuarioService usuarioService;
    private final RolRepository rolRepository;
    private final ConsultasDemo consultas;
    private final Actuar actuar;

    EscenarioUsuarios(UsuarioService usuarioService, RolRepository rolRepository, ConsultasDemo consultas,
                      Actuar actuar) {
        this.usuarioService = usuarioService;
        this.rolRepository = rolRepository;
        this.consultas = consultas;
        this.actuar = actuar;
    }

    void cargar(ContextoDemo ctx) {
        for (UsuarioDemo u : DatosCafeteria.USUARIOS) {
            Optional<UsuarioSesionResponse> existente = consultas.usuario(u.username());
            if (existente.isPresent()) {
                log.info("El usuario '{}' ya existe (rol {}): no se crea ni se cambia su contraseña",
                        u.username(), existente.get().rol());
                ctx.usuarios.put(u.username(), existente.get());
                ctx.usuariosPreexistentes.add(u.username());
                continue;
            }
            Long idRol = rolRepository.findByNombre(u.rol()).orElseThrow().getId();
            UsuarioResponse creado = actuar.como(ctx.admin, () -> usuarioService.crear(
                    new UsuarioCreateRequest(idRol, u.nombres(), u.apellidos(), u.username(), u.password())));
            ctx.usuarios.put(u.username(), new UsuarioSesionResponse(creado.id(), creado.username(),
                    creado.nombres(), creado.apellidos(), u.rol()));
            ctx.sumar("Usuarios", 1);
        }
    }
}
