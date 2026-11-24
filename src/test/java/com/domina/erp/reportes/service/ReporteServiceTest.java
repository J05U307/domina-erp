package com.domina.erp.reportes.service;

import com.domina.erp.soporte.UsuariosDePrueba;
import com.domina.erp.caja.dto.AperturaCajaRequest;
import com.domina.erp.caja.dto.CajaRequest;
import com.domina.erp.caja.dto.CierreCajaRequest;
import com.domina.erp.caja.entity.EstadoSesionCaja;
import com.domina.erp.caja.service.CajaLocal;
import com.domina.erp.caja.service.CajaService;
import com.domina.erp.catalogo.dto.CategoriaRequest;
import com.domina.erp.catalogo.dto.DetalleRecetaRequest;
import com.domina.erp.catalogo.dto.ProductoCreateRequest;
import com.domina.erp.catalogo.dto.RecetaRequest;
import com.domina.erp.catalogo.dto.VarianteCreateRequest;
import com.domina.erp.catalogo.entity.TipoProducto;
import com.domina.erp.catalogo.service.CategoriaService;
import com.domina.erp.catalogo.service.ProductoService;
import com.domina.erp.catalogo.service.RecetaService;
import com.domina.erp.compras.dto.CompraRequest;
import com.domina.erp.compras.dto.LineaCompraRequest;
import com.domina.erp.compras.entity.TipoComprobante;
import com.domina.erp.compras.service.CompraService;
import com.domina.erp.configuracion.entity.TipoMedioPago;
import com.domina.erp.inventario.dto.AjusteInventarioRequest;
import com.domina.erp.inventario.dto.InsumoCreateRequest;
import com.domina.erp.inventario.dto.MermaRequest;
import com.domina.erp.inventario.dto.MovimientoInventarioResponse;
import com.domina.erp.inventario.entity.TipoMovimiento;
import com.domina.erp.inventario.service.InsumoService;
import com.domina.erp.inventario.service.InventarioService;
import com.domina.erp.reportes.dto.FiltroReporte;
import com.domina.erp.reportes.dto.InicioAdminResponse;
import com.domina.erp.reportes.dto.ReporteComprasResponse;
import com.domina.erp.reportes.dto.ReporteInventarioResponse;
import com.domina.erp.reportes.dto.ReporteInventarioResponse.EstadoStock;
import com.domina.erp.reportes.dto.ReporteVentasResponse;
import com.domina.erp.seguridad.dto.LoginRequest;
import com.domina.erp.seguridad.dto.UsuarioCreateRequest;
import com.domina.erp.seguridad.repository.RolRepository;
import com.domina.erp.seguridad.service.AuthService;
import com.domina.erp.seguridad.service.UsuarioService;
import com.domina.erp.shared.exception.NoAutorizadoException;
import com.domina.erp.shared.exception.ValidacionException;
import com.domina.erp.shared.session.SesionUsuario;
import com.domina.erp.terceros.dto.ProveedorRequest;
import com.domina.erp.terceros.service.ProveedorService;
import com.domina.erp.ventas.dto.LineaVentaRequest;
import com.domina.erp.ventas.dto.PagoRequest;
import com.domina.erp.ventas.dto.RegistrarVentaRequest;
import com.domina.erp.ventas.dto.ResumenHistorialResponse;
import com.domina.erp.ventas.dto.VentaFiltro;
import com.domina.erp.ventas.service.VentaService;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Los reportes dan los MISMOS números que la operación (doc 9, etapa 11). Las ventas, compras y
 * mermas se crean con los Services y luego se mueven por JDBC a marzo de 2001 (periodo aislado de
 * otros datos y con horas controladas).
 * <ul>
 *   <li>Costos (por compras confirmadas): café 0.05/g, leche 0.004/ml, agua 1.20/un.</li>
 *   <li>Latte (PREPARADO, "Bebidas") S/ 8 = 18 g café + 200 ml leche → costo 1.70.</li>
 *   <li>Agua (REVENTA, "Snacks") S/ 3 = 1 un agua → costo 1.20.</li>
 *   <li>V1 15/03 09:30 admin caja A: 2 latte + 1 agua = 19 (Efectivo 10 + Yape 9), costo 4.60.</li>
 *   <li>V2 15/03 14:10 cajero caja B: 1 latte = 8 (Efectivo), costo 1.70.</li>
 *   <li>V3 16/03 09:45 admin caja A: 1 agua = 3, "antigua" sin costo guardado; el costo promedio
 *       actual del agua pasa a 1.50 → costo estimado 1.50.</li>
 * </ul>
 */
