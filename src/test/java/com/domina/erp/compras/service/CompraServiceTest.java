package com.domina.erp.compras.service;

import com.domina.erp.soporte.UsuariosDePrueba;
import com.domina.erp.compras.dto.CompraFiltro;
import com.domina.erp.compras.dto.CompraRequest;
import com.domina.erp.compras.dto.CompraResponse;
import com.domina.erp.compras.dto.DetalleCompraResponse;
import com.domina.erp.compras.dto.LineaCompraRequest;
import com.domina.erp.compras.entity.EstadoCompra;
import com.domina.erp.compras.entity.TipoComprobante;
import com.domina.erp.compras.repository.CompraRepository;
import com.domina.erp.inventario.dto.InsumoCreateRequest;
import com.domina.erp.inventario.dto.MermaRequest;
import com.domina.erp.inventario.entity.Insumo;
import com.domina.erp.inventario.entity.MovimientoInventario;
import com.domina.erp.inventario.entity.TipoMovimiento;
import com.domina.erp.inventario.repository.InsumoRepository;
import com.domina.erp.inventario.repository.MovimientoInventarioRepository;
import com.domina.erp.inventario.repository.UnidadMedidaRepository;
import com.domina.erp.inventario.service.InsumoService;
import com.domina.erp.inventario.service.InventarioService;
import com.domina.erp.seguridad.dto.LoginRequest;
import com.domina.erp.seguridad.dto.UsuarioCreateRequest;
import com.domina.erp.seguridad.repository.RolRepository;
import com.domina.erp.seguridad.service.AuthService;
import com.domina.erp.seguridad.service.UsuarioService;
import com.domina.erp.shared.dto.EstadoRequest;
import com.domina.erp.shared.enums.Estado;
import com.domina.erp.shared.exception.NoAutorizadoException;
import com.domina.erp.shared.exception.ReglaNegocioException;
import com.domina.erp.shared.exception.ValidacionException;
import com.domina.erp.shared.session.SesionUsuario;
import com.domina.erp.terceros.dto.ProveedorRequest;
import com.domina.erp.terceros.service.ProveedorService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@Transactional
class CompraServiceTest {

    @Autowired private CompraService compraService;
    @Autowired private CompraRepository compraRepository;
    @Autowired private ProveedorService proveedorService;
    @Autowired private InsumoService insumoService;
    @Autowired private InventarioService inventarioService;
    @Autowired private InsumoRepository insumoRepository;
    @Autowired private MovimientoInventarioRepository movimientoRepository;
    @Autowired private UnidadMedidaRepository unidadMedidaRepository;
    @Autowired private UsuarioService usuarioService;
    @Autowired private RolRepository rolRepository;
    @Autowired private AuthService authService;
    @Autowired private UsuariosDePrueba usuariosPrueba;
    @Autowired private SesionUsuario sesionUsuario;

    private Long proveedorId;
    private Long cafeId;
    private Long lecheId;
    private Long gramo;
    private Long kilogramo;
    private Long mililitro;
    private Long litro;

    @BeforeEach
    void prepararDatos() {
        sesionUsuario.cerrar();
        usuariosPrueba.iniciarSesionAdministrador();

        gramo = unidad("gramo");
        kilogramo = unidad("kilogramo");
        mililitro = unidad("mililitro");
        litro = unidad("litro");

        proveedorId = proveedorService.crear(new ProveedorRequest(null, null, "TEST Proveedor Café", null, null)).id();
        cafeId = insumoService.crear(new InsumoCreateRequest(gramo, "TEST-Café en grano", null, BigDecimal.ZERO)).id();
        lecheId = insumoService.crear(new InsumoCreateRequest(mililitro, "TEST-Leche", null, BigDecimal.ZERO)).id();
    }

    // ------------------------------------------------------------------ apoyo

    private Long unidad(String nombre) {
        return unidadMedidaRepository.findByNombre(nombre).orElseThrow().getId();
    }

    private static LineaCompraRequest linea(Long insumo, Long unidad, String cantidad, String costo) {
        return new LineaCompraRequest(insumo, unidad, new BigDecimal(cantidad), new BigDecimal(costo));
    }

    private CompraRequest compra(LineaCompraRequest... lineas) {
        return new CompraRequest(proveedorId, null, TipoComprobante.FACTURA, "f001-123", List.of(lineas));
    }

    private Insumo insumo(Long id) {
        return insumoRepository.findById(id).orElseThrow();
    }

