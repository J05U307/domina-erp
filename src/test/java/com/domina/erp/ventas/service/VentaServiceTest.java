package com.domina.erp.ventas.service;

import com.domina.erp.soporte.UsuariosDePrueba;
import com.domina.erp.caja.dto.AperturaCajaRequest;
import com.domina.erp.caja.dto.CierreCajaRequest;
import com.domina.erp.caja.dto.SesionCajaResponse;
import com.domina.erp.caja.dto.TotalMedioPago;
import com.domina.erp.caja.service.CajaLocal;
import com.domina.erp.caja.service.CajaService;
import com.domina.erp.catalogo.dto.VarianteUpdateRequest;
import com.domina.erp.catalogo.service.ProductoService;
import com.domina.erp.configuracion.entity.TipoMedioPago;
import com.domina.erp.configuracion.service.MedioPagoService;
import com.domina.erp.inventario.entity.TipoMovimiento;
import com.domina.erp.seguridad.dto.LoginRequest;
import com.domina.erp.seguridad.dto.UsuarioCreateRequest;
import com.domina.erp.seguridad.repository.RolRepository;
import com.domina.erp.seguridad.service.AuthService;
import com.domina.erp.seguridad.service.UsuarioService;
import com.domina.erp.shared.dto.EstadoRequest;
import com.domina.erp.shared.enums.Estado;
import com.domina.erp.shared.exception.NegocioException;
import com.domina.erp.shared.exception.NoAutorizadoException;
import com.domina.erp.shared.session.SesionUsuario;
import com.domina.erp.terceros.dto.ClienteCreateRequest;
import com.domina.erp.terceros.entity.TipoCliente;
import com.domina.erp.terceros.entity.TipoDocumento;
import com.domina.erp.terceros.service.ClienteService;
import com.domina.erp.ventas.dto.CotizacionResponse;
import com.domina.erp.ventas.dto.FaltanteStock;
import com.domina.erp.ventas.dto.LineaVentaRequest;
import com.domina.erp.ventas.dto.PagoRequest;
import com.domina.erp.ventas.dto.PagoResponse;
import com.domina.erp.ventas.dto.ProductoVentaResponse;
import com.domina.erp.ventas.dto.RegistrarVentaRequest;
import com.domina.erp.ventas.dto.ResumenVentasResponse;
import com.domina.erp.ventas.dto.VentaFiltro;
import com.domina.erp.ventas.dto.VentaResponse;
import com.domina.erp.ventas.dto.VentaResumenResponse;
import com.domina.erp.ventas.entity.EstadoVenta;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@Transactional
class VentaServiceTest {

    @Autowired private VentaService ventaService;
    @Autowired private EscenarioVenta e;
    @Autowired private CajaService cajaService;
    @Autowired private CajaLocal cajaLocal;
    @Autowired private ProductoService productoService;
    @Autowired private MedioPagoService medioPagoService;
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

    // ------------------------------------------------------------------ apoyo

    private static BigDecimal m(String valor) {
        return new BigDecimal(valor);
    }

    private static void igual(String esperado, BigDecimal real) {
        assertEquals(0, m(esperado).compareTo(real), "esperado " + esperado + " pero fue " + real);
    }

    private static NegocioException codigo(String codigo, Executable accion) {
        NegocioException ex = assertThrows(NegocioException.class, accion);
        assertEquals(codigo, ex.getCodigo(), ex.getMessage());
        return ex;
    }

    private static LineaVentaRequest linea(Long variante, int cantidad) {
        return new LineaVentaRequest(variante, cantidad);
    }

    private PagoRequest efectivo(String monto, String recibido) {
        return new PagoRequest(e.medio("Efectivo"), m(monto), recibido == null ? null : m(recibido), null);
    }

    private PagoRequest pago(String medio, String monto, String referencia) {
        return new PagoRequest(e.medio(medio), m(monto), null, referencia);
    }

