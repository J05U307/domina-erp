package com.domina.erp.catalogo.service;

import com.domina.erp.soporte.UsuariosDePrueba;
import com.domina.erp.catalogo.dto.CategoriaRequest;
import com.domina.erp.catalogo.dto.ProductoCreateRequest;
import com.domina.erp.catalogo.dto.ProductoResponse;
import com.domina.erp.catalogo.dto.VarianteCreateRequest;
import com.domina.erp.catalogo.dto.VarianteResponse;
import com.domina.erp.catalogo.entity.TipoProducto;
import com.domina.erp.inventario.dto.InsumoCreateRequest;
import com.domina.erp.inventario.repository.UnidadMedidaRepository;
import com.domina.erp.inventario.service.InsumoService;
import com.domina.erp.seguridad.dto.LoginRequest;
import com.domina.erp.seguridad.dto.UsuarioCreateRequest;
import com.domina.erp.seguridad.repository.RolRepository;
import com.domina.erp.seguridad.service.AuthService;
import com.domina.erp.seguridad.service.UsuarioService;
import com.domina.erp.shared.exception.ConflictoException;
import com.domina.erp.shared.exception.NoAutorizadoException;
import com.domina.erp.shared.exception.ValidacionException;
import com.domina.erp.shared.session.SesionUsuario;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@Transactional
class ProductoServiceTest {

    @Autowired
    private ProductoService productoService;

    @Autowired
    private CategoriaService categoriaService;

    @Autowired
    private InsumoService insumoService;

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

    private Long categoriaId;
    private Long insumoId;

    @BeforeEach
    void prepararDatos() {
        sesionUsuario.cerrar();
        usuariosPrueba.iniciarSesionAdministrador();

        Long unidadId = unidadMedidaRepository.findByNombre("gramo").orElseThrow().getId();
        categoriaId = categoriaService.crear(new CategoriaRequest("TEST-Cat", null)).id();
        insumoId = insumoService.crear(
                new InsumoCreateRequest(unidadId, "TEST-Insumo", null, BigDecimal.ZERO)).id();
    }

    @Test
    void creaProductoPreparado() {
        ProductoResponse producto = productoService.crear(
                new ProductoCreateRequest(categoriaId, "TEST-Cappuccino", "Café con leche", TipoProducto.PREPARADO));

        assertEquals(TipoProducto.PREPARADO, producto.tipoProducto());
        assertEquals("TEST-Cat", producto.categoria().nombre());
    }

    @Test
    void creaProductoDeReventaConVarianteVinculada() {
        ProductoResponse producto = productoService.crear(
                new ProductoCreateRequest(categoriaId, "TEST-Agua", null, TipoProducto.REVENTA));

        VarianteResponse variante = productoService.crearVariante(producto.id(),
                new VarianteCreateRequest("600 ml", new BigDecimal("3.00"), insumoId));

        assertTrue(variante.vendible());
        assertEquals("TEST-Insumo", variante.insumoReventa().nombre());
        assertEquals("TEST-Agua", variante.productoNombre());
    }

    @Test
    void unaVarianteDeReventaSinInsumoLanzaValidacion() {
        ProductoResponse producto = productoService.crear(
                new ProductoCreateRequest(categoriaId, "TEST-Agua", null, TipoProducto.REVENTA));

        assertThrows(ValidacionException.class, () -> productoService.crearVariante(producto.id(),
                new VarianteCreateRequest("600 ml", new BigDecimal("3.00"), null)));
    }

    @Test
    void unProductoPreparadoNoAceptaInsumoDeReventa() {
        ProductoResponse producto = productoService.crear(
                new ProductoCreateRequest(categoriaId, "TEST-Cappuccino", null, TipoProducto.PREPARADO));

        assertThrows(ValidacionException.class, () -> productoService.crearVariante(producto.id(),
                new VarianteCreateRequest("Grande", new BigDecimal("12.00"), insumoId)));
    }

    @Test
    void rechazaNombreDeVarianteDuplicado() {
        ProductoResponse producto = productoService.crear(
                new ProductoCreateRequest(categoriaId, "TEST-Cappuccino", null, TipoProducto.PREPARADO));
        productoService.crearVariante(producto.id(),
                new VarianteCreateRequest("Grande", new BigDecimal("12.00"), null));

        assertThrows(ConflictoException.class, () -> productoService.crearVariante(producto.id(),
                new VarianteCreateRequest("Grande", new BigDecimal("13.00"), null)));
    }

    @Test
    void unCajeroPuedeListarPeroNoCrear() {
        Long rolCajero = rolRepository.findByNombre("CAJERO").orElseThrow().getId();
        usuarioService.crear(new UsuarioCreateRequest(rolCajero, "Juan", "Pérez", "jcajero", "clave123"));

        sesionUsuario.cerrar();
        authService.iniciarSesion(new LoginRequest("jcajero", "clave123"));

        assertDoesNotThrow(() -> productoService.listar(null, PageRequest.of(0, 10)));
        assertThrows(NoAutorizadoException.class, () -> productoService.crear(
                new ProductoCreateRequest(categoriaId, "TEST-X", null, TipoProducto.PREPARADO)));
    }
}