    private void fijarStockYCosto(Long id, String stock, String costo) {
        Insumo insumo = insumo(id);
        insumo.setStockActual(new BigDecimal(stock));
        insumo.setCostoPromedio(new BigDecimal(costo));
        insumoRepository.flush();
    }

    private static void igual(String esperado, BigDecimal real) {
        assertEquals(0, new BigDecimal(esperado).compareTo(real), "esperado " + esperado + " pero fue " + real);
    }

    private void iniciarCon(String rol, String username) {
        Long idRol = rolRepository.findByNombre(rol).orElseThrow().getId();
        usuarioService.crear(new UsuarioCreateRequest(idRol, "Test", rol, username, "clave123"));
        sesionUsuario.cerrar();
        authService.iniciarSesion(new LoginRequest(username, "clave123"));
    }

    // ------------------------------------------------------------------ cálculo y conversión

    @Test
    void calculaFactorCantidadBaseSubtotalYTotal() {
        CompraResponse c = compraService.crear(compra(
                linea(cafeId, kilogramo, "2", "40"),
                linea(lecheId, litro, "10", "5.50")));

        assertEquals(EstadoCompra.EN_PROCESO, c.estado());
        assertTrue(c.editable());
        assertEquals("F001-123", c.numeroDocumento());
        DetalleCompraResponse cafe = c.lineas().get(0);
        igual("1000", cafe.factorConversion());
        igual("2000", cafe.cantidadBase());
        igual("80.00", cafe.subtotal());
        assertEquals("g", cafe.unidadBase().simbolo());
        assertEquals("kg", cafe.unidadCompra().simbolo());

        DetalleCompraResponse leche = c.lineas().get(1);
        igual("10000", leche.cantidadBase());
        igual("55.00", leche.subtotal());
        igual("135.00", c.total());
    }

    @Test
    void redondeaSubtotalHalfUpYConvierteDeUnidadMayorAMenor() {
        // insumo en kg, compra en gramos: 250 g → 0.25 kg; 3 × 1.3333 = 3.9999 → 4.00
        Long azucar = insumoService.crear(new InsumoCreateRequest(kilogramo, "TEST-Azúcar", null, BigDecimal.ZERO)).id();
        CompraResponse c = compraService.crear(compra(
                linea(azucar, gramo, "250", "0.01"),
                linea(cafeId, gramo, "3", "1.3333")));

        igual("0.001", c.lineas().get(0).factorConversion());
        igual("0.25", c.lineas().get(0).cantidadBase());
        igual("2.50", c.lineas().get(0).subtotal());
        igual("4.00", c.lineas().get(1).subtotal());
        igual("6.50", c.total());
    }