    private VentaResponse vender(List<LineaVentaRequest> lineas, PagoRequest... pagos) {
        return ventaService.registrar(new RegistrarVentaRequest(null, lineas, List.of(pagos)));
    }

    private int contarVentas() {
        return jdbc.queryForObject("select count(*) from venta", Integer.class);
    }

    private Map<String, Object> movimiento(Long idVenta, Long insumo) {
        return jdbc.queryForMap("select tipo_movimiento, cantidad, motivo from movimiento_inventario where id_venta = ? and id_insumo = ?",
                idVenta, insumo);
    }

    private Long iniciarCon(String rol) {
        Long idRol = rolRepository.findByNombre(rol).orElseThrow().getId();
        String username = "tv" + rol.toLowerCase() + System.nanoTime() % 100000;
        Long id = usuarioService.crear(new UsuarioCreateRequest(idRol, "Test", rol, username, "clave123")).id();
        sesionUsuario.cerrar();
        authService.iniciarSesion(new LoginRequest(username, "clave123"));
        return id;
    }

    // ------------------------------------------------------------------ catálogo y cotización

    @Test
    void catalogoTraeSoloVariantesActivasYVendibles() {
        Long sinReceta = productoService.crearVariante(e.latte,
                new com.domina.erp.catalogo.dto.VarianteCreateRequest("Mediano", m("9"), null)).id();
        productoService.cambiarEstadoVariante(e.latteChico, new EstadoRequest(Estado.INACTIVO));

        List<ProductoVentaResponse> catalogo = ventaService.catalogoVenta().stream()
                .filter(p -> p.categoria().id().equals(e.categoria)).toList();

        assertEquals(2, catalogo.size());
        ProductoVentaResponse agua = catalogo.get(0);   // "TV Agua" antes que "TV Latte"
        assertEquals(e.aguaProducto, agua.idProducto());
        assertEquals(1, agua.variantes().size());
        igual("3.00", agua.variantes().get(0).precio());
        ProductoVentaResponse latte = catalogo.get(1);
        assertEquals(List.of(e.latteGrande), latte.variantes().stream().map(v -> v.idVariante()).toList());
        assertFalse(latte.variantes().stream().anyMatch(v -> v.idVariante().equals(sinReceta)));
    }

    @Test
    void cotizarUsaPreciosVigentesYNoGuardaNada() {
        int antes = contarVentas();
        productoService.cambiarEstadoVariante(e.latteChico, new EstadoRequest(Estado.INACTIVO));

        CotizacionResponse c = ventaService.cotizar(List.of(linea(e.latteGrande, 2), linea(e.agua600, 1), linea(e.latteChico, 1)));

        assertEquals(2, c.lineas().size());
        igual("20.00", c.lineas().get(0).subtotal());
        igual("23.00", c.total());
        assertEquals(1, c.noDisponibles().size());
        assertEquals(e.latteChico, c.noDisponibles().get(0).idVariante());
        assertEquals(antes, contarVentas());
        igual("1000", e.stockDe(e.cafe));
    }

    // ------------------------------------------------------------------ registrar

    @Test
    void registrarUsaElPrecioVigente() {
        productoService.actualizarVariante(e.latteGrande, new VarianteUpdateRequest("Grande", m("12.50"), null));

        VentaResponse v = vender(List.of(linea(e.latteGrande, 2)), efectivo("25", null));

        assertEquals(EstadoVenta.CONFIRMADA, v.estado());
        igual("12.50", v.detalles().get(0).precioUnitario());
        igual("25.00", v.detalles().get(0).subtotal());
        igual("25.00", v.total());
        assertEquals(2, v.total().scale());
        assertEquals(idSesion, v.idSesionCaja());
        assertEquals("Caja principal", v.caja());
    }

