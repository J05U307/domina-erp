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
import com.domina.erp.terceros.dto.ProveedorFiltro;
import com.domina.erp.terceros.dto.ProveedorRequest;
import com.domina.erp.terceros.dto.ProveedorResponse;
import com.domina.erp.terceros.entity.TipoDocumento;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest
@Transactional
class ProveedorServiceTest {

    @Autowired
    private ProveedorService proveedorService;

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

    private ProveedorRequest proveedor(String ruc, String nombre) {
        return new ProveedorRequest(ruc == null ? null : TipoDocumento.RUC, ruc, nombre,
                "999999999", "ventas@proveedor.com");
    }

    @Test
    void creaProveedorActivo() {
        ProveedorResponse p = proveedorService.crear(proveedor("20123456789", "Proveedor Café S.A.C."));
        assertEquals(Estado.ACTIVO, p.estado());
        assertEquals(TipoDocumento.RUC, p.tipoDocumento());
    }

    @Test
    void nombreRazonSocialEsObligatorio() {
        assertThrows(ValidacionException.class, () -> proveedorService.crear(proveedor(null, " ")));
    }

    @Test
    void documentoOpcionalPeroUnico() {
        ProveedorResponse sinDoc = proveedorService.crear(proveedor(null, "Mercado Local"));
        assertNull(sinDoc.numeroDocumento());
        proveedorService.crear(proveedor(null, "Otro sin documento"));

        proveedorService.crear(proveedor("20999999999", "Lácteos SAC"));
        ConflictoException ex = assertThrows(ConflictoException.class,
                () -> proveedorService.crear(proveedor("20999999999", "Copia SAC")));
        assertEquals(ProveedorService.DOCUMENTO_DUPLICADO, ex.getCodigo());

        ProveedorResponse otro = proveedorService.crear(proveedor("20888888888", "Harinas SAC"));
        assertThrows(ConflictoException.class,
                () -> proveedorService.actualizar(otro.id(), proveedor("20999999999", "Harinas SAC")));
        assertDoesNotThrow(() -> proveedorService.actualizar(otro.id(), proveedor("20888888888", "Harinas del Norte")));
    }

    @Test
    void buscaPorNombreYPorDocumento() {
        proveedorService.crear(proveedor("20777777777", "TESTDistribuidora Café"));
        assertEquals(1, proveedorService.listar(new ProveedorFiltro("distribuidora café", null),
                PageRequest.of(0, 10)).getTotalElements());
        assertEquals(1, proveedorService.listar(new ProveedorFiltro("2077777", null),
                PageRequest.of(0, 10)).getTotalElements());
    }

    @Test
    void filtraPorEstadoYComboSoloActivos() {
        proveedorService.crear(proveedor(null, "TESTEstado Activo"));
        ProveedorResponse inactivo = proveedorService.crear(proveedor(null, "TESTEstado Inactivo"));
        proveedorService.cambiarEstado(inactivo.id(), new EstadoRequest(Estado.INACTIVO));

        assertEquals(1, proveedorService.listar(new ProveedorFiltro("testestado", Estado.INACTIVO),
                PageRequest.of(0, 10)).getTotalElements());
        assertEquals(1, proveedorService.buscarActivos("testestado", 10).size());
    }

    @Test
    void comprasGestionaProveedoresYCajeroNoTieneAcceso() {
        crearUsuario("COMPRAS", "pcompras");
        crearUsuario("CAJERO", "pcajero");

        sesionUsuario.cerrar();
        authService.iniciarSesion(new LoginRequest("pcompras", "clave123"));
        assertDoesNotThrow(() -> proveedorService.crear(proveedor(null, "Desde Compras")));

        sesionUsuario.cerrar();
        authService.iniciarSesion(new LoginRequest("pcajero", "clave123"));
        assertThrows(NoAutorizadoException.class, () -> proveedorService.listar(null, PageRequest.of(0, 10)));
        assertThrows(NoAutorizadoException.class, () -> proveedorService.crear(proveedor(null, "X")));
    }

    private void crearUsuario(String rol, String username) {
        Long idRol = rolRepository.findByNombre(rol).orElseThrow().getId();
        usuarioService.crear(new UsuarioCreateRequest(idRol, "Test", rol, username, "clave123"));
    }
}