@SpringBootTest
@Transactional
class ReporteServiceTest {

    private static final ZoneId ZONA = ZoneId.systemDefault();
    private static final LocalDate DESDE = LocalDate.of(2001, 3, 1);
    private static final LocalDate HASTA = LocalDate.of(2001, 3, 31);

    @Autowired private ReporteService reporteService;
    @Autowired private VentaService ventaService;
    @Autowired private CompraService compraService;
    @Autowired private CajaService cajaService;
    @Autowired private CajaLocal cajaLocal;
    @Autowired private CategoriaService categoriaService;
    @Autowired private ProductoService productoService;
    @Autowired private RecetaService recetaService;
    @Autowired private InsumoService insumoService;
    @Autowired private InventarioService inventarioService;
    @Autowired private ProveedorService proveedorService;
    @Autowired private UsuarioService usuarioService;
    @Autowired private RolRepository rolRepository;
    @Autowired private AuthService authService;
    @Autowired private UsuariosDePrueba usuariosPrueba;
    @Autowired private SesionUsuario sesionUsuario;
    @Autowired private JdbcTemplate jdbc;
    @PersistenceContext private EntityManager em;

    private String sufijo;
    private Long cafe;
    private Long leche;
    private Long agua;
    private Long azucar;
    private Long latte;
    private Long agua600;
    private Long cajaA;
    private Long cajaB;
    private Long sesionA;
    private Long sesionB;
    private Long proveedorA;
    private Long v1;
    private Long v2;
    private Long v3;
    private String cajero;

