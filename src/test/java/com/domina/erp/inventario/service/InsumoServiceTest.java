package com.domina.erp.inventario.service;

import com.domina.erp.soporte.UsuariosDePrueba;
import com.domina.erp.inventario.dto.InsumoCreateRequest;
import com.domina.erp.inventario.dto.InsumoFiltro;
import com.domina.erp.inventario.dto.InsumoResponse;
import com.domina.erp.inventario.dto.InsumoUpdateRequest;
import com.domina.erp.inventario.entity.Insumo;
import com.domina.erp.inventario.repository.InsumoRepository;
import com.domina.erp.inventario.repository.UnidadMedidaRepository;
import com.domina.erp.seguridad.dto.LoginRequest;
import com.domina.erp.seguridad.dto.UsuarioCreateRequest;
import com.domina.erp.seguridad.repository.RolRepository;
import com.domina.erp.seguridad.service.AuthService;
import com.domina.erp.seguridad.service.UsuarioService;
import com.domina.erp.shared.exception.NoAutorizadoException;
import com.domina.erp.shared.exception.NoEncontradoException;
import com.domina.erp.shared.exception.ValidacionException;
import com.domina.erp.shared.session.SesionUsuario;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest
@Transactional
class InsumoServiceTest {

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

    private Long unidadId;

    @BeforeEach
    void iniciarSesionAdministrador() {
        sesionUsuario.cerrar();
        usuariosPrueba.iniciarSesionAdministrador();
        unidadId = unidadMedidaRepository.findByNombre("gramo").orElseThrow().getId();
    }

    @Test
    void creaInsumoConStockInicialCero() {
        InsumoResponse creado = insumoService.crear(
                new InsumoCreateRequest(unidadId, "TEST-Café", "Grano molido", new BigDecimal("1000")));

        assertEquals(0, BigDecimal.ZERO.compareTo(creado.stockActual()));
        assertEquals(0, new BigDecimal("1000").compareTo(creado.stockMinimo()));
    }

    @Test
    void actualizarNoModificaElStockActual() {
        InsumoResponse creado = insumoService.crear(
                new InsumoCreateRequest(unidadId, "TEST-A", null, new BigDecimal("100")));
        Insumo insumo = insumoRepository.findById(creado.id()).orElseThrow();
        insumo.setStockActual(new BigDecimal("500"));

        insumoService.actualizar(creado.id(),
                new InsumoUpdateRequest(unidadId, "TEST-A2", null, new BigDecimal("200")));

        Insumo actualizado = insumoRepository.findById(creado.id()).orElseThrow();
        assertEquals(0, new BigDecimal("500").compareTo(actualizado.getStockActual()));
        assertEquals(0, new BigDecimal("200").compareTo(actualizado.getStockMinimo()));
    }

    @Test
    void rechazaUnidadInexistente() {
        assertThrows(NoEncontradoException.class, () -> insumoService.crear(
                new InsumoCreateRequest(999999L, "TEST-X", null, BigDecimal.ZERO)));
    }

    @Test
    void rechazaStockMinimoNegativo() {
        assertThrows(ValidacionException.class, () -> insumoService.crear(
                new InsumoCreateRequest(unidadId, "TEST-X", null, new BigDecimal("-1"))));
    }

    @Test
    void filtroBajoStockDevuelveSoloLosQueEstanBajoElMinimo() {
        insumoService.crear(new InsumoCreateRequest(unidadId, "TEST-Bajo", null, new BigDecimal("1000")));
        InsumoResponse alto = insumoService.crear(
                new InsumoCreateRequest(unidadId, "TEST-Alto", null, BigDecimal.ZERO));
        Insumo insumoAlto = insumoRepository.findById(alto.id()).orElseThrow();
        insumoAlto.setStockActual(new BigDecimal("5000"));

        Page<InsumoResponse> resultado = insumoService.listar(
                new InsumoFiltro("TEST-", null, true), PageRequest.of(0, 10));

        assertEquals(1, resultado.getTotalElements());
        assertEquals("TEST-Bajo", resultado.getContent().get(0).nombre());
    }

    @Test
    void unAlmacenPuedeListarPeroNoCrear() {
        Long rolAlmacen = rolRepository.findByNombre("ALMACEN").orElseThrow().getId();
        usuarioService.crear(new UsuarioCreateRequest(rolAlmacen, "Ana", "Ruiz", "aalmacen", "clave123"));

        sesionUsuario.cerrar();
        authService.iniciarSesion(new LoginRequest("aalmacen", "clave123"));

        assertDoesNotThrow(() -> insumoService.listar(null, PageRequest.of(0, 10)));
        assertThrows(NoAutorizadoException.class, () -> insumoService.crear(
                new InsumoCreateRequest(unidadId, "TEST-X", null, BigDecimal.ZERO)));
    }
}
