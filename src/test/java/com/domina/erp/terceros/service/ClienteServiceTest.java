package com.domina.erp.terceros.service;

import com.domina.erp.soporte.UsuariosDePrueba;
import com.domina.erp.seguridad.dto.LoginRequest;
import com.domina.erp.seguridad.dto.UsuarioCreateRequest;
import com.domina.erp.seguridad.repository.RolRepository;
import com.domina.erp.seguridad.service.AuthService;
import com.domina.erp.seguridad.service.UsuarioService;
import com.domina.erp.shared.dto.EstadoRequest;
import com.domina.erp.shared.enums.Estado;
import com.domina.erp.shared.exception.ConflictoException;
import com.domina.erp.shared.exception.NoAutorizadoException;
import com.domina.erp.shared.exception.ValidacionException;
import com.domina.erp.shared.session.SesionUsuario;
import com.domina.erp.terceros.dto.ClienteCreateRequest;
import com.domina.erp.terceros.dto.ClienteFiltro;
import com.domina.erp.terceros.dto.ClienteResponse;
import com.domina.erp.terceros.dto.ClienteResumenResponse;
import com.domina.erp.terceros.dto.ClienteUpdateRequest;
import com.domina.erp.terceros.entity.TipoCliente;
import com.domina.erp.terceros.entity.TipoDocumento;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@Transactional
class ClienteServiceTest {

    @Autowired
    private ClienteService clienteService;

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

    private ClienteCreateRequest persona(String dni, String nombres, String apellidos) {
        return new ClienteCreateRequest(TipoCliente.PERSONA, dni == null ? null : TipoDocumento.DNI, dni,
                nombres, apellidos, null, "999999999", "correo@ejemplo.com");
    }

    private ClienteCreateRequest empresa(String ruc, String razonSocial) {
        return new ClienteCreateRequest(TipoCliente.EMPRESA, TipoDocumento.RUC, ruc,
                null, null, razonSocial, null, null);
    }

    @Test
    void creaPersonaYEmpresaActivas() {
        ClienteResponse p = clienteService.crear(persona("12345678", "Josue", "Cusquisiban"));
        ClienteResponse e = clienteService.crear(empresa("20123456789", "Empresa Ejemplo S.A.C."));

        assertEquals(Estado.ACTIVO, p.estado());
        assertEquals("Josue Cusquisiban", p.nombreMostrado());
        assertEquals("Empresa Ejemplo S.A.C.", e.nombreMostrado());
    }

    @Test
    void personaExigeNombresYApellidos() {
        ValidacionException ex = assertThrows(ValidacionException.class,
                () -> clienteService.crear(persona(null, "Josue", "  ")));
        assertTrue(ex.getDetalles().stream().anyMatch(d -> d.campo().equals("apellidos")));
        assertThrows(ValidacionException.class, () -> clienteService.crear(persona(null, null, "Ruiz")));
    }

    @Test
    void empresaExigeRazonSocial() {
        ValidacionException ex = assertThrows(ValidacionException.class,
                () -> clienteService.crear(empresa("20111111111", " ")));
        assertTrue(ex.getDetalles().stream().anyMatch(d -> d.campo().equals("razonSocial")));
    }

    @Test
    void empresaNoGuardaNombresDePersona() {
        ClienteResponse e = clienteService.crear(new ClienteCreateRequest(TipoCliente.EMPRESA, null, null,
                "Sobra", "Sobra", "Mi Empresa", null, null));
        assertNull(e.nombres());
        assertNull(e.apellidos());
    }

    @Test
    void documentoEsOpcional() {
        ClienteResponse a = clienteService.crear(persona(null, "Ana", "Sin Documento"));
        ClienteResponse b = clienteService.crear(new ClienteCreateRequest(TipoCliente.PERSONA, TipoDocumento.DNI, "  ",
                "Luis", "Sin Documento", null, null, null));
        assertNull(a.numeroDocumento());
        assertNull(b.numeroDocumento());
        assertNull(b.tipoDocumento());
    }

    @Test
    void documentoDuplicadoSeRechazaAlCrearYAlActualizar() {
        clienteService.crear(persona("87654321", "Ana", "Ruiz"));
        ConflictoException ex = assertThrows(ConflictoException.class,
                () -> clienteService.crear(persona("87654321", "Otra", "Persona")));
        assertEquals(ClienteService.DOCUMENTO_DUPLICADO, ex.getCodigo());

        ClienteResponse otro = clienteService.crear(persona("11112222", "Luis", "Paz"));
        assertThrows(ConflictoException.class, () -> clienteService.actualizar(otro.id(),
                new ClienteUpdateRequest(TipoCliente.PERSONA, TipoDocumento.DNI, "87654321",
                        "Luis", "Paz", null, null, null)));
    }

