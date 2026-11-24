package com.domina.erp.compras.service;

import com.domina.erp.soporte.UsuariosDePrueba;
import com.domina.erp.compras.dto.CompraRequest;
import com.domina.erp.compras.dto.LineaCompraRequest;
import com.domina.erp.compras.entity.EstadoCompra;
import com.domina.erp.compras.repository.CompraRepository;
import com.domina.erp.inventario.dto.InsumoCreateRequest;
import com.domina.erp.inventario.entity.Insumo;
import com.domina.erp.inventario.repository.InsumoRepository;
import com.domina.erp.inventario.repository.MovimientoInventarioRepository;
import com.domina.erp.inventario.repository.UnidadMedidaRepository;
import com.domina.erp.inventario.service.InsumoService;
import com.domina.erp.seguridad.dto.LoginRequest;
import com.domina.erp.seguridad.service.AuthService;
import com.domina.erp.shared.session.SesionUsuario;
import com.domina.erp.terceros.dto.ProveedorRequest;
import com.domina.erp.terceros.repository.ProveedorRepository;
import com.domina.erp.terceros.service.ProveedorService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataAccessException;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Sin {@code @Transactional} en la clase: cada llamada al Service hace su propio commit/rollback,
 * así se comprueba que una confirmación fallida no deja nada a medias. Limpia lo que crea.
 */
@SpringBootTest
class CompraConfirmacionRollbackTest {

    @Autowired private CompraService compraService;
    @Autowired private CompraRepository compraRepository;
    @Autowired private ProveedorService proveedorService;
    @Autowired private ProveedorRepository proveedorRepository;
    @Autowired private InsumoService insumoService;
    @Autowired private InsumoRepository insumoRepository;
    @Autowired private MovimientoInventarioRepository movimientoRepository;
    @Autowired private UnidadMedidaRepository unidadMedidaRepository;
    @Autowired private AuthService authService;
    @Autowired private UsuariosDePrueba usuariosPrueba;
    @Autowired private SesionUsuario sesionUsuario;

    private Long proveedorId;
    private Long insumoA;
    private Long insumoB;
    private Long compraId;

    @BeforeEach
    void prepararDatos() {
        sesionUsuario.cerrar();
        usuariosPrueba.iniciarSesionAdministrador();
        String sufijo = Long.toString(System.nanoTime());
        Long gramo = unidadMedidaRepository.findByNombre("gramo").orElseThrow().getId();
        proveedorId = proveedorService.crear(new ProveedorRequest(null, null, "RB Proveedor " + sufijo, null, null)).id();
        insumoA = insumoService.crear(new InsumoCreateRequest(gramo, "RB-A " + sufijo, null, BigDecimal.ZERO)).id();
        insumoB = insumoService.crear(new InsumoCreateRequest(gramo, "RB-B " + sufijo, null, BigDecimal.ZERO)).id();
    }

    @AfterEach
    void limpiar() {
        if (compraId != null && compraRepository.existsById(compraId)) {
            compraService.eliminar(compraId);
        }
        insumoRepository.deleteById(insumoA);
        insumoRepository.deleteById(insumoB);
        proveedorRepository.deleteById(proveedorId);
        sesionUsuario.cerrar();
    }

    @Test
    void siUnaLineaFallaAlConfirmarNoCambiaNada() {
        Long kilogramo = unidadMedidaRepository.findByNombre("kilogramo").orElseThrow().getId();
        compraId = compraService.crear(new CompraRequest(proveedorId, null, null, null, List.of(
                new LineaCompraRequest(insumoA, kilogramo, new BigDecimal("2"), new BigDecimal("40")),
                new LineaCompraRequest(insumoB, kilogramo, new BigDecimal("1"), new BigDecimal("10"))))).id();

        // El insumo B (procesado después de A) desborda NUMERIC(14,4) del stock al confirmar.
        Insumo b = insumoRepository.findById(insumoB).orElseThrow();
        b.setStockActual(new BigDecimal("9999999999"));
        insumoRepository.save(b);

        assertThrows(DataAccessException.class, () -> compraService.confirmar(compraId));

        assertEquals(EstadoCompra.EN_PROCESO, compraRepository.findById(compraId).orElseThrow().getEstado());
        Insumo a = insumoRepository.findById(insumoA).orElseThrow();
        assertEquals(0, BigDecimal.ZERO.compareTo(a.getStockActual()));
        assertEquals(0, BigDecimal.ZERO.compareTo(a.getCostoPromedio()));
        assertEquals(0, new BigDecimal("9999999999").compareTo(
                insumoRepository.findById(insumoB).orElseThrow().getStockActual()));
        assertEquals(0, movimientoRepository.findAll().stream()
                .filter(m -> compraId.equals(m.getIdCompra())).count());
    }
}