    @BeforeEach
    void preparar() {
        sesionUsuario.cerrar();
        usuariosPrueba.iniciarSesionAdministrador();
        sufijo = Long.toString(System.nanoTime() % 1000000);
        Long gramo = unidad("gramo");
        Long mililitro = unidad("mililitro");
        Long un = unidad("unidad");

        cafe = insumoService.crear(new InsumoCreateRequest(gramo, "TR Café " + sufijo, null, BigDecimal.ZERO)).id();
        leche = insumoService.crear(new InsumoCreateRequest(mililitro, "TR Leche " + sufijo, null, BigDecimal.ZERO)).id();
        agua = insumoService.crear(new InsumoCreateRequest(un, "TR Agua " + sufijo, null, new BigDecimal("20"))).id();
        azucar = insumoService.crear(new InsumoCreateRequest(gramo, "TR Azúcar " + sufijo, null, BigDecimal.ZERO)).id();

        // Compras confirmadas (fijan stock y costo promedio) + un borrador que no cuenta.
        proveedorA = proveedorService.crear(new ProveedorRequest(null, null, "TR Proveedor A " + sufijo, null, null)).id();
        Long proveedorB = proveedorService.crear(new ProveedorRequest(null, null, "TR Proveedor B " + sufijo, null, null)).id();
        Long c1 = compraService.crear(new CompraRequest(proveedorA, LocalDate.of(2001, 3, 10), TipoComprobante.FACTURA,
                "F001-1", List.of(linea(cafe, gramo, "1000", "0.05"), linea(leche, mililitro, "2000", "0.004")))).id();
        compraService.confirmar(c1);
        Long c2 = compraService.crear(new CompraRequest(proveedorB, LocalDate.of(2001, 3, 12), TipoComprobante.BOLETA,
                "B001-7", List.of(linea(agua, un, "10", "1.20")))).id();
        compraService.confirmar(c2);
        compraService.crear(new CompraRequest(proveedorB, LocalDate.of(2001, 3, 12), null, null,
                List.of(linea(agua, un, "5", "9"))));

        Long bebidas = categoriaService.crear(new CategoriaRequest("TR Bebidas " + sufijo, null)).id();
        Long snacks = categoriaService.crear(new CategoriaRequest("TR Snacks " + sufijo, null)).id();
        latte = productoService.crear(new ProductoCreateRequest(bebidas, "TR Latte " + sufijo, null, TipoProducto.PREPARADO)).id();
        Long latteChico = productoService.crearVariante(latte, new VarianteCreateRequest("Chico", new BigDecimal("8.00"), null)).id();
        recetaService.guardar(latteChico, new RecetaRequest(List.of(
                new DetalleRecetaRequest(cafe, new BigDecimal("18")),
                new DetalleRecetaRequest(leche, new BigDecimal("200")))));
        Long aguaProducto = productoService.crear(new ProductoCreateRequest(snacks, "TR Agua " + sufijo, null, TipoProducto.REVENTA)).id();
        agua600 = productoService.crearVariante(aguaProducto, new VarianteCreateRequest("600 ml", new BigDecimal("3.00"), agua)).id();
        latte = latteChico;

        cajaA = cajaService.crearCaja(new CajaRequest("TR Caja A " + sufijo)).id();
        cajaB = cajaService.crearCaja(new CajaRequest("TR Caja B " + sufijo)).id();

        // V1: admin en caja A, pago mixto.
        cajaService.usarCaja(cajaA);
        sesionA = cajaService.abrir(new AperturaCajaRequest(new BigDecimal("100"))).id();
        v1 = vender(List.of(new LineaVentaRequest(latte, 2), new LineaVentaRequest(agua600, 1)),
                List.of(pago("Efectivo", "10"), pago("Yape", "9")));

        // V2: cajero en caja B (abre y cierra su sesión).
        cajero = "rpc" + sufijo;
        iniciarCon("CAJERO", cajero);
        cajaService.usarCaja(cajaB);
        sesionB = cajaService.abrir(new AperturaCajaRequest(new BigDecimal("50"))).id();
        v2 = vender(List.of(new LineaVentaRequest(latte, 1)), List.of(pago("Efectivo", "8")));
        cajaService.cerrar(new CierreCajaRequest(new BigDecimal("57"), "Faltó S/ 1"));

        // V3: admin en caja A; luego se vuelve "antigua" (sin costo guardado).
        sesionUsuario.cerrar();
        usuariosPrueba.iniciarSesionAdministrador();
        cajaService.usarCaja(cajaA);
        v3 = vender(List.of(new LineaVentaRequest(agua600, 1)), List.of(pago("Efectivo", "3")));

        // Merma de café (10 g = 0.50) y ajuste de salida de leche (100 ml = 0.40).
        MovimientoInventarioResponse merma = inventarioService.registrarMerma(cafe, new MermaRequest(new BigDecimal("10"), "Derrame"));
        MovimientoInventarioResponse ajuste = inventarioService.registrarAjuste(leche,
                new AjusteInventarioRequest(TipoMovimiento.AJUSTE_SALIDA, new BigDecimal("100"), "Conteo"));
        em.flush();

        mover("venta", "id_venta", v1, en(15, 9, 30));
        mover("venta", "id_venta", v2, en(15, 14, 10));
        mover("venta", "id_venta", v3, en(16, 9, 45));
        jdbc.update("update sesion_caja set fecha_apertura = ? where id_sesion_caja in (?, ?)", en(15, 8, 0), sesionA, sesionB);
        jdbc.update("update sesion_caja set fecha_cierre = ? where id_sesion_caja = ?", en(15, 20, 0), sesionB);
        mover("movimiento_inventario", "id_movimiento", merma.id(), en(16, 18, 0));
        mover("movimiento_inventario", "id_movimiento", ajuste.id(), en(16, 18, 5));
        jdbc.update("update movimiento_inventario set costo_unitario = null where id_venta = ?", v3);
        jdbc.update("update insumo set costo_promedio = 1.5 where id_insumo = ?", agua);
        em.clear();
    }

    @AfterEach
    void limpiar() {
        cajaLocal.guardar(null);
        sesionUsuario.cerrar();
    }

    // ------------------------------------------------------------------ apoyo

    private Long unidad(String nombre) {
        return jdbc.queryForObject("select id_unidad from unidad_medida where nombre = ?", Long.class, nombre);
    }

    private static LineaCompraRequest linea(Long insumo, Long unidad, String cantidad, String costo) {
        return new LineaCompraRequest(insumo, unidad, new BigDecimal(cantidad), new BigDecimal(costo));
    }

    private PagoRequest pago(String medio, String monto) {
        Long id = jdbc.queryForObject("select id_medio_pago from medio_pago where nombre = ?", Long.class, medio);
        return new PagoRequest(id, new BigDecimal(monto), null, null);
    }

    private Long vender(List<LineaVentaRequest> lineas, List<PagoRequest> pagos) {
        return ventaService.registrar(new RegistrarVentaRequest(null, lineas, pagos)).id();
    }