    @Test
    void preparadoDescuentaRecetaPorCantidad() {
        VentaResponse v = vender(List.of(linea(e.latteGrande, 2)), efectivo("20", null));

        igual("964", e.stockDe(e.cafe));     // 1000 − 2×18
        igual("1400", e.stockDe(e.leche));   // 2000 − 2×300
        Map<String, Object> mov = movimiento(v.id(), e.leche);
        assertEquals(TipoMovimiento.SALIDA_VENTA.name(), mov.get("tipo_movimiento"));
        igual("600", (BigDecimal) mov.get("cantidad"));
        assertEquals("Venta #" + v.id(), mov.get("motivo"));
    }

    @Test
    void reventaDescuentaUnaUnidadPorUnidadVendida() {
        VentaResponse v = vender(List.of(linea(e.agua600, 3)), efectivo("9", null));
        igual("7", e.stockDe(e.agua));
        igual("3", (BigDecimal) movimiento(v.id(), e.agua).get("cantidad"));
    }

    @Test
    void mismoInsumoEnVariasLineasSeAgrupaEnUnMovimiento() {
        VentaResponse v = vender(List.of(linea(e.latteChico, 1), linea(e.latteGrande, 2), linea(e.agua600, 1)),
                efectivo("31", null));

        assertEquals(3, v.detalles().size());
        assertEquals(1, jdbc.queryForObject(
                "select count(*) from movimiento_inventario where id_venta = ? and id_insumo = ?", Integer.class, v.id(), e.cafe));
        igual("54", (BigDecimal) movimiento(v.id(), e.cafe).get("cantidad"));   // 3 lattes × 18
        igual("800", (BigDecimal) movimiento(v.id(), e.leche).get("cantidad"));  // 200 + 2×300
        igual("946", e.stockDe(e.cafe));
    }

    @Test
    void stockInsuficienteDaElDetalleYNoCambiaNada() {
        int antes = contarVentas();
        // 7 Grande: leche 2100 > 2000; café 126 alcanza. 11 aguas > 10.
        NegocioException ex = codigo(VentaService.STOCK_INSUFICIENTE,
                () -> vender(List.of(linea(e.latteGrande, 7), linea(e.agua600, 11)), efectivo("103", null)));

        StockInsuficienteException stock = assertInstanceOf(StockInsuficienteException.class, ex);
        assertEquals(2, stock.getFaltantes().size());
        FaltanteStock leche = stock.getFaltantes().stream().filter(f -> f.idInsumo().equals(e.leche)).findFirst().orElseThrow();
        igual("2100", leche.requerido());
        igual("2000", leche.disponible());
        assertEquals("ml", leche.unidad());
        assertTrue(leche.insumo().startsWith("TV Leche"));
        assertEquals(2, ex.getDetalles().size());
        assertEquals(antes, contarVentas());
        igual("2000", e.stockDe(e.leche));
        igual("1000", e.stockDe(e.cafe));
    }

    @Test
    void sinCajaAbiertaOSinCajaConfiguradaNoSeVende() {
        cajaService.cerrar(new CierreCajaRequest(m("100"), null));
        codigo("CAJA_CERRADA", () -> vender(List.of(linea(e.agua600, 1)), efectivo("3", null)));

        cajaLocal.guardar(null);
        codigo("CAJA_NO_CONFIGURADA", () -> vender(List.of(linea(e.agua600, 1)), efectivo("3", null)));
        igual("10", e.stockDe(e.agua));
    }

    // ------------------------------------------------------------------ pagos

    @Test
    void pagoMixtoEfectivoMasYapeConVuelto() {
        // Total 13: Yape 5 + efectivo 8 (recibe 20 → vuelto 12).
        VentaResponse v = vender(List.of(linea(e.latteGrande, 1), linea(e.agua600, 1)),
                pago("Yape", "5", "  OP-123  "), efectivo("8", "20"));

        igual("13.00", v.total());
        assertEquals(2, v.pagos().size());
        PagoResponse yape = v.pagos().get(0);
        assertEquals(TipoMedioPago.DIGITAL, yape.tipo());
        assertEquals("OP-123", yape.referencia());
        assertNull(yape.vuelto());
        assertNull(yape.montoRecibido());
        PagoResponse efectivo = v.pagos().get(1);
        igual("20.00", efectivo.montoRecibido());
        igual("12.00", efectivo.vuelto());
        igual("12.00", v.vuelto());
    }

