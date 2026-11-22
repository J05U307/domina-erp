package com.domina.erp.catalogo.service;

import com.domina.erp.soporte.UsuariosDePrueba;
import com.domina.erp.catalogo.dto.CategoriaRequest;
import com.domina.erp.catalogo.dto.CategoriaResponse;
import com.domina.erp.seguridad.dto.LoginRequest;
import com.domina.erp.seguridad.dto.UsuarioCreateRequest;
import com.domina.erp.seguridad.repository.RolRepository;
import com.domina.erp.seguridad.service.AuthService;
import com.domina.erp.seguridad.service.UsuarioService;
import com.domina.erp.shared.dto.EstadoRequest;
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
class CategoriaServiceTest {

    @Autowired
    private CategoriaService categoriaService;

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
    void creaCategoriaActiva() {
        CategoriaResponse creada = categoriaService.crear(new CategoriaRequest("Cafés", "Bebidas de café"));

        assertEquals("Cafés", creada.nombre());
        assertEquals(Estado.ACTIVO, creada.estado());
    }

    @Test
    void rechazaNombreDuplicado() {
        categoriaService.crear(new CategoriaRequest("Cafés", null));

        assertThrows(ConflictoException.class,
                () -> categoriaService.crear(new CategoriaRequest("Cafés", null)));
    }

    @Test
    void cambiaEstadoDeCategoria() {
        CategoriaResponse creada = categoriaService.crear(new CategoriaRequest("Bebidas", null));

        CategoriaResponse respuesta = categoriaService.cambiarEstado(
                creada.id(), new EstadoRequest(Estado.INACTIVO));

        assertEquals(Estado.INACTIVO, respuesta.estado());
    }

    @Test
    void unCajeroPuedeListarPeroNoCrear() {
        Long rolCajero = rolRepository.findByNombre("CAJERO").orElseThrow().getId();
        usuarioService.crear(new UsuarioCreateRequest(rolCajero, "Juan", "Pérez", "jcajero", "clave123"));

        sesionUsuario.cerrar();
        authService.iniciarSesion(new LoginRequest("jcajero", "clave123"));

        assertDoesNotThrow(() -> categoriaService.listar());
        assertThrows(NoAutorizadoException.class,
                () -> categoriaService.crear(new CategoriaRequest("Nueva", null)));
    }
}