    private static OffsetDateTime en(int dia, int hora, int minuto) {
        return LocalDateTime.of(2001, 3, dia, hora, minuto).atZone(ZONA).toOffsetDateTime();
    }

    private void mover(String tabla, String columnaId, Long id, OffsetDateTime fecha) {
        jdbc.update("update " + tabla + " set fecha = ? where " + columnaId + " = ?", fecha, id);
    }

    /** Crea el usuario (como ADMINISTRADOR) e inicia sesión con él. */
    private void iniciarCon(String rol, String username) {
        sesionUsuario.cerrar();
        usuariosPrueba.iniciarSesionAdministrador();
        Long idRol = rolRepository.findByNombre(rol).orElseThrow().getId();
        usuarioService.crear(new UsuarioCreateRequest(idRol, "Test", rol, username, "clave123"));
        sesionUsuario.cerrar();
        authService.iniciarSesion(new LoginRequest(username, "clave123"));
    }

    private static void igual(String esperado, BigDecimal real) {
        assertNotNull(real, "esperado " + esperado + " pero fue null");
        assertEquals(0, new BigDecimal(esperado).compareTo(real), "esperado " + esperado + " pero fue " + real);
    }

    private static void sinPermiso(Executable accion) {
        NoAutorizadoException ex = assertThrows(NoAutorizadoException.class, accion);
        assertEquals(NoAutorizadoException.SIN_PERMISO, ex.getCodigo());
    }

    private static FiltroReporte marzo() {
        return new FiltroReporte(DESDE, HASTA);
    }

    // ------------------------------------------------------------------ ventas

    @Test
    void kpisDeVentasIgualesALaOperacionConGananciaExactaYEstimada() {
        ReporteVentasResponse r = reporteService.reporteVentas(marzo());
        ReporteVentasResponse.Kpis k = r.kpis();

        BigDecimal sumaBd = jdbc.queryForObject("select sum(total) from venta where id_venta in (?, ?, ?)",
                BigDecimal.class, v1, v2, v3);
        igual(sumaBd.toPlainString(), k.total());
        igual("30.00", k.total());
        assertEquals(3, k.cantidadVentas());
        igual("10.00", k.ticketPromedio());
        igual("5", k.unidades());
        igual("7.80", k.costo());           // 4.60 + 1.70 + 1.50 (estimado)
        igual("22.20", k.ganancia());
        igual("74.00", k.margenPct());
        assertTrue(k.gananciaEstimada());
    }

    @Test
    void costoGuardadoEnCadaSalidaDeVentaYEntradaDeCompra() {
        BigDecimal costoCafe = jdbc.queryForObject("select costo_unitario from movimiento_inventario where id_venta = ?"
                + " and id_insumo = ?", BigDecimal.class, v1, cafe);
        igual("0.05", costoCafe);
        BigDecimal costoCompra = jdbc.queryForObject("select costo_unitario from movimiento_inventario where id_insumo = ?"
                + " and tipo_movimiento = 'ENTRADA_COMPRA'", BigDecimal.class, agua);
        igual("1.20", costoCompra);
        assertNull(jdbc.queryForObject("select costo_unitario from movimiento_inventario where id_venta = ?",
                BigDecimal.class, v3));
    }

