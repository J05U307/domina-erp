package com.domina.erp.seguridad.service;

import com.domina.erp.soporte.UsuariosDePrueba;
import com.domina.erp.seguridad.dto.LoginRequest;
import com.domina.erp.seguridad.dto.UsuarioCreateRequest;
import com.domina.erp.seguridad.dto.UsuarioResponse;
import com.domina.erp.seguridad.entity.Rol;
import com.domina.erp.seguridad.entity.Usuario;
import com.domina.erp.seguridad.repository.RolRepository;
import com.domina.erp.seguridad.repository.UsuarioRepository;
import com.domina.erp.shared.dto.EstadoRequest;
import com.domina.erp.shared.enums.Estado;
import com.domina.erp.shared.exception.ConflictoException;
import com.domina.erp.shared.exception.ReglaNegocioException;
import com.domina.erp.shared.session.SesionUsuario;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@Transactional
class UsuarioServiceTest {

    @Autowired
    private UsuarioService usuarioService;

    @Autowired
    private AuthService authService;
    @Autowired private UsuariosDePrueba usuariosPrueba;

    @Autowired
    private SesionUsuario sesionUsuario;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private RolRepository rolRepository;

    @BeforeEach
    void iniciarSesionAdministrador() {
        sesionUsuario.cerrar();
        usuariosPrueba.iniciarSesionAdministrador();
    }

    private Long rolId(String nombre) {
        return rolRepository.findByNombre(nombre).orElseThrow().getId();
    }

    @Test
    void creaUsuarioConPasswordHasheado() {
        UsuarioResponse creado = usuarioService.crear(
                new UsuarioCreateRequest(rolId("CAJERO"), "Juan", "Pérez", "jperez", "clave123"));

        assertEquals("jperez", creado.username());
        assertEquals("CAJERO", creado.rol().nombre());
        assertEquals(Estado.ACTIVO, creado.estado());

        Usuario guardado = usuarioRepository.findByUsername("jperez").orElseThrow();
        assertNotEquals("clave123", guardado.getPasswordHash());
        assertTrue(guardado.getPasswordHash().startsWith("$2"));
    }

    @Test
    void rechazaUsernameDuplicado() {
        usuarioService.crear(
                new UsuarioCreateRequest(rolId("CAJERO"), "Juan", "Pérez", "jperez", "clave123"));

        ConflictoException ex = assertThrows(ConflictoException.class, () -> usuarioService.crear(
                new UsuarioCreateRequest(rolId("CAJERO"), "Otro", "Pérez", "jperez", "clave123")));

        assertEquals("USERNAME_DUPLICADO", ex.getCodigo());
    }

    @Test
    void rechazaRolInactivo() {
        Long idCajero = rolId("CAJERO");
        Rol cajero = rolRepository.findById(idCajero).orElseThrow();
        cajero.setEstado(Estado.INACTIVO);

        assertThrows(ReglaNegocioException.class, () -> usuarioService.crear(
                new UsuarioCreateRequest(idCajero, "Juan", "Pérez", "jperez", "clave123")));
    }

    @Test
    void noPermiteDesactivarAlUsuarioActual() {
        Long idAdmin = sesionUsuario.getUsuario().id();

        assertThrows(ReglaNegocioException.class, () -> usuarioService.cambiarEstado(
                idAdmin, new EstadoRequest(Estado.INACTIVO)));
    }

    @Test
    void listaUsuariosFiltrandoPorTexto() {
        usuarioService.crear(
                new UsuarioCreateRequest(rolId("CAJERO"), "Juan", "Pérez", "jperez", "clave123"));

        var resultado = usuarioService.listar(
                new com.domina.erp.seguridad.dto.UsuarioFiltro("jperez", null),
                org.springframework.data.domain.PageRequest.of(0, 10));

        assertEquals(1, resultado.getTotalElements());
        assertEquals("jperez", resultado.getContent().get(0).username());
    }
}
