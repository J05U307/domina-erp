package com.domina.erp.seguridad.service;

import com.domina.erp.soporte.UsuariosDePrueba;
import com.domina.erp.seguridad.dto.LoginRequest;
import com.domina.erp.seguridad.dto.RolRequest;
import com.domina.erp.seguridad.dto.RolResponse;
import com.domina.erp.seguridad.repository.RolRepository;
import com.domina.erp.shared.dto.EstadoRequest;
import com.domina.erp.shared.enums.Estado;
import com.domina.erp.shared.exception.ReglaNegocioException;
import com.domina.erp.shared.session.SesionUsuario;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@Transactional
class RolServiceTest {

    @Autowired
    private RolService rolService;

    @Autowired
    private AuthService authService;
    @Autowired private UsuariosDePrueba usuariosPrueba;

    @Autowired
    private SesionUsuario sesionUsuario;

    @Autowired
    private RolRepository rolRepository;

    @BeforeEach
    void iniciarSesionAdministrador() {
        sesionUsuario.cerrar();
        usuariosPrueba.iniciarSesionAdministrador();
    }

    @Test
    void noSePermiteCrearRoles() {
        ReglaNegocioException e = assertThrows(ReglaNegocioException.class,
                () -> rolService.crear(new RolRequest("SUPERVISOR", "Supervisión de operaciones")));
        assertEquals("ROLES_FIJOS", e.getCodigo());
    }

    @Test
    void noSePermiteRenombrarNiDesactivar() {
        Long idCajero = rolRepository.findByNombre("CAJERO").orElseThrow().getId();

        assertEquals("ROLES_FIJOS", assertThrows(ReglaNegocioException.class,
                () -> rolService.actualizar(idCajero, new RolRequest("VENDEDOR", "x"))).getCodigo());
        assertEquals("ROLES_FIJOS", assertThrows(ReglaNegocioException.class,
                () -> rolService.cambiarEstado(idCajero, new EstadoRequest(Estado.INACTIVO))).getCodigo());
    }

    @Test
    void editaSoloLaDescripcion() {
        Long idCajero = rolRepository.findByNombre("CAJERO").orElseThrow().getId();

        RolResponse r = rolService.actualizar(idCajero, new RolRequest("CAJERO", "Atiende el mostrador"));

        assertEquals("CAJERO", r.nombre());
        assertEquals("Atiende el mostrador", r.descripcion());
        assertEquals(Estado.ACTIVO, r.estado());
    }

    @Test
    void cuentaUsuariosActivosDelRol() {
        Long idAdmin = rolRepository.findByNombre("ADMINISTRADOR").orElseThrow().getId();

        assertTrue(rolService.usuariosActivos(idAdmin) >= 1);
    }
}