    @Test
    void ventasPorProductoCategoriaMedioCajeroCajaDiaYHora() {
        ReporteVentasResponse r = reporteService.reporteVentas(marzo());

        assertEquals(2, r.topProductos().size());
        ReporteVentasResponse.Producto pLatte = r.topProductos().get(0);
        assertEquals(latte, pLatte.idVariante());
        igual("3", pLatte.unidades());
        igual("24.00", pLatte.importe());
        igual("5.10", pLatte.costo());
        igual("18.90", pLatte.ganancia());
        assertFalse(pLatte.estimada());
        ReporteVentasResponse.Producto pAgua = r.topProductos().get(1);
        igual("2", pAgua.unidades());
        igual("6.00", pAgua.importe());
        igual("2.70", pAgua.costo());       // 1.20 guardado + 1.50 estimado
        igual("3.30", pAgua.ganancia());
        assertTrue(pAgua.estimada());

        assertEquals(List.of("TR Bebidas " + sufijo, "TR Snacks " + sufijo),
                r.porCategoria().stream().map(ReporteVentasResponse.Categoria::categoria).toList());
        igual("18.90", r.porCategoria().get(0).ganancia());
        igual("6.00", r.porCategoria().get(1).importe());
        assertTrue(r.porCategoria().get(1).estimada());

        assertEquals(2, r.porMedioPago().size());
        assertEquals("Efectivo", r.porMedioPago().get(0).medio());
        assertEquals(TipoMedioPago.EFECTIVO, r.porMedioPago().get(0).tipo());
        igual("21.00", r.porMedioPago().get(0).total());
        assertEquals(3, r.porMedioPago().get(0).cantidad());
        assertEquals("Yape", r.porMedioPago().get(1).medio());
        igual("9.00", r.porMedioPago().get(1).total());
        BigDecimal pagos = r.porMedioPago().stream().map(ReporteVentasResponse.MedioPago::total)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        igual("30.00", pagos);

        assertEquals(2, r.porCajero().size());
        igual("22.00", r.porCajero().get(0).total());
        assertEquals(2, r.porCajero().get(0).cantidad());
        igual("11.00", r.porCajero().get(0).ticketPromedio());
        assertEquals("Test CAJERO", r.porCajero().get(1).cajero());
        igual("8.00", r.porCajero().get(1).total());

        assertEquals(List.of(cajaA, cajaB), r.porCaja().stream().map(ReporteVentasResponse.Caja::idCaja).toList());
        igual("22.00", r.porCaja().get(0).total());
        igual("8.00", r.porCaja().get(1).total());

        assertEquals(31, r.porDia().size());
        igual("27.00", r.porDia().get(14).total());
        assertEquals(2, r.porDia().get(14).cantidad());
        igual("3.00", r.porDia().get(15).total());
        igual("0.00", r.porDia().get(0).total());

        assertEquals(24, r.porHora().size());
        igual("22.00", r.porHora().get(9).total());
        assertEquals(2, r.porHora().get(9).cantidad());
        igual("8.00", r.porHora().get(14).total());
        assertEquals(0, r.porHora().get(10).cantidad());
    }

    @Test
    void sesionesDeCajaYFiltroPorCaja() {
        ReporteVentasResponse r = reporteService.reporteVentas(marzo());
        assertEquals(2, r.sesionesCaja().size());
        ReporteVentasResponse.Sesion b = r.sesionesCaja().stream()
                .filter(s -> s.idSesion().equals(sesionB)).findFirst().orElseThrow();
        assertEquals(EstadoSesionCaja.CERRADA, b.estado());
        igual("58.00", b.esperado());       // 50 inicial + 8 efectivo
        igual("57.00", b.contado());
        igual("-1.00", b.diferencia());
        assertEquals("Test CAJERO", b.usuarioCierre());
        ReporteVentasResponse.Sesion a = r.sesionesCaja().stream()
                .filter(s -> s.idSesion().equals(sesionA)).findFirst().orElseThrow();
        assertEquals(EstadoSesionCaja.ABIERTA, a.estado());
        igual("113.00", a.esperado());      // 100 + 10 + 3 efectivo, en vivo
        assertNull(a.contado());
        assertNull(a.cierre());

        ReporteVentasResponse soloB = reporteService.reporteVentas(new FiltroReporte(DESDE, HASTA, cajaB));
        igual("8.00", soloB.kpis().total());
        assertEquals(1, soloB.kpis().cantidadVentas());
        igual("1.70", soloB.kpis().costo());
        assertFalse(soloB.kpis().gananciaEstimada());
        assertEquals(1, soloB.sesionesCaja().size());
        assertEquals(1, soloB.topProductos().size());
    }

    @Test
    void periodoObligatorioYOrdenado() {
        assertThrows(ValidacionException.class, () -> reporteService.reporteVentas(new FiltroReporte(null, HASTA)));
        assertThrows(ValidacionException.class, () -> reporteService.reporteCompras(new FiltroReporte(HASTA, DESDE)));
        ReporteVentasResponse vacio = reporteService.reporteVentas(new FiltroReporte(LocalDate.of(2001, 2, 1),
                LocalDate.of(2001, 2, 2)));
        igual("0.00", vacio.kpis().total());
        igual("0.00", vacio.kpis().margenPct());
        assertEquals(2, vacio.porDia().size());
    }

    // ------------------------------------------------------------------ historial

