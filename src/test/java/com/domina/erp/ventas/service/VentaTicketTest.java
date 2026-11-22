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
import com.domina.erp.shared.session.SesionUsuario;
import com.domina.erp.terceros.dto.ClienteCreateRequest;
import com.domina.erp.terceros.entity.TipoCliente;
import com.domina.erp.terceros.entity.TipoDocumento;
import com.domina.erp.terceros.service.ClienteService;
import com.domina.erp.ventas.config.TicketProperties;
import com.domina.erp.ventas.dto.CajeroResumen;
import com.domina.erp.ventas.dto.LineaVentaRequest;
import com.domina.erp.ventas.dto.PagoRequest;
import com.domina.erp.ventas.dto.RegistrarVentaRequest;
import com.domina.erp.ventas.dto.TicketResponse;
import com.domina.erp.ventas.dto.VentaFiltro;
import com.domina.erp.ventas.dto.VentaResponse;
import com.domina.erp.ventas.dto.VentaResumenResponse;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Ticket e historial de ventas (tarea 4.5): ticket, permisos por usuario y filtros. */
@SpringBootTest
@Transactional
class VentaTicketTest {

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
        idSesion = cajaService.abrir(new AperturaCajaRequest(m("100"))).id();
    }

    @AfterEach
    void limpiar() {
        cajaLocal.guardar(null);
        sesionUsuario.cerrar();
    }

    private static BigDecimal m(String v) {
        return new BigDecimal(v);
    }

    private static void igual(String esperado, BigDecimal real) {
        assertEquals(0, m(esperado).compareTo(real), "esperado " + esperado + " pero fue " + real);
    }

    private static void sinPermiso(Executable accion) {
        NegocioException ex = assertThrows(NegocioException.class, accion);
        assertEquals(NoAutorizadoException.SIN_PERMISO, ex.getCodigo());
    }

    private VentaResponse vender(Long cliente, List<LineaVentaRequest> lineas, PagoRequest... pagos) {
        return ventaService.registrar(new RegistrarVentaRequest(cliente, lineas, List.of(pagos)));
    }

    private PagoRequest efectivo(String monto, String recibido) {
        return new PagoRequest(e.medio("Efectivo"), m(monto), recibido == null ? null : m(recibido), null);
    }

    private PagoRequest yape(String monto, String ref) {
        return new PagoRequest(e.medio("Yape"), m(monto), null, ref);
    }

    private VentaResponse ventaSimple() {
        return vender(null, List.of(new LineaVentaRequest(e.agua600, 1)), efectivo("3", null));
    }

    private Long iniciarCon(String rol) {
        Long idRol = rolRepository.findByNombre(rol).orElseThrow().getId();
        String username = "tk" + rol.toLowerCase() + System.nanoTime() % 100000;
        Long id = usuarioService.crear(new UsuarioCreateRequest(idRol, "Test", rol, username, "clave123")).id();
        sesionUsuario.cerrar();
        authService.iniciarSesion(new LoginRequest(username, "clave123"));
        return id;
    }

    private void entrarAdmin() {
        sesionUsuario.cerrar();
        usuariosPrueba.iniciarSesionAdministrador();
    }

    // ------------------------------------------------------------------ ticket

    @Test
    void ticketMixtoConClienteVueltoYDatosDelNegocio() {
        Long cliente = clienteService.crear(new ClienteCreateRequest(TipoCliente.PERSONA, TipoDocumento.DNI,
                String.format("6%07d", System.nanoTime() % 10000000), "Ana", "Pérez", null, null, null)).id();
        VentaResponse v = vender(cliente, List.of(new LineaVentaRequest(e.latteGrande, 1)),
                yape("4", "OP-77"), efectivo("6", "10"));

        TicketResponse t = ventaService.obtenerTicket(v.id());

        assertEquals(String.format("%06d", v.id()), t.numero());
        assertEquals(6, t.numero().length());
        assertEquals(v.id(), t.idVenta());
        assertEquals("Domina Café de Especialidad", t.negocio().nombre());
        assertEquals("¡Gracias por tu visita!", t.negocio().mensajePie());
        assertEquals(80, t.anchoMm());
        assertEquals(List.of("Precios incluyen IGV", "No válido como comprobante de pago"), t.leyendas());
        assertEquals("Ana Pérez", t.cliente().nombre());
        assertEquals(TipoDocumento.DNI, t.cliente().tipoDocumento());
        assertEquals(v.caja(), t.caja());
        assertEquals(v.usuario(), t.cajero());
        assertEquals(1, t.lineas().size());
        assertTrue(t.lineas().get(0).descripcion().endsWith(" - Grande"));
        assertEquals(1, t.lineas().get(0).cantidad());
        igual("10", t.total());
        assertEquals(2, t.pagos().size());
        TicketResponse.Pago pEfectivo = t.pagos().stream().filter(p -> p.medio().equals("Efectivo")).findFirst().orElseThrow();
        igual("10", pEfectivo.montoRecibido());
        igual("4", pEfectivo.vuelto());
        TicketResponse.Pago pYape = t.pagos().stream().filter(p -> p.medio().equals("Yape")).findFirst().orElseThrow();
        assertEquals("OP-77", pYape.referencia());
        assertNull(pYape.vuelto());
        igual("4", t.vueltoTotal());
    }

    @Test
    void ticketSinClienteTieneClienteNulo() {
        TicketResponse t = ventaService.obtenerTicket(ventaSimple().id());
        assertNull(t.cliente());
        igual("0", t.vueltoTotal());
    }

    @Test
    void anchoDelTicketSoloAdmite58U80() {
        assertEquals(58, new TicketProperties(58).anchoMm());
        assertThrows(IllegalArgumentException.class, () -> new TicketProperties(70));
    }

    // ------------------------------------------------------------------ permisos

    @Test
    void cajeroNoVeVentasAjenasYAdminVeTodas() {
        VentaResponse delAdmin = ventaSimple();
        Long idCajero = iniciarCon("CAJERO");
        VentaResponse delCajero = ventaSimple();

        // Aunque la UI mande idUsuario del admin, el cajero solo recibe las suyas.
        Long idAdmin = delAdmin.idUsuario();
        List<VentaResumenResponse> propias = ventaService.listar(
                new VentaFiltro(null, null, null, idAdmin, null, idSesion), PageRequest.of(0, 50)).getContent();
        assertEquals(List.of(delCajero.id()), propias.stream().map(VentaResumenResponse::id).toList());
        sinPermiso(() -> ventaService.obtenerTicket(delAdmin.id()));
        sinPermiso(() -> ventaService.obtener(delAdmin.id()));
        assertEquals(delCajero.id(), ventaService.obtenerTicket(delCajero.id()).idVenta());
        sinPermiso(() -> ventaService.cajerosConVentas());

        entrarAdmin();
        List<Long> todas = ventaService.listar(new VentaFiltro(null, null, null, null, null, idSesion),
                PageRequest.of(0, 50)).getContent().stream().map(VentaResumenResponse::id).toList();
        assertTrue(todas.contains(delAdmin.id()) && todas.contains(delCajero.id()));
        assertEquals(delCajero.id(), ventaService.obtenerTicket(delCajero.id()).idVenta());
        assertTrue(ventaService.cajerosConVentas().stream().map(CajeroResumen::id).toList().contains(idCajero));
        List<Long> soloCajero = ventaService.listar(new VentaFiltro(null, null, null, idCajero, null, idSesion),
                PageRequest.of(0, 50)).getContent().stream().map(VentaResumenResponse::id).toList();
        assertEquals(List.of(delCajero.id()), soloCajero);
    }

    // ------------------------------------------------------------------ filtros

    @Test
    void filtrosPorFechasCajaMedioYNumero() {
        VentaResponse conYape = vender(null, List.of(new LineaVentaRequest(e.agua600, 1)), yape("3", null));
        VentaResponse conEfectivo = ventaSimple();
        LocalDate hoy = LocalDate.now();
        PageRequest pagina = PageRequest.of(0, 50);

        List<Long> hoyIds = ids(new VentaFiltro(hoy, hoy, null, null, null, idSesion, null, null, null), pagina);
        assertEquals(List.of(conEfectivo.id(), conYape.id()), hoyIds);   // fecha desc por defecto
        assertTrue(ids(new VentaFiltro(hoy.plusDays(1), null, null, null, null, idSesion, null, null, null), pagina).isEmpty());
        assertTrue(ids(new VentaFiltro(null, hoy.minusDays(1), null, null, null, idSesion, null, null, null), pagina).isEmpty());

        assertEquals(List.of(conYape.id()),
                ids(new VentaFiltro(null, null, null, null, null, idSesion, null, e.medio("Yape"), null), pagina));
        assertEquals(List.of(conEfectivo.id(), conYape.id()),
                ids(new VentaFiltro(null, null, null, null, null, idSesion, conYape.idCaja(), null, null), pagina));
        assertTrue(ids(new VentaFiltro(null, null, null, null, null, idSesion, -1L, null, null), pagina).isEmpty());
        assertEquals(List.of(conEfectivo.id()),
                ids(new VentaFiltro(null, null, null, null, null, null, null, null, conEfectivo.id()), pagina));
    }

    private List<Long> ids(VentaFiltro filtro, PageRequest pagina) {
        return ventaService.listar(filtro, pagina).getContent().stream().map(VentaResumenResponse::id).toList();
    }
}
