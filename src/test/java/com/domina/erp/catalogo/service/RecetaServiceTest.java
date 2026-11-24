package com.domina.erp.catalogo.service;

import com.domina.erp.soporte.UsuariosDePrueba;
import com.domina.erp.catalogo.dto.CategoriaRequest;
import com.domina.erp.catalogo.dto.DetalleRecetaRequest;
import com.domina.erp.catalogo.dto.ProductoCreateRequest;
import com.domina.erp.catalogo.dto.RecetaRequest;
import com.domina.erp.catalogo.dto.RecetaResponse;
import com.domina.erp.catalogo.dto.VarianteCreateRequest;
import com.domina.erp.catalogo.dto.VarianteResponse;
import com.domina.erp.catalogo.entity.TipoProducto;
import com.domina.erp.inventario.dto.InsumoCreateRequest;
import com.domina.erp.inventario.entity.Insumo;
import com.domina.erp.inventario.repository.InsumoRepository;
import com.domina.erp.inventario.repository.UnidadMedidaRepository;
import com.domina.erp.inventario.service.InsumoService;
import com.domina.erp.seguridad.dto.LoginRequest;
import com.domina.erp.seguridad.service.AuthService;
import com.domina.erp.shared.enums.Estado;
import com.domina.erp.shared.exception.ReglaNegocioException;
import com.domina.erp.shared.exception.ValidacionException;
import com.domina.erp.shared.session.SesionUsuario;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@Transactional
class RecetaServiceTest {

    @Autowired
    private RecetaService recetaService;

    @Autowired
    private ProductoService productoService;

    @Autowired
    private CategoriaService categoriaService;

    @Autowired
    private InsumoService insumoService;

    @Autowired
    private InsumoRepository insumoRepository;

    @Autowired
    private UnidadMedidaRepository unidadMedidaRepository;

    @Autowired
    private AuthService authService;
    @Autowired private UsuariosDePrueba usuariosPrueba;

    @Autowired
    private SesionUsuario sesionUsuario;

    private Long insumoCafeId;
    private Long insumoLecheId;
    private Long variantePreparadaId;
    private Long categoriaId;

    @BeforeEach
    void prepararDatos() {
        sesionUsuario.cerrar();
        usuariosPrueba.iniciarSesionAdministrador();

        Long unidadId = unidadMedidaRepository.findByNombre("gramo").orElseThrow().getId();
        categoriaId = categoriaService.crear(new CategoriaRequest("TEST-Cat", null)).id();
        insumoCafeId = insumoService.crear(
                new InsumoCreateRequest(unidadId, "TEST-Café", null, BigDecimal.ZERO)).id();
        insumoLecheId = insumoService.crear(
                new InsumoCreateRequest(unidadId, "TEST-Leche", null, BigDecimal.ZERO)).id();

        Long productoId = productoService.crear(
                new ProductoCreateRequest(categoriaId, "TEST-Cappuccino", null, TipoProducto.PREPARADO)).id();
        variantePreparadaId = productoService.crearVariante(productoId,
                new VarianteCreateRequest("Grande", new BigDecimal("12.00"), null)).id();
    }

    private RecetaRequest receta(Object[][] items) {
        List<DetalleRecetaRequest> detalles = java.util.Arrays.stream(items)
                .map(item -> new DetalleRecetaRequest((Long) item[0], (BigDecimal) item[1]))
                .toList();
        return new RecetaRequest(detalles);
    }

    @Test
    void guardaRecetaConVariosInsumosYMarcaVendible() {
        RecetaResponse receta = recetaService.guardar(variantePreparadaId, receta(new Object[][]{
                {insumoCafeId, new BigDecimal("20")},
                {insumoLecheId, new BigDecimal("300")}
        }));

        assertEquals(2, receta.insumos().size());
        assertEquals(2, recetaService.obtenerPorVariante(variantePreparadaId).insumos().size());

        VarianteResponse variante = productoService.obtenerVariante(variantePreparadaId);
        assertTrue(variante.vendible());
    }

    @Test
    void reemplazaLaRecetaAlGuardarDeNuevo() {
        recetaService.guardar(variantePreparadaId, receta(new Object[][]{
                {insumoCafeId, new BigDecimal("20")},
                {insumoLecheId, new BigDecimal("300")}
        }));

        RecetaResponse receta = recetaService.guardar(variantePreparadaId, receta(new Object[][]{
                {insumoCafeId, new BigDecimal("25")}
        }));

        assertEquals(1, receta.insumos().size());
        assertEquals(0, new BigDecimal("25").compareTo(receta.insumos().get(0).cantidad()));
    }

    @Test
    void rechazaInsumoRepetido() {
        assertThrows(ValidacionException.class, () -> recetaService.guardar(variantePreparadaId, receta(new Object[][]{
                {insumoCafeId, new BigDecimal("20")},
                {insumoCafeId, new BigDecimal("10")}
        })));
    }

    @Test
    void rechazaCantidadMenorOIgualACero() {
        assertThrows(ValidacionException.class, () -> recetaService.guardar(variantePreparadaId, receta(new Object[][]{
                {insumoCafeId, BigDecimal.ZERO}
        })));
    }

    @Test
    void rechazaInsumoInactivo() {
        Insumo leche = insumoRepository.findById(insumoLecheId).orElseThrow();
        leche.setEstado(Estado.INACTIVO);

        assertThrows(ReglaNegocioException.class, () -> recetaService.guardar(variantePreparadaId, receta(new Object[][]{
                {insumoLecheId, new BigDecimal("300")}
        })));
    }

    @Test
    void unProductoDeReventaNoAceptaReceta() {
        Long productoReventa = productoService.crear(
                new ProductoCreateRequest(categoriaId, "TEST-Agua", null, TipoProducto.REVENTA)).id();
        Long varianteReventa = productoService.crearVariante(productoReventa,
                new VarianteCreateRequest("600 ml", new BigDecimal("3.00"), insumoCafeId)).id();

        assertThrows(ReglaNegocioException.class, () -> recetaService.guardar(varianteReventa, receta(new Object[][]{
                {insumoCafeId, new BigDecimal("1")}
        })));
    }
}
