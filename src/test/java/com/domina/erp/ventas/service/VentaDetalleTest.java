package com.domina.erp.ventas.service;

import com.domina.erp.soporte.UsuariosDePrueba;
import com.domina.erp.caja.dto.AperturaCajaRequest;
import com.domina.erp.caja.service.CajaLocal;
import com.domina.erp.caja.service.CajaService;
import com.domina.erp.seguridad.dto.LoginRequest;
import com.domina.erp.seguridad.dto.UsuarioCreateRequest;
import com.domina.erp.seguridad.repository.RolRepository;
import com.domina.erp.seguridad.service.AuthService;
import com.domina.erp.seguridad.service.UsuarioService;
import com.domina.erp.shared.exception.NegocioException;
import com.domina.erp.shared.exception.NoAutorizadoException;
import com.domina.erp.shared.exception.NoEncontradoException;
import com.domina.erp.shared.session.SesionUsuario;
import com.domina.erp.terceros.dto.ClienteCreateRequest;
import com.domina.erp.terceros.entity.TipoCliente;
import com.domina.erp.terceros.entity.TipoDocumento;
import com.domina.erp.terceros.service.ClienteService;
import com.domina.erp.ventas.dto.InsumoDescontadoResponse;
import com.domina.erp.ventas.dto.LineaVentaRequest;
import com.domina.erp.ventas.dto.PagoRequest;
import com.domina.erp.ventas.dto.RegistrarVentaRequest;
import com.domina.erp.ventas.dto.VentaResponse;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Detalle de venta (modal del historial): datos extra de {@code obtener} e insumos descontados. */
@SpringBootTest
@Transactional
class VentaDetalleTest {

    @Autowired private VentaService ventaService;
    @Autowired private EscenarioVenta e;
    @Autowired private CajaService cajaService;
    @Autowired private CajaLocal cajaLocal;
    @Autowired private ClienteService clienteService;
    @Autowired private UsuarioService usuarioService;
    @Autowired private RolRepository rolRepository;
    @Autowired private AuthService authService;
    @Autowired private UsuariosDePrueba usuariosPrueba;
    @Autowired private SesionUsuario sesionUsuario;
    @Autowired private JdbcTemplate jdbc;

    private Long idSesion;

    @BeforeEach
    void preparar() {
        sesionUsuario.cerrar();
        usuariosPrueba.iniciarSesionAdministrador();
        e.crear("1000", "2000", "10");
        Long principal = jdbc.queryForObject("select id_caja from caja where nombre = 'Caja principal'", Long.class);
        cajaService.usarCaja(principal);
        idSesion = cajaService.abrir(new AperturaCajaRequest(new BigDecimal("100"))).id();
    }

    @AfterEach
    void limpiar() {
        cajaLocal.guardar(null);
        sesionUsuario.cerrar();
    }

    private static void igual(String esperado, BigDecimal real) {
        assertEquals(0, new BigDecimal(esperado).compareTo(real), "esperado " + esperado + " pero fue " + real);
    }

    private static void conCodigo(String codigo, Executable accion) {
        NegocioException ex = assertThrows(NegocioException.class, accion);
        assertEquals(codigo, ex.getCodigo());
    }

    private PagoRequest efectivo(String monto) {
        return new PagoRequest(e.medio("Efectivo"), new BigDecimal(monto), null, null);
    }

    private VentaResponse vender(Long cliente, List<LineaVentaRequest> lineas, PagoRequest pago) {
        return ventaService.registrar(new RegistrarVentaRequest(cliente, lineas, List.of(pago)));
    }

    private VentaResponse ventaConReceta() {
        // 2 Latte Chico (18 g + 200 ml c/u) + 1 Latte Grande (18 g + 300 ml) + 1 Agua (1 un).
        return vender(null, List.of(new LineaVentaRequest(e.latteChico, 2), new LineaVentaRequest(e.latteGrande, 1),
                new LineaVentaRequest(e.agua600, 1)), efectivo("29"));
    }

    @Test
    void insumosDescontadosAgrupadosPorInsumoEnUnidadBase() {
        VentaResponse v = ventaConReceta();

        List<InsumoDescontadoResponse> insumos = ventaService.insumosDescontados(v.id());

        assertEquals(List.of(e.agua, e.cafe, e.leche), insumos.stream().map(InsumoDescontadoResponse::idInsumo).toList());
        igual("1", insumos.get(0).cantidad());
        assertEquals("un", insumos.get(0).unidad());
        igual("54", insumos.get(1).cantidad());
        assertEquals("g", insumos.get(1).unidad());
        assertTrue(insumos.get(1).insumo().startsWith("TV Café"));
        igual("700", insumos.get(2).cantidad());
        assertEquals("ml", insumos.get(2).unidad());
    }

    @Test
    void obtenerIncluyeCategoriaAperturaDeSesionYTipoDeDocumento() {
        Long cliente = clienteService.crear(new ClienteCreateRequest(TipoCliente.PERSONA, TipoDocumento.DNI,
                String.format("7%07d", System.nanoTime() % 10000000), "Luis", "Rojas", null, null, null)).id();
        VentaResponse registrada = vender(cliente, List.of(new LineaVentaRequest(e.latteChico, 1)), efectivo("8"));

        VentaResponse v = ventaService.obtener(registrada.id());

        assertEquals(idSesion, v.idSesionCaja());
        assertNotNull(v.aperturaSesion());
        assertTrue(v.detalles().get(0).categoria().startsWith("TV Bebidas"));
        assertEquals(TipoDocumento.DNI, v.cliente().tipoDocumento());
        assertNull(ventaService.obtener(ventaConReceta().id()).cliente());
    }

    @Test
    void cajeroSoloVeLosInsumosDeSusVentas() {
        VentaResponse delAdmin = ventaConReceta();
        Long idRol = rolRepository.findByNombre("CAJERO").orElseThrow().getId();
        String username = "dvcajero" + System.nanoTime() % 100000;
        usuarioService.crear(new UsuarioCreateRequest(idRol, "Test", "Cajero", username, "clave123"));
        sesionUsuario.cerrar();
        authService.iniciarSesion(new LoginRequest(username, "clave123"));

        conCodigo(NoAutorizadoException.SIN_PERMISO, () -> ventaService.insumosDescontados(delAdmin.id()));
        VentaResponse propia = vender(null, List.of(new LineaVentaRequest(e.agua600, 1)), efectivo("3"));
        assertEquals(1, ventaService.insumosDescontados(propia.id()).size());

        sesionUsuario.cerrar();
        usuariosPrueba.iniciarSesionAdministrador();
        assertEquals(1, ventaService.insumosDescontados(propia.id()).size());
        assertEquals(3, ventaService.insumosDescontados(delAdmin.id()).size());
    }

    @Test
    void ventaInexistenteNoSeEncuentra() {
        conCodigo(NoEncontradoException.CODIGO, () -> ventaService.insumosDescontados(-99L));
        conCodigo(NoEncontradoException.CODIGO, () -> ventaService.obtener(-99L));
    }
}