    @Test
    void digitalSinReferenciaSeAcepta() {
        VentaResponse v = vender(List.of(linea(e.agua600, 1)), pago("Plin", "3", null));
        assertNull(v.pagos().get(0).referencia());
        igual("0.00", v.vuelto());
    }

    @Test
    void pagosQueNoCuadranSeRechazan() {
        codigo(VentaService.PAGOS_NO_CUADRAN, () -> vender(List.of(linea(e.agua600, 2)), efectivo("5", null)));
        codigo(VentaService.PAGOS_NO_CUADRAN, () -> vender(List.of(linea(e.agua600, 2)), pago("Yape", "7", null)));
        codigo(VentaService.PAGOS_NO_CUADRAN, () -> vender(List.of(linea(e.agua600, 2))));
        igual("10", e.stockDe(e.agua));
    }

    @Test
    void efectivoRecibidoMenorAlMontoSeRechaza() {
        codigo(VentaService.MONTO_RECIBIDO_INSUFICIENTE, () -> vender(List.of(linea(e.agua600, 2)), efectivo("6", "5")));
    }

    @Test
    void medioDePagoInactivoSeRechaza() {
        medioPagoService.cambiarEstado(e.medio("Plin"), new EstadoRequest(Estado.INACTIVO));
        codigo(VentaService.MEDIO_PAGO_INACTIVO, () -> vender(List.of(linea(e.agua600, 1)), pago("Plin", "3", null)));
    }

    // ------------------------------------------------------------------ validaciones

    @Test
    void cantidadDecimalOCeroSeRechazaConValidacion() {
        codigo("VALIDACION", () -> vender(List.of(new LineaVentaRequest(e.agua600, m("1.5"))), efectivo("4.5", null)));
        codigo("VALIDACION", () -> vender(List.of(linea(e.agua600, 0)), efectivo("3", null)));
        codigo("VALIDACION", () -> ventaService.cotizar(List.of(new LineaVentaRequest(e.agua600, m("0.5")))));
        // "2.000" es entero: se acepta.
        VentaResponse v = vender(List.of(new LineaVentaRequest(e.agua600, m("2.000"))), efectivo("6", null));
        assertEquals(2, v.detalles().get(0).cantidad());
    }

    @Test
    void ventaSinLineasEsVentaVacia() {
        codigo(VentaService.VENTA_VACIA, () -> vender(List.of(), efectivo("3", null)));
    }

    @Test
    void varianteInactivaOSinRecetaNoSeVende() {
        productoService.cambiarEstadoVariante(e.latteChico, new EstadoRequest(Estado.INACTIVO));
        codigo(VentaService.VARIANTE_NO_VENDIBLE, () -> vender(List.of(linea(e.latteChico, 1)), efectivo("8", null)));

        Long sinReceta = productoService.crearVariante(e.latte,
                new com.domina.erp.catalogo.dto.VarianteCreateRequest("Mediano", m("9"), null)).id();
        codigo(VentaService.VARIANTE_NO_VENDIBLE, () -> vender(List.of(linea(sinReceta, 1)), efectivo("9", null)));
    }

    // ------------------------------------------------------------------ caja

