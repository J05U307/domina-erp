package com.domina.erp.configuracion.service;

import com.domina.erp.soporte.UsuariosDePrueba;
import com.domina.erp.configuracion.dto.MedioPagoRequest;
import com.domina.erp.configuracion.dto.MedioPagoResponse;
import com.domina.erp.configuracion.entity.TipoMedioPago;
import com.domina.erp.seguridad.dto.LoginRequest;
import com.domina.erp.seguridad.dto.UsuarioCreateRequest;
import com.domina.erp.seguridad.repository.RolRepository;
import com.domina.erp.seguridad.service.AuthService;
import com.domina.erp.seguridad.service.UsuarioService;
import com.domina.erp.shared.enums.Estado;
import com.domina.erp.shared.exception.ConflictoException;
import com.domina.erp.shared.exception.NoAutorizadoException;
import com.domina.erp.shared.session.SesionUsuario;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest
@Transactional
class MedioPagoServiceTest {

    @Autowired
    private MedioPagoService medioPagoService;

    @Autowired
    private UsuarioService usuarioService;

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
    void creaMedioDePago() {
        MedioPagoResponse creado = medioPagoService.crear(
                new MedioPagoRequest("Transferencia", TipoMedioPago.DIGITAL));

        assertEquals("Transferencia", creado.nombre());
        assertEquals(TipoMedioPago.DIGITAL, creado.tipo());
        assertEquals(Estado.ACTIVO, creado.estado());
    }

    @Test
    void rechazaNombreDuplicado() {
        medioPagoService.crear(new MedioPagoRequest("Transferencia", TipoMedioPago.DIGITAL));

        assertThrows(ConflictoException.class,
                () -> medioPagoService.crear(new MedioPagoRequest("Transferencia", TipoMedioPago.DIGITAL)));
    }

    @Test
    void unCajeroPuedeListarPeroNoCrear() {
        Long rolCajero = rolRepository.findByNombre("CAJERO").orElseThrow().getId();
        usuarioService.crear(new UsuarioCreateRequest(rolCajero, "Juan", "Pérez", "jcajero", "clave123"));

        sesionUsuario.cerrar();
        authService.iniciarSesion(new LoginRequest("jcajero", "clave123"));

        assertDoesNotThrow(() -> medioPagoService.listar());
        assertThrows(NoAutorizadoException.class,
                () -> medioPagoService.crear(new MedioPagoRequest("Otro", TipoMedioPago.OTRO)));
    }
}