    @Test
    void actualizarConservandoSuPropioDocumentoEsValido() {
        ClienteResponse c = clienteService.crear(persona("33334444", "Eva", "Luna"));
        ClienteResponse actualizado = clienteService.actualizar(c.id(),
                new ClienteUpdateRequest(TipoCliente.PERSONA, TipoDocumento.DNI, "33334444",
                        "Eva María", "Luna", null, null, null));
        assertEquals("Eva María Luna", actualizado.nombreMostrado());
    }

    @Test
    void numeroDeDocumentoSinTipoSeRechaza() {
        ValidacionException ex = assertThrows(ValidacionException.class, () -> clienteService.crear(
                new ClienteCreateRequest(TipoCliente.PERSONA, null, "55556666", "A", "B", null, null, null)));
        assertTrue(ex.getDetalles().stream().anyMatch(d -> d.campo().equals("tipoDocumento")));
    }

    @Test
    void correoInvalidoSeRechaza() {
        assertThrows(ValidacionException.class, () -> clienteService.crear(
                new ClienteCreateRequest(TipoCliente.PERSONA, null, null, "A", "B", null, null, "no-es-correo")));
    }

    @Test
    void buscaPorNombreApellidoNombreCompletoYRazonSocial() {
        clienteService.crear(persona("10000001", "Zacarías", "TESTQuispe"));
        clienteService.crear(empresa("20000000001", "TESTCafé Andino S.A.C."));

        assertEquals(1, listar("zacar").getTotalElements());
        assertEquals(1, listar("testquispe").getTotalElements());
        assertEquals(1, listar("Zacarías TESTQ").getTotalElements());
        assertEquals(1, listar("café andino").getTotalElements());
    }

    @Test
    void buscaPorNumeroDeDocumento() {
        clienteService.crear(persona("47474747", "Rosa", "Mendoza"));
        Page<ClienteResponse> r = listar("474747");
        assertEquals(1, r.getTotalElements());
        assertEquals("47474747", r.getContent().get(0).numeroDocumento());
    }

    @Test
    void filtraPorTipoYEstado() {
        clienteService.crear(persona(null, "TESTFiltro", "Persona"));
        ClienteResponse e = clienteService.crear(empresa(null, "TESTFiltro Empresa"));
        clienteService.cambiarEstado(e.id(), new EstadoRequest(Estado.INACTIVO));

        assertEquals(1, clienteService.listar(new ClienteFiltro("testfiltro", null, TipoCliente.EMPRESA),
                PageRequest.of(0, 10)).getTotalElements());
        assertEquals(1, clienteService.listar(new ClienteFiltro("testfiltro", Estado.ACTIVO, null),
                PageRequest.of(0, 10)).getTotalElements());
        assertEquals(2, clienteService.listar(new ClienteFiltro("testfiltro", null, null),
                PageRequest.of(0, 10)).getTotalElements());
    }

    @Test
    void buscarActivosParaComboExcluyeInactivosYRespetaLimite() {
        clienteService.crear(persona(null, "TESTCombo", "Uno"));
        clienteService.crear(persona(null, "TESTCombo", "Dos"));
        ClienteResponse inactivo = clienteService.crear(persona(null, "TESTCombo", "Tres"));
        clienteService.cambiarEstado(inactivo.id(), new EstadoRequest(Estado.INACTIVO));

        List<ClienteResumenResponse> todos = clienteService.buscarActivos("testcombo", 10);
        assertEquals(2, todos.size());
        assertEquals(1, clienteService.buscarActivos("testcombo", 1).size());
    }

    @Test
    void cajeroGestionaClientesYComprasNoTieneAcceso() {
        crearUsuario("CAJERO", "ccajero");
        crearUsuario("COMPRAS", "ccompras");

        sesionUsuario.cerrar();
        authService.iniciarSesion(new LoginRequest("ccajero", "clave123"));
        assertDoesNotThrow(() -> clienteService.crear(persona(null, "Desde", "Caja")));
        assertDoesNotThrow(() -> clienteService.buscarActivos("desde", 5));

        sesionUsuario.cerrar();
        authService.iniciarSesion(new LoginRequest("ccompras", "clave123"));
        assertThrows(NoAutorizadoException.class, () -> clienteService.listar(null, PageRequest.of(0, 10)));
        assertThrows(NoAutorizadoException.class, () -> clienteService.crear(persona(null, "X", "Y")));
    }

    private void crearUsuario(String rol, String username) {
        Long idRol = rolRepository.findByNombre(rol).orElseThrow().getId();
        usuarioService.crear(new UsuarioCreateRequest(idRol, "Test", rol, username, "clave123"));
    }

    private Page<ClienteResponse> listar(String buscar) {
        return clienteService.listar(new ClienteFiltro(buscar, null, null), PageRequest.of(0, 10));
    }
}