    @Test
    void totalesDelHistorialRespetanFiltroYCajero() {
        ResumenHistorialResponse todos = ventaService.totalesHistorial(new VentaFiltro(DESDE, HASTA, null, null, null, null));
        assertEquals(3, todos.cantidad());
        igual("30.00", todos.total());
        ResumenHistorialResponse cajaA = ventaService.totalesHistorial(
                new VentaFiltro(DESDE, HASTA, null, null, null, null, this.cajaA, null, null));
        assertEquals(2, cajaA.cantidad());
        igual("22.00", cajaA.total());
        assertEquals(ventaService.listar(new VentaFiltro(DESDE, HASTA, null, null, null, null),
                org.springframework.data.domain.PageRequest.of(0, 10)).getTotalElements(), todos.cantidad());

        sesionUsuario.cerrar();
        authService.iniciarSesion(new LoginRequest(cajero, "clave123"));
        ResumenHistorialResponse propias = ventaService.totalesHistorial(new VentaFiltro(DESDE, HASTA, null, null, null, null));
        assertEquals(1, propias.cantidad());
        igual("8.00", propias.total());
    }

    // ------------------------------------------------------------------ inventario

    @Test
    void inventarioValorizadoEstadosYMermasDelPeriodo() {
        ReporteInventarioResponse r = reporteService.reporteInventario(marzo(), false);

        BigDecimal valorBd = jdbc.queryForList("select stock_actual, costo_promedio from insumo where estado = 'ACTIVO'")
                .stream()
                .map(f -> ((BigDecimal) f.get("stock_actual")).multiply((BigDecimal) f.get("costo_promedio"))
                        .setScale(2, RoundingMode.HALF_UP))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        igual(valorBd.toPlainString(), r.kpis().valorInventario());
        assertEquals(jdbc.queryForObject("select count(*) from insumo where estado = 'ACTIVO'", Long.class),
                r.kpis().activos());

        ReporteInventarioResponse.Insumo iCafe = r.insumos().stream().filter(i -> i.id().equals(cafe)).findFirst().orElseThrow();
        igual("936", iCafe.stock());       // 1000 − 36 − 18 − 10
        igual("46.80", iCafe.valor());
        assertEquals(EstadoStock.OK, iCafe.estado());
        ReporteInventarioResponse.Insumo iAgua = r.insumos().stream().filter(i -> i.id().equals(agua)).findFirst().orElseThrow();
        igual("8", iAgua.stock());
        igual("12.00", iAgua.valor());      // 8 × 1.50
        assertEquals(EstadoStock.BAJO, iAgua.estado());
        assertEquals(EstadoStock.SIN_STOCK, r.insumos().stream().filter(i -> i.id().equals(azucar)).findFirst()
                .orElseThrow().estado());

        assertEquals(2, r.mermasYAjustes().size());
        assertEquals(TipoMovimiento.AJUSTE_SALIDA, r.mermasYAjustes().get(0).tipo());
        igual("0.40", r.mermasYAjustes().get(0).valor());
        assertEquals(TipoMovimiento.MERMA, r.mermasYAjustes().get(1).tipo());
        igual("0.50", r.mermasYAjustes().get(1).valor());
        assertEquals("Derrame", r.mermasYAjustes().get(1).motivo());
        assertFalse(r.mermasYAjustes().get(1).estimado());
        igual("0.50", r.totalesMovimientos().mermas());
        igual("0.40", r.totalesMovimientos().ajustesSalida());
        igual("0.00", r.totalesMovimientos().ajustesEntrada());

        ReporteInventarioResponse bajos = reporteService.reporteInventario(marzo(), true);
        List<Long> ids = bajos.insumos().stream().map(ReporteInventarioResponse.Insumo::id).toList();
        assertTrue(ids.contains(agua) && ids.contains(azucar));
        assertFalse(ids.contains(cafe));
        assertEquals(r.kpis(), bajos.kpis());
    }

    // ------------------------------------------------------------------ compras

    @Test
    void comprasConfirmadasPorDiaProveedorEInsumo() {
        ReporteComprasResponse r = reporteService.reporteCompras(marzo());

        igual("70.00", r.kpis().total());   // 58 + 12 (el borrador no cuenta)
        assertEquals(2, r.kpis().cantidad());
        assertEquals(2, r.kpis().proveedores());
        assertEquals(proveedorA, r.porProveedor().get(0).idProveedor());
        igual("58.00", r.porProveedor().get(0).total());
        assertEquals(List.of(cafe, agua, leche),
                r.insumosMasComprados().stream().map(ReporteComprasResponse.InsumoComprado::idInsumo).toList());
        igual("1000", r.insumosMasComprados().get(0).cantidad());
        assertEquals("g", r.insumosMasComprados().get(0).unidad());
        igual("50.00", r.insumosMasComprados().get(0).importe());
        assertEquals(31, r.porDia().size());
        igual("58.00", r.porDia().get(9).total());
        igual("12.00", r.porDia().get(11).total());
        assertEquals(LocalDate.of(2001, 3, 12), r.compras().get(0).fecha());
        assertEquals(TipoComprobante.BOLETA, r.compras().get(0).tipoComprobante());
        assertEquals("B001-7", r.compras().get(0).numeroComprobante());
    }