    @Test
    void elEsperadoDeCajaSumaElEfectivoYLosOtrosMediosVanAparte() {
        vender(List.of(linea(e.latteGrande, 1), linea(e.agua600, 1)), pago("Yape", "5", null), efectivo("8", "20"));
        vender(List.of(linea(e.latteChico, 1)), efectivo("8", "10"));
        vender(List.of(linea(e.agua600, 1)), pago("Tarjeta", "3", null));

        SesionCajaResponse s = cajaService.sesionActual().orElseThrow();
        igual("16.00", s.totalVentasEfectivo());   // montos aplicados, no lo recibido
        igual("116.00", s.montoEsperado());
        List<String> otros = s.otrosMedios().stream().map(TotalMedioPago::medio).toList();
        assertEquals(List.of("Tarjeta", "Yape"), otros);
        igual("8.00", s.totalOtrosMedios());

        ResumenVentasResponse sesion = ventaService.resumenSesionActual().orElseThrow();
        assertEquals(3, sesion.cantidad());
        igual("24.00", sesion.total());
    }

    // ------------------------------------------------------------------ consultas

    @Test
    void obtenerYListarConClienteYMedios() {
        Long cliente = clienteService.crear(new ClienteCreateRequest(TipoCliente.PERSONA, TipoDocumento.DNI,
                String.format("7%07d", System.nanoTime() % 10000000), "Ana", "Pérez", null, null, null)).id();
        VentaResponse v = ventaService.registrar(new RegistrarVentaRequest(cliente,
                List.of(linea(e.latteGrande, 1)), List.of(pago("Yape", "4", null), efectivo("6", null))));

        VentaResponse leida = ventaService.obtener(v.id());
        assertEquals("Ana Pérez", leida.cliente().nombre());
        assertEquals(1, leida.detalles().size());
        assertTrue(leida.detalles().get(0).producto().startsWith("TV Latte"));
        assertEquals("Grande", leida.detalles().get(0).variante());

        Page<VentaResumenResponse> pagina = ventaService.listar(
                new VentaFiltro(null, null, cliente, null, EstadoVenta.CONFIRMADA, idSesion), PageRequest.of(0, 10));
        assertEquals(1, pagina.getTotalElements());
        assertEquals("Yape + Efectivo", pagina.getContent().get(0).medios());
        assertEquals("Ana Pérez", pagina.getContent().get(0).cliente());
        codigo("NO_ENCONTRADO", () -> ventaService.obtener(-1L));
    }

    // ------------------------------------------------------------------ permisos y resumen de hoy

    @Test
    void cajeroVendeYVeSoloSusVentasDeHoy() {
        ResumenVentasResponse adminAntes = ventaService.resumenHoy();
        vender(List.of(linea(e.agua600, 1)), efectivo("3", null));   // venta del admin

        iniciarCon("CAJERO");
        assertEquals(0, ventaService.resumenHoy().cantidad());
        vender(List.of(linea(e.agua600, 2)), efectivo("6", null));
        ResumenVentasResponse cajero = ventaService.resumenHoy();
        assertEquals(1, cajero.cantidad());
        igual("6.00", cajero.total());

        sesionUsuario.cerrar();
        usuariosPrueba.iniciarSesionAdministrador();
        ResumenVentasResponse admin = ventaService.resumenHoy();
        assertEquals(adminAntes.cantidad() + 2, admin.cantidad());
        igual(adminAntes.total().add(m("9")).toPlainString(), admin.total());
    }

    @Test
    void otrosRolesNoPuedenVender() {
        iniciarCon("COMPRAS");
        NoAutorizadoException ex = assertThrows(NoAutorizadoException.class,
                () -> vender(List.of(linea(e.agua600, 1)), efectivo("3", null)));
        assertEquals(NoAutorizadoException.SIN_PERMISO, ex.getCodigo());
        codigo(NoAutorizadoException.SIN_PERMISO, () -> ventaService.catalogoVenta());
        codigo(NoAutorizadoException.SIN_PERMISO, () -> ventaService.listar(null, PageRequest.of(0, 5)));
        sesionUsuario.cerrar();
        codigo(NoAutorizadoException.SIN_SESION, () -> ventaService.resumenHoy());
    }
}
