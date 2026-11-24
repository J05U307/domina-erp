package com.domina.erp.instalacion.service;

import com.domina.erp.instalacion.dto.AdministradorInicialRequest;
import com.domina.erp.seguridad.Roles;
import com.domina.erp.seguridad.dto.RolResumenResponse;
import com.domina.erp.seguridad.dto.UsuarioResponse;
import com.domina.erp.seguridad.entity.Rol;
import com.domina.erp.seguridad.entity.Usuario;
import com.domina.erp.seguridad.repository.RolRepository;
import com.domina.erp.seguridad.repository.UsuarioRepository;
import com.domina.erp.shared.enums.Estado;
import com.domina.erp.shared.exception.ConflictoException;
import com.domina.erp.shared.exception.DetalleError;
import com.domina.erp.shared.exception.ValidacionException;
import com.domina.erp.shared.validation.Validador;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.PersistenceContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Primer arranque del ERP: el sistema no trae usuarios por defecto, así que mientras no
 * exista ningún administrador ACTIVO la UI muestra "Configuración inicial" en lugar del
 * login. No requiere sesión.
 *
 * <p>Concurrencia (varias cajas contra la misma BD): {@link #crearAdministradorInicial}
 * bloquea la fila del rol ADMINISTRADOR con {@code PESSIMISTIC_WRITE} ({@code SELECT ...
 * FOR UPDATE} en H2 y PostgreSQL) antes de comprobar si ya hay un administrador. Dos PCs
 * que guardan a la vez quedan en serie: la segunda espera, ve el administrador recién
 * creado y recibe {@code INSTALACION_COMPLETADA}.
 */
@Service
public class InstalacionService {

    public static final String INSTALACION_COMPLETADA = "INSTALACION_COMPLETADA";

    private static final Logger log = LoggerFactory.getLogger(InstalacionService.class);

    private final UsuarioRepository usuarioRepository;
    private final RolRepository rolRepository;
    private final PasswordEncoder passwordEncoder;
    private final Validador validador;

    @PersistenceContext
    private EntityManager entityManager;

    public InstalacionService(UsuarioRepository usuarioRepository,
                              RolRepository rolRepository,
                              PasswordEncoder passwordEncoder,
                              Validador validador) {
        this.usuarioRepository = usuarioRepository;
        this.rolRepository = rolRepository;
        this.passwordEncoder = passwordEncoder;
        this.validador = validador;
    }

    /** {@code true} si no existe ningún usuario ACTIVO con rol ADMINISTRADOR. */
    @Transactional(readOnly = true)
    public boolean requiereConfiguracionInicial() {
        return rolRepository.findByNombre(Roles.ADMINISTRADOR)
                .map(rol -> usuarioRepository.countByRolIdAndEstado(rol.getId(), Estado.ACTIVO) == 0)
                .orElse(true);
    }

    /**
     * Crea el primer administrador. Solo funciona mientras no haya ninguno activo; si ya
     * existe lanza {@link ConflictoException} con código {@value #INSTALACION_COMPLETADA}.
     * No inicia sesión: la UI pasa al login.
     */
    @Transactional
    public UsuarioResponse crearAdministradorInicial(AdministradorInicialRequest request) {
        validador.validar(request);
        if (!request.password().equals(request.confirmacion())) {
            throw new ValidacionException("Las contraseñas no coinciden",
                    List.of(new DetalleError("confirmacion", "Las contraseñas no coinciden")));
        }

        Rol rolAdmin = rolRepository.findByNombre(Roles.ADMINISTRADOR)
                .orElseThrow(() -> new IllegalStateException(
                        "No existe el rol " + Roles.ADMINISTRADOR + " en la base de datos"));
        // Serializa a las cajas que intentan instalar a la vez (FOR UPDATE sobre el rol).
        rolAdmin = entityManager.find(Rol.class, rolAdmin.getId(), LockModeType.PESSIMISTIC_WRITE);

        if (usuarioRepository.countByRolIdAndEstado(rolAdmin.getId(), Estado.ACTIVO) > 0) {
            throw new ConflictoException(INSTALACION_COMPLETADA,
                    "El sistema ya tiene un administrador. Inicia sesión con tu cuenta.");
        }

        String username = request.username().trim();
        if (usuarioRepository.existsByUsername(username)) {
            throw new ConflictoException("USERNAME_DUPLICADO", "El nombre de usuario ya está en uso");
        }

        Usuario admin = new Usuario();
        admin.setRol(rolAdmin);
        admin.setNombres(request.nombres().trim());
        admin.setApellidos(request.apellidos().trim());
        admin.setUsername(username);
        admin.setPasswordHash(passwordEncoder.encode(request.password()));
        admin.setEstado(Estado.ACTIVO);
        Usuario guardado = usuarioRepository.save(admin);
        log.info("Configuración inicial completada: administrador '{}' creado", username);

        return new UsuarioResponse(guardado.getId(),
                new RolResumenResponse(rolAdmin.getId(), rolAdmin.getNombre()),
                guardado.getNombres(), guardado.getApellidos(), guardado.getUsername(),
                guardado.getEstado());
    }
}
