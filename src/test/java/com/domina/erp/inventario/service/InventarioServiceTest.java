package com.domina.erp.inventario.service;

import com.domina.erp.soporte.UsuariosDePrueba;
import com.domina.erp.inventario.dto.AjusteInventarioRequest;
import com.domina.erp.inventario.dto.InsumoCreateRequest;
import com.domina.erp.inventario.dto.InsumoResponse;
import com.domina.erp.inventario.dto.MermaRequest;
import com.domina.erp.inventario.dto.MovimientoFiltro;
import com.domina.erp.inventario.dto.MovimientoInventarioResponse;
import com.domina.erp.inventario.entity.Insumo;
import com.domina.erp.inventario.entity.TipoMovimiento;
import com.domina.erp.inventario.repository.InsumoRepository;
import com.domina.erp.inventario.repository.UnidadMedidaRepository;
import com.domina.erp.seguridad.dto.LoginRequest;
import com.domina.erp.seguridad.dto.UsuarioCreateRequest;
import com.domina.erp.seguridad.repository.RolRepository;
import com.domina.erp.seguridad.service.AuthService;
import com.domina.erp.seguridad.service.UsuarioService;
import com.domina.erp.shared.exception.NoAutorizadoException;
import com.domina.erp.shared.exception.ReglaNegocioException;
import com.domina.erp.shared.exception.ValidacionException;
import com.domina.erp.shared.session.SesionUsuario;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest
@Transactional
class InventarioServiceTest {

    @Autowired
    private InventarioService inventarioService;

    @Autowired
    private InsumoService insumoService;

    @Autowired
    private InsumoRepository insumoRepository;

    @Autowired
    private UnidadMedidaRepository unidadMedidaRepository;

    @Autowired
    private UsuarioService usuarioService;

    @Autowired
    private AuthService authService;
    @Autowired private UsuariosDePrueba usuariosPrueba;

    @Autowired
    private SesionUsuario sesionUsuario;

    @Autowired
    private RolRepository rolRepository;

    private Long insumoId;

    @BeforeEach
    void prepararDatos() {
        sesionUsuario.cerrar();
        usuariosPrueba.iniciarSesionAdministrador();

        Long unidadId = unidadMedidaRepository.findByNombre("gramo").orElseThrow().getId();
        insumoId = insumoService.crear(
                new InsumoCreateRequest(unidadId, "TEST-Café", null, BigDecimal.ZERO)).id();

        Long rolAlmacen = rolRepository.findByNombre("ALMACEN").orElseThrow().getId();
        usuarioService.crear(new UsuarioCreateRequest(rolAlmacen, "Ana", "Ruiz", "aalmacen", "clave123"));
    }

    private void iniciarComoAlmacen() {
        sesionUsuario.cerrar();
        authService.iniciarSesion(new LoginRequest("aalmacen", "clave123"));
    }

    private void fijarStock(String cantidad) {
        Insumo insumo = insumoRepository.findById(insumoId).orElseThrow();
        insumo.setStockActual(new BigDecimal(cantidad));
        insumoRepository.flush();
    }

    private BigDecimal stockActual() {
        return insumoRepository.findById(insumoId).orElseThrow().getStockActual();
    }

    @Test
    void mermaDescuentaStockYCreaMovimiento() {
        fijarStock("1000");
        iniciarComoAlmacen();

        MovimientoInventarioResponse movimiento = inventarioService.registrarMerma(
                insumoId, new MermaRequest(new BigDecimal("100"), "Derrame"));

        assertEquals(TipoMovimiento.MERMA, movimiento.tipo());
        assertEquals(0, new BigDecimal("900").compareTo(stockActual()));
        assertEquals(1, inventarioService.listarMovimientos(insumoId, null, PageRequest.of(0, 10))
                .getTotalElements());
    }

    @Test
    void mermaNoPuedeDejarElStockNegativo() {
        fijarStock("50");
        iniciarComoAlmacen();

        assertThrows(ReglaNegocioException.class, () -> inventarioService.registrarMerma(
                insumoId, new MermaRequest(new BigDecimal("100"), "Derrame")));
        assertEquals(0, new BigDecimal("50").compareTo(stockActual()));
    }