    @Test
    void rechazaUnidadDeOtraMagnitud() {
        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class,
                () -> compraService.crear(compra(linea(cafeId, litro, "1", "10"))));
        assertEquals(CompraService.UNIDAD_INCOMPATIBLE, ex.getCodigo());
    }

    @Test
    void borradorPuedeGuardarseSinLineasPeroNoConfirmarse() {
        CompraResponse c = compraService.crear(new CompraRequest(proveedorId, null, null, null, null));
        igual("0", c.total());
        assertTrue(c.lineas().isEmpty());

        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class, () -> compraService.confirmar(c.id()));
        assertEquals(CompraService.COMPRA_SIN_LINEAS, ex.getCodigo());
    }

    @Test
    void numeroDeComprobanteExigeTipoYFechaNoPuedeSerFutura() {
        assertThrows(ValidacionException.class, () -> compraService.crear(
                new CompraRequest(proveedorId, null, null, "F001-1", List.of())));
        assertThrows(ValidacionException.class, () -> compraService.crear(
                new CompraRequest(proveedorId, LocalDate.now().plusDays(1), null, null, List.of())));
    }

    @Test
    void rechazaInsumoOProveedorInactivo() {
        insumoService.cambiarEstado(cafeId, new EstadoRequest(Estado.INACTIVO));
        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class,
                () -> compraService.crear(compra(linea(cafeId, gramo, "1", "1"))));
        assertEquals(CompraService.INSUMO_INACTIVO, ex.getCodigo());

        proveedorService.cambiarEstado(proveedorId, new EstadoRequest(Estado.INACTIVO));
        ex = assertThrows(ReglaNegocioException.class,
                () -> compraService.crear(compra(linea(lecheId, mililitro, "1", "1"))));
        assertEquals(CompraService.PROVEEDOR_INACTIVO, ex.getCodigo());
    }

    @Test
    void actualizarReemplazaLineasYRecalcula() {
        CompraResponse c = compraService.crear(compra(linea(cafeId, kilogramo, "1", "40")));
        CompraResponse editada = compraService.actualizar(c.id(), compra(
                linea(lecheId, litro, "2", "4"),
                linea(lecheId, mililitro, "500", "0.005")));

        assertEquals(2, editada.lineas().size());
        igual("10.50", editada.total());
        assertEquals(2, compraRepository.findById(c.id()).orElseThrow().getDetalles().size());
    }

    // ------------------------------------------------------------------ confirmación

    @Test
    void confirmarSubeStockYCreaMovimientosDeEntradaCompra() {
        CompraResponse c = compraService.crear(compra(
                linea(cafeId, kilogramo, "2", "40"),
                linea(lecheId, litro, "10", "5.50")));

        CompraResponse confirmada = compraService.confirmar(c.id());

        assertEquals(EstadoCompra.CONFIRMADA, confirmada.estado());
        assertFalse(confirmada.editable());
        igual("2000", insumo(cafeId).getStockActual());
        igual("10000", insumo(lecheId).getStockActual());

        List<MovimientoInventario> movimientos = movimientoRepository.findAll().stream()
                .filter(m -> c.id().equals(m.getIdCompra())).toList();
        assertEquals(2, movimientos.size());
        assertTrue(movimientos.stream().allMatch(m -> m.getTipoMovimiento() == TipoMovimiento.ENTRADA_COMPRA));
    }

    @Test
    void costoPromedioConStockCeroEsElCostoDeLaCompra() {
        CompraResponse c = compraService.crear(compra(linea(cafeId, kilogramo, "2", "40")));
        compraService.confirmar(c.id());

        Insumo cafe = insumo(cafeId);
        igual("0.04", cafe.getCostoPromedio());   // 80 / 2000 g
        igual("0.04", cafe.getUltimoCosto());
        igual("0.04", insumoService.obtener(cafeId).costoPromedio());
    }

    @Test
    void costoPromedioPonderaConElStockAnterior() {
        fijarStockYCosto(cafeId, "1000", "0.03");
        CompraResponse c = compraService.crear(compra(linea(cafeId, kilogramo, "1", "50")));
        compraService.confirmar(c.id());

        Insumo cafe = insumo(cafeId);
        // (1000·0.03 + 1000·0.05) / 2000 = 0.04
        igual("0.04", cafe.getCostoPromedio());
        igual("0.05", cafe.getUltimoCosto());
        igual("2000", cafe.getStockActual());
    }

    @Test
    void dosLineasDelMismoInsumoSeAgrupan() {
        fijarStockYCosto(cafeId, "1000", "0.03");
        CompraResponse c = compraService.crear(compra(
                linea(cafeId, kilogramo, "1", "40"),    // 1000 g a 0.04
                linea(cafeId, gramo, "2000", "0.07")));  // 2000 g a 0.07 → 140
        compraService.confirmar(c.id());

        Insumo cafe = insumo(cafeId);
        igual("4000", cafe.getStockActual());
        // compra: 180 / 3000 = 0.06; promedio (30 + 180) / 4000 = 0.0525
        igual("0.06", cafe.getUltimoCosto());
        igual("0.0525", cafe.getCostoPromedio());
        long movimientos = movimientoRepository.findAll().stream()
                .filter(m -> c.id().equals(m.getIdCompra())).count();
        assertEquals(1, movimientos);
    }

    @Test
    void mermaNoCambiaElCostoPromedio() {
        CompraResponse c = compraService.crear(compra(linea(cafeId, kilogramo, "1", "40")));
        compraService.confirmar(c.id());
        inventarioService.registrarMerma(cafeId, new MermaRequest(new BigDecimal("100"), "Derrame"));

        igual("900", insumo(cafeId).getStockActual());
        igual("0.04", insumo(cafeId).getCostoPromedio());
    }

    @Test
    void compraConfirmadaNoSeEditaNiEliminaNiReconfirma() {
        CompraResponse c = compraService.crear(compra(linea(cafeId, kilogramo, "1", "40")));
        compraService.confirmar(c.id());

        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class,
                () -> compraService.actualizar(c.id(), compra(linea(cafeId, kilogramo, "5", "40"))));
        assertEquals(CompraService.COMPRA_NO_EDITABLE, ex.getCodigo());
        assertEquals(CompraService.COMPRA_NO_EDITABLE,
                assertThrows(ReglaNegocioException.class, () -> compraService.eliminar(c.id())).getCodigo());
        assertEquals(CompraService.COMPRA_NO_EDITABLE,
                assertThrows(ReglaNegocioException.class, () -> compraService.confirmar(c.id())).getCodigo());
        igual("1000", insumo(cafeId).getStockActual());
    }

    @Test
    void eliminarBorradorLoBorraConSusLineas() {
        CompraResponse c = compraService.crear(compra(linea(cafeId, kilogramo, "1", "40")));
        compraService.eliminar(c.id());
        compraRepository.flush();
        assertTrue(compraRepository.findById(c.id()).isEmpty());
    }

    @Test
    void comprobanteSePuedeAsignarYQuitarAunConfirmada() {
        CompraResponse c = compraService.crear(compra(linea(cafeId, kilogramo, "1", "40")));
        compraService.confirmar(c.id());

        CompraResponse con = compraService.asignarComprobante(c.id(), "compras/2026/abc.pdf", "factura.pdf");
        assertEquals("compras/2026/abc.pdf", con.comprobanteRef());
        assertEquals("factura.pdf", con.comprobanteNombre());
        assertTrue(compraService.listar(new CompraFiltro(null, null, proveedorId, null, null), PageRequest.of(0, 10))
                .getContent().get(0).tieneComprobante());

        CompraResponse sin = compraService.quitarComprobante(c.id());
        assertNull(sin.comprobanteRef());
        assertNull(sin.comprobanteNombre());
    }

    // ------------------------------------------------------------------ listar y contar

    @Test
    void filtraPorEstadoProveedorFechaYTexto() {
        Long otroProveedor = proveedorService.crear(new ProveedorRequest(null, null, "TEST Lácteos Norte", null, null)).id();
        CompraResponse a = compraService.crear(compra(linea(cafeId, kilogramo, "1", "40")));
        compraService.crear(new CompraRequest(otroProveedor, LocalDate.now().minusDays(10), TipoComprobante.BOLETA,
                "B002-77", List.of(linea(lecheId, litro, "1", "4"))));
        compraService.confirmar(a.id());

        PageRequest pagina = PageRequest.of(0, 50);
        assertEquals(1, compraService.listar(new CompraFiltro(null, null, proveedorId, null, null), pagina).getTotalElements());
        assertEquals(1, compraService.listar(new CompraFiltro(null, null, otroProveedor, EstadoCompra.EN_PROCESO, null), pagina).getTotalElements());
        assertEquals(0, compraService.listar(new CompraFiltro(null, null, otroProveedor, EstadoCompra.CONFIRMADA, null), pagina).getTotalElements());
        assertEquals(1, compraService.listar(new CompraFiltro(null, null, null, null, "lácteos"), pagina).getTotalElements());
        assertEquals(1, compraService.listar(new CompraFiltro(null, null, null, null, "b002"), pagina).getTotalElements());

        LocalDate hoy = LocalDate.now();
        long deHoy = compraService.listar(new CompraFiltro(hoy, hoy, proveedorId, null, null), pagina).getTotalElements();
        assertEquals(1, deHoy);
        long antiguas = compraService.listar(new CompraFiltro(hoy.minusDays(11), hoy.minusDays(9), otroProveedor, null, null), pagina)
                .getTotalElements();
        assertEquals(1, antiguas);
        assertEquals(0, compraService.listar(new CompraFiltro(hoy, hoy, otroProveedor, null, null), pagina).getTotalElements());

        assertTrue(compraService.contarBorradores() >= 1);
    }

    // ------------------------------------------------------------------ permisos

    @Test
    void rolComprasPuedeRegistrarYConfirmar() {
        iniciarCon("COMPRAS", "tcompras");
        CompraResponse c = compraService.crear(compra(linea(cafeId, kilogramo, "1", "40")));
        assertEquals(EstadoCompra.CONFIRMADA, compraService.confirmar(c.id()).estado());
    }

    @Test
    void cajeroYAlmacenNoTienenAcceso() {
        CompraResponse c = compraService.crear(compra(linea(cafeId, kilogramo, "1", "40")));

        iniciarCon("ALMACEN", "talmacen");
        assertThrows(NoAutorizadoException.class, () -> compraService.confirmar(c.id()));
        assertThrows(NoAutorizadoException.class, () -> compraService.listar(null, PageRequest.of(0, 10)));

        sesionUsuario.cerrar();
        usuariosPrueba.iniciarSesionAdministrador();
        iniciarCon("CAJERO", "tcajero");
        assertThrows(NoAutorizadoException.class, () -> compraService.crear(compra(linea(cafeId, kilogramo, "1", "40"))));
        assertThrows(NoAutorizadoException.class, () -> compraService.contarBorradores());
    }
}