    // ------------------------------------------------------------------ inicio

    @Test
    void resumenDeInicioCuadraConElReporteDeHoy() {
        cajaService.usarCaja(cajaA);
        vender(List.of(new LineaVentaRequest(latte, 1)), List.of(pago("Efectivo", "8")));
        LocalDate hoy = LocalDate.now(ZONA);

        InicioAdminResponse inicio = reporteService.resumenInicio();
        ReporteVentasResponse deHoy = reporteService.reporteVentas(new FiltroReporte(hoy, hoy));

        igual(deHoy.kpis().total().toPlainString(), inicio.hoy().total());
        assertEquals(deHoy.kpis().cantidadVentas(), inicio.hoy().ventas());
        igual(deHoy.kpis().ganancia().toPlainString(), inicio.hoy().ganancia());
        assertTrue(inicio.hoy().ventas() >= 1);
        assertFalse(inicio.topDeSieteDias());
        assertTrue(inicio.topProductos().size() <= 5 && !inicio.topProductos().isEmpty());
        assertEquals(7, inicio.ultimos7Dias().size());
        assertEquals(hoy, inicio.ultimos7Dias().get(6).fecha());
        igual(inicio.hoy().total().toPlainString(), inicio.ultimos7Dias().get(6).total());
        igual(inicio.ultimos7Dias().get(5).total().toPlainString(), inicio.totalAyer());

        InicioAdminResponse.CajaAbierta abierta = inicio.cajasAbiertas().stream()
                .filter(c -> c.idSesion().equals(sesionA)).findFirst().orElseThrow();
        assertTrue(abierta.deOtroDia());
        igual("121.00", abierta.esperado());
        assertTrue(inicio.alertas().stream().anyMatch(a -> a.tipo() == InicioAdminResponse.TipoAlerta.CAJA_ABIERTA_OTRO_DIA
                && a.mensaje().contains("TR Caja A " + sufijo)));
        assertTrue(inicio.alertas().stream().anyMatch(a -> a.tipo() == InicioAdminResponse.TipoAlerta.SIN_STOCK));
        assertEquals(jdbc.queryForObject("select count(*) from insumo where estado = 'ACTIVO' and stock_actual <= stock_minimo",
                Long.class), inicio.bajoStock());
        assertTrue(inicio.primerosBajoStock().size() <= 5);
        assertEquals(EstadoStock.SIN_STOCK, inicio.primerosBajoStock().get(0).estado());
        assertEquals(jdbc.queryForObject("select count(*) from compra where estado = 'EN_PROCESO'", Long.class),
                inicio.comprasBorrador());
    }

    // ------------------------------------------------------------------ permisos

    @Test
    void permisosPorRol() {
        iniciarCon("COMPRAS", "rpcom" + sufijo);
        assertNotNull(reporteService.reporteCompras(marzo()));
        sinPermiso(() -> reporteService.reporteVentas(marzo()));
        sinPermiso(() -> reporteService.reporteInventario(marzo(), false));
        sinPermiso(() -> reporteService.resumenInicio());

        iniciarCon("ALMACEN", "rpalm" + sufijo);
        assertNotNull(reporteService.reporteInventario(marzo(), true));
        sinPermiso(() -> reporteService.reporteVentas(marzo()));
        sinPermiso(() -> reporteService.reporteCompras(marzo()));
        sinPermiso(() -> reporteService.resumenInicio());

        sesionUsuario.cerrar();
        authService.iniciarSesion(new LoginRequest(cajero, "clave123"));
        sinPermiso(() -> reporteService.reporteVentas(marzo()));
        sinPermiso(() -> reporteService.reporteInventario(marzo(), false));
        sinPermiso(() -> reporteService.reporteCompras(marzo()));
        sinPermiso(() -> reporteService.resumenInicio());
    }
}
