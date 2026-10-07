package com.domina.erp.seguridad.service;

import com.domina.erp.seguridad.dto.LoginRequest;
import com.domina.erp.seguridad.dto.RolRequest;
import com.domina.erp.seguridad.dto.RolResponse;
import com.domina.erp.seguridad.repository.RolRepository;
import com.domina.erp.shared.dto.EstadoRequest;
import com.domina.erp.shared.enums.Estado;
import com.domina.erp.shared.exception.ConflictoException;
import com.domina.erp.shared.session.SesionUsuario;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest
@Transactional
class RolServiceTest {

    @Autowired
    private RolService rolService;

    @Autowired
    private AuthService authService;

    @Autowired
    private SesionUsuario sesionUsuario;

    @Autowired
    private RolRepository rolRepository;

    @BeforeEach
    void iniciarSesionAdministrador() {
        sesionUsuario.cerrar();
        authService.iniciarSesion(new LoginRequest("admin", "admin123"));
    }

    @Test
    void creaRolActivo() {
        RolResponse creado = rolService.crear(new RolRequest("SUPERVISOR", "Supervisión de operaciones"));

        assertEquals("SUPERVISOR", creado.nombre());
        assertEquals(Estado.ACTIVO, creado.estado());
    }

    @Test
    void rechazaNombreDuplicado() {
        assertThrows(ConflictoException.class,
                () -> rolService.crear(new RolRequest("ADMINISTRADOR", "Duplicado")));
    }

    @Test
    void cambiaEstadoDelRol() {
        Long idCajero = rolRepository.findByNombre("CAJERO").orElseThrow().getId();

        RolResponse respuesta = rolService.cambiarEstado(idCajero, new EstadoRequest(Estado.INACTIVO));

        assertEquals(Estado.INACTIVO, respuesta.estado());
    }
}