    @Test
    void ajusteDeEntradaIncrementaElStock() {
        fijarStock("0");
        iniciarComoAlmacen();

        inventarioService.registrarAjuste(insumoId,
                new AjusteInventarioRequest(TipoMovimiento.AJUSTE_ENTRADA, new BigDecimal("200"), "Conteo"));

        assertEquals(0, new BigDecimal("200").compareTo(stockActual()));
    }

    @Test
    void ajusteDeSalidaDisminuyeElStock() {
        fijarStock("300");
        iniciarComoAlmacen();

        inventarioService.registrarAjuste(insumoId,
                new AjusteInventarioRequest(TipoMovimiento.AJUSTE_SALIDA, new BigDecimal("100"), "Conteo"));

        assertEquals(0, new BigDecimal("200").compareTo(stockActual()));
    }

    @Test
    void ajusteDeSalidaNoPuedeDejarElStockNegativo() {
        fijarStock("50");
        iniciarComoAlmacen();

        assertThrows(ReglaNegocioException.class, () -> inventarioService.registrarAjuste(insumoId,
                new AjusteInventarioRequest(TipoMovimiento.AJUSTE_SALIDA, new BigDecimal("100"), "Conteo")));
    }

    @Test
    void rechazaCantidadMenorOIgualACero() {
        iniciarComoAlmacen();
        assertThrows(ValidacionException.class, () -> inventarioService.registrarMerma(
                insumoId, new MermaRequest(BigDecimal.ZERO, "Derrame")));
    }

    @Test
    void rechazaMotivoVacio() {
        iniciarComoAlmacen();
        assertThrows(ValidacionException.class, () -> inventarioService.registrarMerma(
                insumoId, new MermaRequest(new BigDecimal("10"), " ")));
    }

    @Test
    void administradorPuedeRegistrarMerma() {
        fijarStock("100");

        MovimientoInventarioResponse movimiento = inventarioService.registrarMerma(
                insumoId, new MermaRequest(new BigDecimal("10"), "Ajuste admin"));

        assertEquals(TipoMovimiento.MERMA, movimiento.tipo());
        assertEquals(0, new BigDecimal("90").compareTo(stockActual()));
    }

    @Test
    void rolSinPermisoNoPuedeRegistrarMerma() {
        Long rolCajero = rolRepository.findByNombre("CAJERO").orElseThrow().getId();
        usuarioService.crear(new UsuarioCreateRequest(rolCajero, "Caja", "Uno", "caja1", "clave123"));
        sesionUsuario.cerrar();
        authService.iniciarSesion(new LoginRequest("caja1", "clave123"));

        assertThrows(NoAutorizadoException.class, () -> inventarioService.registrarMerma(
                insumoId, new MermaRequest(new BigDecimal("10"), "Derrame")));
    }

    @Test
    void filtraMovimientosPorTipoYFecha() {
        fijarStock("1000");
        iniciarComoAlmacen();
        inventarioService.registrarMerma(insumoId, new MermaRequest(new BigDecimal("100"), "Derrame"));
        inventarioService.registrarAjuste(insumoId,
                new AjusteInventarioRequest(TipoMovimiento.AJUSTE_ENTRADA, new BigDecimal("50"), "Conteo"));

        long mermas = inventarioService.listarMovimientos(insumoId,
                new MovimientoFiltro(null, null, TipoMovimiento.MERMA), PageRequest.of(0, 10)).getTotalElements();
        assertEquals(1, mermas);

        LocalDate hoy = LocalDate.now();
        long enRango = inventarioService.listarMovimientos(insumoId,
                new MovimientoFiltro(hoy.minusDays(1), hoy, null), PageRequest.of(0, 10)).getTotalElements();
        assertEquals(2, enRango);

        long futuro = inventarioService.listarMovimientos(insumoId,
                new MovimientoFiltro(hoy.plusDays(1), null, null), PageRequest.of(0, 10)).getTotalElements();
        assertEquals(0, futuro);
    }
}
