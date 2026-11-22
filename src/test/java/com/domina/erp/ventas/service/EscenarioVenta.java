package com.domina.erp.ventas.service;

import com.domina.erp.catalogo.dto.CategoriaRequest;
import com.domina.erp.catalogo.dto.DetalleRecetaRequest;
import com.domina.erp.catalogo.dto.ProductoCreateRequest;
import com.domina.erp.catalogo.dto.RecetaRequest;
import com.domina.erp.catalogo.dto.VarianteCreateRequest;
import com.domina.erp.catalogo.entity.TipoProducto;
import com.domina.erp.catalogo.service.CategoriaService;
import com.domina.erp.catalogo.service.ProductoService;
import com.domina.erp.catalogo.service.RecetaService;
import com.domina.erp.inventario.dto.AjusteInventarioRequest;
import com.domina.erp.inventario.dto.InsumoCreateRequest;
import com.domina.erp.inventario.entity.TipoMovimiento;
import com.domina.erp.inventario.service.InsumoService;
import com.domina.erp.inventario.service.InventarioService;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.math.BigDecimal;
import java.util.List;

/**
 * Datos de prueba de ventas creados con los Services (sesión de ADMINISTRADOR):
 * <ul>
 *   <li>Insumos: café (g), leche (ml), agua (un).</li>
 *   <li>Latte (PREPARADO): Chico S/ 8 = 18 g café + 200 ml leche; Grande S/ 10 = 18 g café + 300 ml leche.</li>
 *   <li>Agua (REVENTA): "600 ml" S/ 3 = 1 un de agua.</li>
 * </ul>
 * {@link #borrar()} elimina todo lo creado (para tests sin {@code @Transactional}).
 */
@Component
class EscenarioVenta {

    @Autowired private CategoriaService categoriaService;
    @Autowired private ProductoService productoService;
    @Autowired private RecetaService recetaService;
    @Autowired private InsumoService insumoService;
    @Autowired private InventarioService inventarioService;
    @Autowired private JdbcTemplate jdbc;
    @PersistenceContext private EntityManager entityManager;

    Long categoria;
    Long cafe;
    Long leche;
    Long agua;
    Long latte;
    Long latteChico;
    Long latteGrande;
    Long aguaProducto;
    Long agua600;

    /** Crea el escenario con el stock indicado (en unidad base). */
    EscenarioVenta crear(String cafeG, String lecheMl, String aguaUn) {
        String sufijo = Long.toString(System.nanoTime());
        Long gramo = unidad("gramo");
        Long mililitro = unidad("mililitro");
        Long un = unidad("unidad");
        categoria = categoriaService.crear(new CategoriaRequest("TV Bebidas " + sufijo, null)).id();
        cafe = insumoService.crear(new InsumoCreateRequest(gramo, "TV Café " + sufijo, null, BigDecimal.ZERO)).id();
        leche = insumoService.crear(new InsumoCreateRequest(mililitro, "TV Leche " + sufijo, null, BigDecimal.ZERO)).id();
        agua = insumoService.crear(new InsumoCreateRequest(un, "TV Agua " + sufijo, null, BigDecimal.ZERO)).id();
        stock(cafe, cafeG);
        stock(leche, lecheMl);
        stock(agua, aguaUn);

        latte = productoService.crear(new ProductoCreateRequest(categoria, "TV Latte " + sufijo, null, TipoProducto.PREPARADO)).id();
        latteChico = productoService.crearVariante(latte, new VarianteCreateRequest("Chico", new BigDecimal("8.00"), null)).id();
        latteGrande = productoService.crearVariante(latte, new VarianteCreateRequest("Grande", new BigDecimal("10.00"), null)).id();
        receta(latteChico, "18", "200");
        receta(latteGrande, "18", "300");

        aguaProducto = productoService.crear(new ProductoCreateRequest(categoria, "TV Agua " + sufijo, null, TipoProducto.REVENTA)).id();
        agua600 = productoService.crearVariante(aguaProducto, new VarianteCreateRequest("600 ml", new BigDecimal("3.00"), agua)).id();
        return this;
    }

    private void receta(Long variante, String cafeG, String lecheMl) {
        recetaService.guardar(variante, new RecetaRequest(List.of(
                new DetalleRecetaRequest(cafe, new BigDecimal(cafeG)),
                new DetalleRecetaRequest(leche, new BigDecimal(lecheMl)))));
    }

    private void stock(Long insumo, String cantidad) {
        BigDecimal valor = new BigDecimal(cantidad);
        if (valor.signum() > 0) {
            inventarioService.registrarAjuste(insumo, new AjusteInventarioRequest(TipoMovimiento.AJUSTE_ENTRADA, valor, "Stock inicial"));
        }
    }

    Long unidad(String nombre) {
        return jdbc.queryForObject("select id_unidad from unidad_medida where nombre = ?", Long.class, nombre);
    }

    BigDecimal stockDe(Long insumo) {
        if (TransactionSynchronizationManager.isActualTransactionActive()) {
            entityManager.flush();
        }
        return jdbc.queryForObject("select stock_actual from insumo where id_insumo = ?", BigDecimal.class, insumo);
    }

    Long medio(String nombre) {
        return jdbc.queryForObject("select id_medio_pago from medio_pago where nombre = ?", Long.class, nombre);
    }

    /** Borra ventas, pagos, movimientos y catálogo del escenario (orden de claves foráneas). */
    void borrar() {
        List<Long> insumos = List.of(cafe, leche, agua);
        for (Long insumo : insumos) {
            jdbc.update("delete from movimiento_inventario where id_insumo = ?", insumo);
        }
        String ventas = "select distinct d.id_venta from detalle_venta d join variante_producto v on v.id_variante = d.id_variante"
                + " where v.id_producto in (?, ?)";
        jdbc.update("delete from pago where id_venta in (" + ventas + ")", latte, aguaProducto);
        List<Long> idsVenta = jdbc.queryForList(ventas, Long.class, latte, aguaProducto);
        jdbc.update("delete from detalle_venta where id_variante in (select id_variante from variante_producto where id_producto in (?, ?))",
                latte, aguaProducto);
        for (Long id : idsVenta) {
            jdbc.update("delete from venta where id_venta = ?", id);
        }
        jdbc.update("delete from detalle_receta where id_receta in (select r.id_receta from receta r join variante_producto v"
                + " on v.id_variante = r.id_variante where v.id_producto = ?)", latte);
        jdbc.update("delete from receta where id_variante in (select id_variante from variante_producto where id_producto = ?)", latte);
        jdbc.update("delete from variante_producto where id_producto in (?, ?)", latte, aguaProducto);
        jdbc.update("delete from producto where id_producto in (?, ?)", latte, aguaProducto);
        jdbc.update("delete from categoria_producto where id_categoria = ?", categoria);
        for (Long insumo : insumos) {
            jdbc.update("delete from insumo where id_insumo = ?", insumo);
        }
    }
}
